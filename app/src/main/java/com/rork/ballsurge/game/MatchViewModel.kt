package com.rork.ballsurge.game

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rork.ballsurge.R
import com.rork.ballsurge.audio.Sfx
import com.rork.ballsurge.audio.SoundManager
import com.rork.ballsurge.audio.Voice
import com.rork.ballsurge.data.Catalog
import com.rork.ballsurge.data.CueDef
import com.rork.ballsurge.data.PlayerRepository
import com.rork.ballsurge.data.SalonDef
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

enum class Phase {
    BREAK,
    AIMING,
    BALL_IN_HAND,
    SHOOTING,
    BOT_THINKING,
    MATCH_OVER,
}

enum class MatchMode {
    VS_BOT,
    PRACTICE,
    PASS_AND_PLAY,
}

data class Particle(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val color: Long,
    val life: Float,
    val radius: Float,
)

data class ImpactRipple(
    val x: Float,
    val y: Float,
    val radius: Float,
    val maxRadius: Float,
    val color: Long,
    val alpha: Float,
)

data class MatchUi(
    val salon: SalonDef,
    val mode: MatchMode,
    val phase: Phase,
    val balls: List<Ball>,
    val playerTurn: Boolean,
    val playerGroup: Group,
    val opponentGroup: Group,
    val aimAngle: Float,
    val power: Float,
    val pulling: Boolean,
    val spinX: Float,
    val spinY: Float,
    val aimPreview: AimPreview?,
    val playerPotted: List<Int>,
    val opponentPotted: List<Int>,
    val opponentName: String,
    val opponentAvatarRes: Int,
    val turnTimer: Float,
    val maxTurnTimer: Float,
    val bannerText: String?,
    val calloutText: String?,
    val comboCount: Int,
    val playerWon: Boolean?,
    val endReason: String?,
    val isBreakShot: Boolean,
    val particles: List<Particle>,
    val frameTick: Long,
    val shotNumber: Int,
    val playerEmote: String?,
    val opponentEmote: String?,
    val pocketedOrder: List<Int> = emptyList(),
    val cueStrikeAnim: Float = 0f,
    val cueStrikeAngle: Float = 0f,
    val cueStrikeX: Float = 0f,
    val cueStrikeY: Float = 0f,
    val canUndoPractice: Boolean = false,
    val impactRipples: List<ImpactRipple> = emptyList(),
)

class MatchViewModel : ViewModel() {

    private val random = Random(System.nanoTime())

    private var simJob: Job? = null
    private var timerJob: Job? = null
    private var botJob: Job? = null
    private var bannerJob: Job? = null
    private var calloutJob: Job? = null
    private var playerEmoteJob: Job? = null
    private var opponentEmoteJob: Job? = null

    @Volatile
    private var isPaused: Boolean = false

    private data class PracticeSnapshot(
        val balls: List<Ball>,
        val playerPotted: List<Int>,
        val pocketedOrder: List<Int>,
        val shotNumber: Int,
        val aimAngle: Float,
        val isBreakShot: Boolean,
    )

    private var practiceSnapshot: PracticeSnapshot? = null

    private var activeCue: CueDef = Catalog.cue(PlayerRepository.profile.value.equippedCueId)
    private var playerTotalBallsPotted: Int = 0
    private var resultRecorded: Boolean = false

    // Per-shot tracking for 8-ball rules
    private var shotFirstHit: Int = -1
    private var shotCushionAfterContact: Boolean = false
    private val shotPotted = mutableListOf<Int>()
    private var shotWasBreak: Boolean = false
    private var shotWasEightReady: Boolean = false
    private var shotByPlayer: Boolean = true
    private var lastSoundTickMs: Long = 0L

    private val _ui: MutableStateFlow<MatchUi> = MutableStateFlow(createInitialUi())
    val ui: StateFlow<MatchUi> = _ui.asStateFlow()

    private fun createInitialUi(): MatchUi {
        val salon = Catalog.salon("klasik")
        val balls = PoolPhysics.createRack(random)
        val preview = PoolPhysics.computeAim(balls, 0f, Group.OPEN, eightReady = false)
        return MatchUi(
            salon = salon,
            mode = MatchMode.VS_BOT,
            phase = Phase.BREAK,
            balls = balls,
            playerTurn = true,
            playerGroup = Group.OPEN,
            opponentGroup = Group.OPEN,
            aimAngle = 0f,
            power = 0f,
            pulling = false,
            spinX = 0f,
            spinY = 0f,
            aimPreview = preview,
            playerPotted = emptyList(),
            opponentPotted = emptyList(),
            opponentName = "Mara",
            opponentAvatarRes = R.drawable.avatar_mara,
            turnTimer = 30f,
            maxTurnTimer = 30f,
            bannerText = null,
            calloutText = null,
            comboCount = 0,
            playerWon = null,
            endReason = null,
            isBreakShot = true,
            particles = emptyList(),
            frameTick = 0L,
            shotNumber = 0,
            playerEmote = null,
            opponentEmote = null,
        )
    }

    fun setPaused(paused: Boolean) {
        isPaused = paused
    }

    fun startMatch(
        salonId: String,
        mode: MatchMode = MatchMode.VS_BOT,
        opponentName: String? = null,
        opponentAvatarRes: Int? = null,
    ) {
        cancelAllJobs()
        isPaused = false
        activeCue = Catalog.cue(PlayerRepository.profile.value.equippedCueId)
        val salon = Catalog.salon(salonId)
        val balls = PoolPhysics.createRack(random)
        val maxTime = (24f + activeCue.time.coerceIn(1, 10) * 1.4f).coerceIn(24f, 40f)
        val (defaultOppName, defaultOppAvatar) = pickOpponent(mode, salon)
        val oppName = opponentName?.takeIf { it.isNotBlank() } ?: defaultOppName
        val oppAvatar = opponentAvatarRes ?: defaultOppAvatar

        playerTotalBallsPotted = 0
        resultRecorded = false
        practiceSnapshot = null
        resetShotTracking()

        val initialAim = 0f
        val preview = PoolPhysics.computeAim(balls, initialAim, Group.OPEN, eightReady = false)

        _ui.value = MatchUi(
            salon = salon,
            mode = mode,
            phase = Phase.BREAK,
            balls = balls,
            playerTurn = true,
            playerGroup = Group.OPEN,
            opponentGroup = Group.OPEN,
            aimAngle = initialAim,
            power = 0f,
            pulling = false,
            spinX = 0f,
            spinY = 0f,
            aimPreview = preview,
            playerPotted = emptyList(),
            opponentPotted = emptyList(),
            opponentName = oppName,
            opponentAvatarRes = oppAvatar,
            turnTimer = maxTime,
            maxTurnTimer = maxTime,
            bannerText = "YOUR BREAK",
            calloutText = null,
            comboCount = 0,
            playerWon = null,
            endReason = null,
            isBreakShot = true,
            particles = emptyList(),
            frameTick = 1L,
            shotNumber = 0,
            playerEmote = null,
            opponentEmote = null,
        )

        SoundManager.play(Sfx.START)
        scheduleBannerClear(2200L)
        startTurnTimerIfNeeded()
    }

    fun setAimAngle(angleRad: Float) {
        val state = _ui.value
        if (!canHumanInteract(state)) return
        val normalized = normalizeAngle(angleRad)
        val preview = computePreviewForState(state, normalized)
        _ui.update { it.copy(aimAngle = normalized, aimPreview = preview) }
    }

    fun adjustAimAngle(deltaRad: Float) {
        val state = _ui.value
        if (!canHumanInteract(state)) return
        setAimAngle(state.aimAngle + deltaRad)
    }

    fun setSpin(sx: Float, sy: Float) {
        val state = _ui.value
        if (!canHumanInteract(state)) return
        val maxSpin = (0.55f + activeCue.spin.coerceIn(1, 10) * 0.045f).coerceIn(0.6f, 1.0f)
        _ui.update {
            it.copy(
                spinX = (sx * maxSpin).coerceIn(-1f, 1f),
                spinY = (sy * maxSpin).coerceIn(-1f, 1f),
            )
        }
    }

    fun setPowerPull(power: Float, pulling: Boolean) {
        val state = _ui.value
        if (!canHumanInteract(state)) return
        if (state.phase == Phase.BALL_IN_HAND) return
        _ui.update {
            it.copy(
                power = power.coerceIn(0f, 1f),
                pulling = pulling,
            )
        }
    }

    fun releaseShot() {
        val state = _ui.value
        if (!canHumanInteract(state)) return
        if (state.phase != Phase.BREAK && state.phase != Phase.AIMING) return

        val power = state.power
        if (power < MIN_SHOT_POWER) {
            _ui.update { it.copy(power = 0f, pulling = false) }
            return
        }

        executeShot(
            angleRad = state.aimAngle,
            power = power,
            spinX = state.spinX,
            spinY = state.spinY,
            cuePowerStat = activeCue.power,
        )
    }

    fun moveCueBall(tableX: Float, tableY: Float) {
        if (isPaused) return
        val state = _ui.value
        if (state.phase != Phase.BALL_IN_HAND) return
        if (state.mode == MatchMode.VS_BOT && !state.playerTurn) return

        val breakOnly = state.isBreakShot
        val maxX = if (breakOnly) Table.HEAD_X else Table.LENGTH - Table.R
        val clampedX = tableX.coerceIn(Table.R, maxX)
        val clampedY = tableY.coerceIn(Table.R, Table.WIDTH - Table.R)

        if (PoolPhysics.isValidCuePlacement(state.balls, clampedX, clampedY, breakOnly)) {
            val cue = state.balls.firstOrNull { it.number == 0 } ?: return
            cue.x = clampedX
            cue.y = clampedY
            cue.pocketed = false
            cue.pocketAnim = 0f
            cue.pocketIndex = -1
            cue.stop()
            val preview = computePreviewForState(state, state.aimAngle)
            _ui.update {
                it.copy(
                    aimPreview = preview,
                    frameTick = it.frameTick + 1L,
                )
            }
        }
    }

    fun confirmCueBall() {
        if (isPaused) return
        val state = _ui.value
        if (state.phase != Phase.BALL_IN_HAND) return
        if (state.mode == MatchMode.VS_BOT && !state.playerTurn) return

        val cue = state.balls.firstOrNull { it.number == 0 } ?: return
        if (!PoolPhysics.isValidCuePlacement(state.balls, cue.x, cue.y, state.isBreakShot)) {
            val (sx, sy) = PoolPhysics.findSafeCueSpot(state.balls, state.isBreakShot)
            cue.x = sx
            cue.y = sy
        }
        val nextPhase = if (state.isBreakShot) Phase.BREAK else Phase.AIMING
        val preview = computePreviewForState(state, state.aimAngle)
        _ui.update {
            it.copy(
                phase = nextPhase,
                aimPreview = preview,
                frameTick = it.frameTick + 1L,
            )
        }
        SoundManager.play(Sfx.UI)
    }

    fun enablePracticeBallInHand() {
        if (isPaused) return
        val state = _ui.value
        if (state.mode != MatchMode.PRACTICE) return
        if (state.phase != Phase.BREAK && state.phase != Phase.AIMING) return
        val preview = computePreviewForState(state, state.aimAngle)
        _ui.update {
            it.copy(
                phase = Phase.BALL_IN_HAND,
                isBreakShot = false,
                power = 0f,
                pulling = false,
                aimPreview = preview,
                bannerText = "DRAG CUE BALL TO POSITION",
                frameTick = it.frameTick + 1L,
            )
        }
        SoundManager.play(Sfx.UI)
        scheduleBannerClear(2200L)
    }

    fun undoLastPracticeShot() {
        val state = _ui.value
        if (state.mode != MatchMode.PRACTICE) return
        val snap = practiceSnapshot ?: return

        simJob?.cancel()
        timerJob?.cancel()
        botJob?.cancel()

        val restoredBalls = snap.balls.map { it.cloneState() }
        practiceSnapshot = null
        resetShotTracking()

        val restoredPhase = if (snap.isBreakShot) Phase.BREAK else Phase.AIMING
        val eightReady = isEightReady(restoredBalls, Group.OPEN, MatchMode.PRACTICE)
        val preview = PoolPhysics.computeAim(restoredBalls, snap.aimAngle, Group.OPEN, eightReady)

        _ui.update {
            it.copy(
                phase = restoredPhase,
                balls = restoredBalls,
                playerTurn = true,
                aimAngle = snap.aimAngle,
                power = 0f,
                pulling = false,
                spinX = 0f,
                spinY = 0f,
                aimPreview = preview,
                playerPotted = snap.playerPotted,
                pocketedOrder = snap.pocketedOrder,
                shotNumber = snap.shotNumber,
                isBreakShot = snap.isBreakShot,
                playerWon = null,
                endReason = null,
                particles = emptyList(),
                impactRipples = emptyList(),
                cueStrikeAnim = 0f,
                canUndoPractice = false,
                bannerText = "SHOT UNDONE — TRY AGAIN!",
                frameTick = it.frameTick + 1L,
            )
        }
        SoundManager.play(Sfx.UI)
        scheduleBannerClear(2200L)
    }

    fun sendEmote(emote: String) {
        playerEmoteJob?.cancel()
        _ui.update { it.copy(playerEmote = emote) }
        SoundManager.play(Sfx.UI, volume = 0.6f)
        playerEmoteJob = viewModelScope.launch {
            delay(2600L)
            _ui.update { it.copy(playerEmote = null) }
        }
    }

    fun forfeit() {
        val state = _ui.value
        if (state.phase == Phase.MATCH_OVER) return
        finishMatch(
            playerWon = false,
            reason = "Match Forfeited",
        )
    }

    private fun executeShot(
        angleRad: Float,
        power: Float,
        spinX: Float,
        spinY: Float,
        cuePowerStat: Int,
    ) {
        timerJob?.cancel()
        botJob?.cancel()
        simJob?.cancel()

        val state = _ui.value
        val cue = state.balls.firstOrNull { it.number == 0 } ?: return

        if (state.mode == MatchMode.PRACTICE) {
            practiceSnapshot = PracticeSnapshot(
                balls = state.balls.map { it.cloneState() },
                playerPotted = state.playerPotted.toList(),
                pocketedOrder = state.pocketedOrder.toList(),
                shotNumber = state.shotNumber,
                aimAngle = state.aimAngle,
                isBreakShot = state.isBreakShot,
            )
        }

        val strikeCueX = cue.x
        val strikeCueY = cue.y

        resetShotTracking()
        shotWasBreak = state.isBreakShot
        shotByPlayer = state.playerTurn
        val activeGroup = if (state.playerTurn) state.playerGroup else state.opponentGroup
        shotWasEightReady = isEightReady(state.balls, activeGroup)

        PoolPhysics.strike(
            cueBall = cue,
            angleRad = angleRad,
            power = power,
            spinX = spinX,
            spinY = spinY,
            cuePowerStat = cuePowerStat,
        )

        val strikeParticles = state.particles.toMutableList()
        val tipX = cue.x - cos(angleRad.toDouble()).toFloat() * (Table.R * 0.85f)
        val tipY = cue.y - sin(angleRad.toDouble()).toFloat() * (Table.R * 0.85f)
        spawnChalkPuff(strikeParticles, tipX, tipY, angleRad, power)

        if (shotWasBreak && power >= 0.55f) {
            SoundManager.play(Sfx.BREAK, volume = (0.7f + power * 0.3f).coerceAtMost(1f))
            SoundManager.vibrate(35L)
        } else {
            SoundManager.play(Sfx.CUE, volume = (0.4f + power * 0.6f).coerceAtMost(1f))
            if (power > 0.7f) SoundManager.vibrate(18L)
        }

        _ui.update {
            it.copy(
                phase = Phase.SHOOTING,
                power = 0f,
                pulling = false,
                spinX = 0f,
                spinY = 0f,
                aimPreview = null,
                particles = strikeParticles.toList(),
                shotNumber = it.shotNumber + 1,
                cueStrikeAnim = 1f,
                cueStrikeAngle = angleRad,
                cueStrikeX = strikeCueX,
                cueStrikeY = strikeCueY,
                canUndoPractice = if (it.mode == MatchMode.PRACTICE) true else it.canUndoPractice,
                frameTick = it.frameTick + 1L,
            )
        }

        startSimulationLoop()
    }

    private fun startSimulationLoop() {
        simJob?.cancel()
        simJob = viewModelScope.launch {
            val events = ArrayList<PhysicsEvent>(16)
            var prevMs = SystemClock.elapsedRealtime()
            var elapsedSimSec = 0f
            var activeParticles = _ui.value.particles.toMutableList()
            var activeRipples = _ui.value.impactRipples.toMutableList()
            val activePocketedOrder = _ui.value.pocketedOrder.toMutableList()
            var cueStrike = _ui.value.cueStrikeAnim

            while (isActive) {
                delay(16L)
                val nowMs = SystemClock.elapsedRealtime()
                if (isPaused) {
                    prevMs = nowMs
                    continue
                }
                val dt = ((nowMs - prevMs) / 1000f).coerceIn(0.008f, 0.033f)
                prevMs = nowMs
                elapsedSimSec += dt

                if (cueStrike > 0f) {
                    cueStrike = (cueStrike - dt / CUE_STRIKE_DURATION_SEC).coerceAtLeast(0f)
                }

                val balls = _ui.value.balls
                if (elapsedSimSec >= MAX_SHOT_DURATION_SEC) {
                    for (i in balls.indices) {
                        val b = balls[i]
                        if (b.pocketed) {
                            b.pocketAnim = 1f
                        }
                        b.stop()
                    }
                    break
                }

                events.clear()
                val stillMoving = PoolPhysics.step(balls, dt, events)

                for (i in events.indices) {
                    handlePhysicsEvent(events[i], activeParticles, activeRipples, activePocketedOrder, nowMs)
                }

                activeParticles = stepParticles(activeParticles, dt)
                activeRipples = stepRipples(activeRipples, dt)

                _ui.update {
                    it.copy(
                        particles = activeParticles.toList(),
                        impactRipples = activeRipples.toList(),
                        pocketedOrder = activePocketedOrder.toList(),
                        cueStrikeAnim = cueStrike,
                        frameTick = it.frameTick + 1L,
                    )
                }

                if (!stillMoving && cueStrike <= 0f && activeRipples.isEmpty()) {
                    break
                }
            }

            if (isActive) {
                resolveShot()
            }
        }
    }

    private fun handlePhysicsEvent(
        event: PhysicsEvent,
        particles: MutableList<Particle>,
        ripples: MutableList<ImpactRipple>,
        pocketedOrder: MutableList<Int>,
        nowMs: Long,
    ) {
        when (event) {
            is PhysicsEvent.BallHit -> {
                if (shotFirstHit < 0 && (event.a == 0 || event.b == 0)) {
                    shotFirstHit = if (event.a == 0) event.b else event.a
                }
                if (nowMs - lastSoundTickMs >= 22L) {
                    val vol = (event.speed / 120f).coerceIn(0.15f, 1.0f)
                    val sfx = when {
                        event.speed > 65f -> Sfx.CLACK_HARD
                        event.speed > 20f -> Sfx.CLACK
                        else -> Sfx.CLACK_SOFT
                    }
                    SoundManager.play(sfx, volume = vol, rate = 0.94f + random.nextFloat() * 0.12f)
                    lastSoundTickMs = nowMs
                }
                if (event.speed > 4f && ripples.size < MAX_RIPPLES) {
                    val rippleColor = if (event.speed > 45f) 0xFFFACC15 else 0xFFFFFFFF
                    val maxR = Table.R * (1.8f + (event.speed / 60f).coerceIn(0f, 1.8f))
                    val initAlpha = (0.45f + event.speed / 120f).coerceIn(0.45f, 0.95f)
                    ripples.add(
                        ImpactRipple(
                            x = event.x,
                            y = event.y,
                            radius = Table.R * 0.6f,
                            maxRadius = maxR,
                            color = rippleColor,
                            alpha = initAlpha,
                        ),
                    )
                }
                if (event.speed > 18f) {
                    spawnBurst(
                        particles = particles,
                        x = event.x,
                        y = event.y,
                        count = if (event.speed > 60f) 10 else 5,
                        color = 0xFFFFF4D2,
                        speedScale = (event.speed * 0.15f).coerceIn(4f, 22f),
                    )
                }
            }

            is PhysicsEvent.CushionHit -> {
                if (shotFirstHit >= 0) {
                    shotCushionAfterContact = true
                }
                if (nowMs - lastSoundTickMs >= 28L) {
                    val vol = (event.speed / 110f).coerceIn(0.12f, 0.9f)
                    SoundManager.play(Sfx.CUSHION, volume = vol)
                    lastSoundTickMs = nowMs
                }
                if (event.speed > 20f) {
                    spawnBurst(
                        particles = particles,
                        x = event.x,
                        y = event.y,
                        count = 4,
                        color = 0xFF93C5FD,
                        speedScale = 7f,
                    )
                }
            }

            is PhysicsEvent.Pocketed -> {
                shotPotted.add(event.ball)
                if (ripples.size < MAX_RIPPLES) {
                    val rippleColor = when (event.ball) {
                        0 -> 0xFFEF4444
                        8 -> 0xFF38BDF8
                        else -> 0xFF34D399
                    }
                    ripples.add(
                        ImpactRipple(
                            x = event.x,
                            y = event.y,
                            radius = Table.R * 0.8f,
                            maxRadius = Table.R * 3.8f,
                            color = rippleColor,
                            alpha = 0.95f,
                        ),
                    )
                }
                if (event.ball == 0) {
                    SoundManager.play(Sfx.SCRATCH, volume = 0.95f)
                    SoundManager.vibrate(45L)
                    spawnBurst(particles, event.x, event.y, 14, 0xFFEF4444, 16f)
                } else {
                    if (event.ball in 1..15 && event.ball !in pocketedOrder) {
                        pocketedOrder.add(event.ball)
                    }
                    SoundManager.play(Sfx.POCKET, volume = 0.95f)
                    SoundManager.vibrate(25L)
                    spawnBurst(particles, event.x, event.y, 18, ballParticleColor(event.ball), 20f)
                    viewModelScope.launch {
                        delay(320L)
                        SoundManager.play(Sfx.BALL_RETURN, 0.45f)
                    }
                }
            }
        }
    }

    private fun resolveShot() {
        val state = _ui.value
        val balls = state.balls
        val isPractice = state.mode == MatchMode.PRACTICE
        val scratched = 0 in shotPotted
        val eightPotted = 8 in shotPotted
        val objectPotted = shotPotted.filter { it != 0 && it != 8 }
        val allNonCuePotted = shotPotted.filter { it != 0 }

        var playerGroup = state.playerGroup
        var opponentGroup = state.opponentGroup
        val shooterGroup = if (shotByPlayer) playerGroup else opponentGroup

        // 1. Check 8-Ball potted (skipped in Practice mode so early 8-ball never ends in defeat)
        if (!isPractice && eightPotted) {
            if (shotWasBreak) {
                if (scratched) {
                    finishMatch(
                        playerWon = !shotByPlayer,
                        reason = if (shotByPlayer) "Scratched on 8-Ball break" else "Opponent scratched on 8-Ball break",
                    )
                    return
                } else {
                    // Respot 8-ball on legal break
                    PoolPhysics.respotBall(balls, 8)
                    _ui.update { it.copy(pocketedOrder = it.pocketedOrder.filterNot { n -> n == 8 }) }
                }
            } else if (shotWasEightReady) {
                val legalEightWin = !scratched && shotFirstHit == 8
                val winnerIsPlayer = if (legalEightWin) shotByPlayer else !shotByPlayer
                val reason = when {
                    legalEightWin && shotByPlayer -> "8-Ball Potted! Victory!"
                    legalEightWin && !shotByPlayer -> "${state.opponentName} potted the 8-Ball"
                    shotByPlayer -> "Foul on the 8-Ball!"
                    else -> "${state.opponentName} fouled on the 8-Ball!"
                }
                finishMatch(playerWon = winnerIsPlayer, reason = reason)
                return
            } else {
                // Early 8-ball loss
                val winnerIsPlayer = !shotByPlayer
                val reason = if (shotByPlayer) {
                    "Early 8-Ball Potted!"
                } else {
                    "${state.opponentName} potted the 8-Ball early!"
                }
                finishMatch(playerWon = winnerIsPlayer, reason = reason)
                return
            }
        }

        // 2. Check fouls (Practice mode only penalizes cue-ball scratch)
        var foulReason: String? = null
        if (isPractice) {
            if (scratched) {
                foulReason = "SCRATCH — PLACE CUE BALL"
            }
        } else {
            when {
                scratched -> foulReason = "SCRATCH • BALL IN HAND"
                shotFirstHit < 0 -> foulReason = "FOUL: NO BALL HIT"
                !shotWasBreak && !PoolPhysics.isLegalTarget(shotFirstHit, shooterGroup, shotWasEightReady) -> {
                    foulReason = "FOUL: WRONG BALL HIT"
                }
                !shotWasBreak && objectPotted.isEmpty() && !shotCushionAfterContact -> {
                    foulReason = "FOUL: NO CUSHION CONTACT"
                }
            }
        }
        val isFoul = foulReason != null

        // 3. Respot cue ball on scratch
        if (scratched) {
            val cue = balls.firstOrNull { it.number == 0 }
            if (cue != null) {
                val (sx, sy) = PoolPhysics.findSafeCueSpot(balls, breakOnly = false)
                cue.x = sx
                cue.y = sy
                cue.pocketed = false
                cue.pocketAnim = 0f
                cue.pocketIndex = -1
                cue.stop()
            }
        }

        // 4. Group assignment on first legal non-break pot (never in Practice mode)
        var groupBanner: String? = null
        if (!isPractice && !shotWasBreak && !isFoul && shooterGroup == Group.OPEN && objectPotted.isNotEmpty()) {
            val firstObj = objectPotted.first()
            val assigned = if (firstObj in 1..7) Group.SOLIDS else Group.STRIPES
            val other = if (assigned == Group.SOLIDS) Group.STRIPES else Group.SOLIDS
            if (shotByPlayer) {
                playerGroup = assigned
                opponentGroup = other
            } else {
                opponentGroup = assigned
                playerGroup = other
            }
            groupBanner = if (state.mode == MatchMode.PASS_AND_PLAY) {
                if (playerGroup == Group.SOLIDS) "P1: SOLIDS • P2: STRIPES" else "P1: STRIPES • P2: SOLIDS"
            } else {
                if (playerGroup == Group.SOLIDS) "YOU ARE SOLIDS (1-7)" else "YOU ARE STRIPES (9-15)"
            }
        }

        // 5. Track potted balls & player stats
        val newPlayerPotted = state.playerPotted.toMutableList()
        val newOpponentPotted = state.opponentPotted.toMutableList()
        val trackedPotted = if (isPractice) allNonCuePotted else objectPotted
        if (shotByPlayer && !isFoul) {
            playerTotalBallsPotted += trackedPotted.size
        }
        if (playerGroup == Group.OPEN) {
            for (b in trackedPotted) {
                if (shotByPlayer) {
                    if (b !in newPlayerPotted) newPlayerPotted.add(b)
                } else {
                    if (b !in newOpponentPotted) newOpponentPotted.add(b)
                }
            }
        } else {
            newPlayerPotted.clear()
            newOpponentPotted.clear()
            for (b in balls) {
                if (b.pocketed && b.number in 1..15 && b.number != 8) {
                    val isSolid = b.number in 1..7
                    if ((playerGroup == Group.SOLIDS && isSolid) || (playerGroup == Group.STRIPES && !isSolid)) {
                        newPlayerPotted.add(b.number)
                    } else {
                        newOpponentPotted.add(b.number)
                    }
                }
            }
        }

        // 6. Determine if shooter potted a legal ball to keep turn
        val shooterGroupNow = if (shotByPlayer) playerGroup else opponentGroup
        val pottedLegalBall = !isFoul && when {
            isPractice -> allNonCuePotted.isNotEmpty()
            shotWasBreak -> objectPotted.isNotEmpty()
            shooterGroupNow == Group.OPEN -> objectPotted.isNotEmpty()
            shooterGroupNow == Group.SOLIDS -> objectPotted.any { it in 1..7 }
            shooterGroupNow == Group.STRIPES -> objectPotted.any { it in 9..15 }
            else -> false
        }

        // 7. Practice mode check: cleared all 15 object balls
        if (isPractice && balls.none { it.number in 1..15 && !it.pocketed }) {
            _ui.update { it.copy(playerPotted = newPlayerPotted) }
            finishMatch(playerWon = true, reason = "TABLE CLEARED!")
            return
        }

        // 8. Combo & Voice callouts
        var combo = state.comboCount
        var callout: String? = null
        if (pottedLegalBall) {
            combo = if (shotByPlayer) combo + 1 else 0
            if (shotWasBreak && shotByPlayer) {
                SoundManager.voice(Voice.PERFECT_BREAK)
                callout = "PERFECT BREAK!"
            } else if (shotByPlayer && combo >= 2) {
                when {
                    combo == 2 -> SoundManager.voice(Voice.COMBO)
                    combo == 3 -> SoundManager.voice(Voice.HATTRICK)
                    else -> SoundManager.voice(Voice.SURGE)
                }
                if (state.mode == MatchMode.VS_BOT) {
                    val bonus = 25 * combo
                    PlayerRepository.addCoins(bonus.toLong())
                    callout = "COMBO x$combo! +$bonus"
                } else {
                    callout = when {
                        combo == 2 -> "COMBO x2!"
                        combo == 3 -> "HAT-TRICK!"
                        else -> "BALL SURGE x$combo!"
                    }
                }
            }
        } else {
            combo = 0
        }

        // 9. Determine next turn & phase
        val nextPlayerTurn: Boolean = when (state.mode) {
            MatchMode.PRACTICE -> true
            MatchMode.VS_BOT, MatchMode.PASS_AND_PLAY -> {
                if (isFoul) !shotByPlayer
                else if (pottedLegalBall) shotByPlayer
                else !shotByPlayer
            }
        }

        val nextPhase: Phase = when {
            state.mode == MatchMode.VS_BOT && !nextPlayerTurn -> Phase.BOT_THINKING
            isFoul -> Phase.BALL_IN_HAND
            else -> Phase.AIMING
        }

        if (isFoul) {
            SoundManager.play(Sfx.FOUL)
        } else if (nextPlayerTurn && !shotByPlayer) {
            SoundManager.play(Sfx.TURN_YOURS)
        }

        val banner: String? = when {
            foulReason != null -> foulReason
            groupBanner != null -> groupBanner
            state.mode == MatchMode.PASS_AND_PLAY && nextPlayerTurn != shotByPlayer -> {
                if (nextPlayerTurn) "PLAYER 1 TURN" else "PLAYER 2 TURN"
            }
            nextPlayerTurn && !shotByPlayer -> "YOUR TURN"
            !nextPlayerTurn && shotByPlayer -> "${state.opponentName.uppercase()}'S TURN"
            else -> null
        }

        val nextGroup = if (nextPlayerTurn) playerGroup else opponentGroup
        val nextEightReady = isEightReady(balls, nextGroup, state.mode)
        val smartAim = suggestAimAngle(balls, nextGroup, nextEightReady)
        val preview = if (nextPhase == Phase.AIMING || nextPhase == Phase.BALL_IN_HAND) {
            PoolPhysics.computeAim(balls, smartAim, nextGroup, nextEightReady)
        } else {
            null
        }

        _ui.update {
            it.copy(
                phase = nextPhase,
                playerTurn = nextPlayerTurn,
                playerGroup = playerGroup,
                opponentGroup = opponentGroup,
                aimAngle = smartAim,
                aimPreview = preview,
                playerPotted = newPlayerPotted,
                opponentPotted = newOpponentPotted,
                turnTimer = it.maxTurnTimer,
                bannerText = banner,
                calloutText = callout,
                comboCount = combo,
                isBreakShot = false,
                cueStrikeAnim = 0f,
                impactRipples = emptyList(),
                frameTick = it.frameTick + 1L,
            )
        }

        if (banner != null) scheduleBannerClear(2400L)
        if (callout != null) scheduleCalloutClear(2000L)

        if (nextPhase == Phase.BOT_THINKING) {
            startBotTurn(ballInHand = isFoul)
        } else {
            startTurnTimerIfNeeded()
        }
    }

    private fun startBotTurn(ballInHand: Boolean) {
        botJob?.cancel()
        timerJob?.cancel()
        botJob = viewModelScope.launch {
            delayPausable(550L)
            val state = _ui.value
            if (state.phase != Phase.BOT_THINKING) return@launch

            val botEightReady = isEightReady(state.balls, state.opponentGroup, state.mode)

            if (ballInHand) {
                val clonedForPlace = state.balls.map { it.cloneState() }
                val (cx, cy) = withContext(Dispatchers.Default) {
                    BotAI.chooseCuePlacement(
                        balls = clonedForPlace,
                        botGroup = state.opponentGroup,
                        eightReady = botEightReady,
                        breakOnly = state.isBreakShot,
                    )
                }
                while (isActive && isPaused) {
                    delay(50L)
                }
                if (!isActive || _ui.value.phase != Phase.BOT_THINKING) return@launch
                val cue = state.balls.firstOrNull { it.number == 0 }
                if (cue != null) {
                    cue.x = cx
                    cue.y = cy
                    cue.pocketed = false
                    cue.pocketAnim = 0f
                    cue.pocketIndex = -1
                    cue.stop()
                }
                _ui.update { it.copy(frameTick = it.frameTick + 1L) }
                delayPausable(350L)
            }

            val currentState = _ui.value
            if (!isActive || currentState.phase != Phase.BOT_THINKING) return@launch
            val clonedForShot = currentState.balls.map { it.cloneState() }
            val shotSeed = random.nextLong()
            val shot = withContext(Dispatchers.Default) {
                BotAI.chooseShot(
                    balls = clonedForShot,
                    botGroup = currentState.opponentGroup,
                    eightReady = botEightReady,
                    isBreak = currentState.isBreakShot,
                    difficulty = currentState.salon.aiDifficulty,
                    random = Random(shotSeed),
                )
            }

            // Smoothly animate bot aiming toward target angle
            val startAngle = _ui.value.aimAngle
            val delta = BotAI.angleBetween(shot.angleRad, startAngle)
            val aimFrames = 36
            for (f in 1..aimFrames) {
                while (isActive && isPaused) {
                    delay(50L)
                }
                if (!isActive) return@launch
                val t = f.toFloat() / aimFrames
                val eased = 1f - (1f - t) * (1f - t)
                val curAngle = normalizeAngle(startAngle + delta * eased)
                _ui.update {
                    it.copy(
                        aimAngle = curAngle,
                        frameTick = it.frameTick + 1L,
                    )
                }
                delay(16L)
            }

            // Smoothly animate cue pullback
            val pullFrames = 22
            for (f in 1..pullFrames) {
                while (isActive && isPaused) {
                    delay(50L)
                }
                if (!isActive) return@launch
                val t = f.toFloat() / pullFrames
                _ui.update {
                    it.copy(
                        power = shot.power * t,
                        pulling = true,
                        frameTick = it.frameTick + 1L,
                    )
                }
                delay(16L)
            }

            delayPausable(120L)
            while (isActive && isPaused) {
                delay(50L)
            }
            if (isActive && _ui.value.phase == Phase.BOT_THINKING) {
                executeShot(
                    angleRad = shot.angleRad,
                    power = shot.power,
                    spinX = shot.spinX,
                    spinY = shot.spinY,
                    cuePowerStat = 5,
                )
            }
        }
    }

    private suspend fun delayPausable(totalMs: Long) {
        var remaining = totalMs
        while (remaining > 0L) {
            val chunk = minOf(remaining, 50L)
            delay(chunk)
            if (!isPaused) {
                remaining -= chunk
            }
        }
    }

    private fun startTurnTimerIfNeeded() {
        timerJob?.cancel()
        val state = _ui.value
        if (state.mode == MatchMode.PRACTICE) return
        if (state.phase != Phase.BREAK && state.phase != Phase.AIMING && state.phase != Phase.BALL_IN_HAND) {
            return
        }

        timerJob = viewModelScope.launch {
            var lastTickSec = -1
            while (isActive) {
                delay(100L)
                if (isPaused) continue
                val cur = _ui.value
                if (cur.phase != Phase.BREAK && cur.phase != Phase.AIMING && cur.phase != Phase.BALL_IN_HAND) {
                    return@launch
                }
                val nextTimer = (cur.turnTimer - 0.1f).coerceAtLeast(0f)
                val sec = nextTimer.toInt()
                if (sec in 1..5 && sec != lastTickSec) {
                    lastTickSec = sec
                    SoundManager.play(Sfx.TIMER_TICK, volume = 0.7f)
                }
                if (nextTimer <= 0f) {
                    onTurnTimeout()
                    return@launch
                } else {
                    _ui.update { it.copy(turnTimer = nextTimer) }
                }
            }
        }
    }

    private fun onTurnTimeout() {
        val state = _ui.value
        SoundManager.play(Sfx.FOUL)
        val nextPlayerTurn = !state.playerTurn
        val nextPhase = if (state.mode == MatchMode.VS_BOT && !nextPlayerTurn) {
            Phase.BOT_THINKING
        } else {
            Phase.BALL_IN_HAND
        }
        val nextGroup = if (nextPlayerTurn) state.playerGroup else state.opponentGroup
        val nextEightReady = isEightReady(state.balls, nextGroup)
        val preview = if (nextPhase == Phase.BALL_IN_HAND) {
            PoolPhysics.computeAim(state.balls, state.aimAngle, nextGroup, nextEightReady)
        } else {
            null
        }

        _ui.update {
            it.copy(
                phase = nextPhase,
                playerTurn = nextPlayerTurn,
                turnTimer = it.maxTurnTimer,
                power = 0f,
                pulling = false,
                comboCount = 0,
                aimPreview = preview,
                bannerText = "TIME UP • BALL IN HAND",
                frameTick = it.frameTick + 1L,
            )
        }
        scheduleBannerClear(2400L)
        if (nextPhase == Phase.BOT_THINKING) {
            startBotTurn(ballInHand = true)
        } else {
            startTurnTimerIfNeeded()
        }
    }

    private fun finishMatch(playerWon: Boolean, reason: String) {
        cancelAllJobs()
        val state = _ui.value
        if (!resultRecorded && state.mode == MatchMode.VS_BOT) {
            resultRecorded = true
            PlayerRepository.recordMatchResult(
                won = playerWon,
                stake = state.salon.stake,
                prize = if (playerWon) state.salon.prize else 0L,
                ballsPotted = playerTotalBallsPotted,
            )
        }

        SoundManager.play(if (playerWon) Sfx.VICTORY else Sfx.DEFEAT)

        val endBanner = when {
            state.mode == MatchMode.PRACTICE && playerWon -> "TABLE CLEARED!"
            playerWon -> "VICTORY!"
            else -> "DEFEAT"
        }

        _ui.update {
            it.copy(
                phase = Phase.MATCH_OVER,
                playerWon = playerWon,
                endReason = reason,
                power = 0f,
                pulling = false,
                aimPreview = null,
                cueStrikeAnim = 0f,
                impactRipples = emptyList(),
                bannerText = endBanner,
                frameTick = it.frameTick + 1L,
            )
        }
    }

    private fun canHumanInteract(state: MatchUi): Boolean {
        if (isPaused) return false
        if (state.phase != Phase.BREAK && state.phase != Phase.AIMING && state.phase != Phase.BALL_IN_HAND) {
            return false
        }
        if (state.mode == MatchMode.VS_BOT && !state.playerTurn) {
            return false
        }
        return true
    }

    private fun computePreviewForState(state: MatchUi, angleRad: Float): AimPreview {
        val group = if (state.playerTurn) state.playerGroup else state.opponentGroup
        val eightReady = isEightReady(state.balls, group, state.mode)
        return PoolPhysics.computeAim(state.balls, angleRad, group, eightReady)
    }

    private fun isEightReady(balls: List<Ball>, group: Group, mode: MatchMode = MatchMode.VS_BOT): Boolean {
        if (mode == MatchMode.PRACTICE) {
            return balls.none { it.number in 1..15 && it.number != 8 && !it.pocketed }
        }
        return when (group) {
            Group.OPEN -> false
            Group.SOLIDS -> balls.none { it.number in 1..7 && !it.pocketed }
            Group.STRIPES -> balls.none { it.number in 9..15 && !it.pocketed }
        }
    }

    private fun suggestAimAngle(balls: List<Ball>, group: Group, eightReady: Boolean): Float {
        val cue = balls.firstOrNull { it.number == 0 } ?: return 0f
        val target = balls
            .filter { !it.pocketed && PoolPhysics.isLegalTarget(it.number, group, eightReady) }
            .minByOrNull { kotlin.math.hypot(it.x - cue.x, it.y - cue.y) }
            ?: return 0f
        return kotlin.math.atan2((target.y - cue.y).toDouble(), (target.x - cue.x).toDouble()).toFloat()
    }

    private fun pickOpponent(mode: MatchMode, salon: SalonDef): Pair<String, Int> {
        if (mode == MatchMode.PASS_AND_PLAY) {
            return "Player 2" to R.drawable.avatar_p2
        }
        if (mode == MatchMode.PRACTICE) {
            return "Practice" to R.drawable.avatar_player
        }
        val pool = listOf(
            "Mara" to R.drawable.avatar_mara,
            "Ryu" to R.drawable.avatar_ryu,
            "Viktor" to R.drawable.avatar_bank,
            "Elena" to R.drawable.avatar_n1,
            "Dante" to R.drawable.avatar_n2,
            "Kira" to R.drawable.avatar_n3,
            "Omar" to R.drawable.avatar_n4,
            "Sofia" to R.drawable.avatar_n5,
        )
        val idx = (salon.id.hashCode().ushr(1) + random.nextInt(pool.size)) % pool.size
        return pool[idx]
    }

    private fun spawnChalkPuff(
        particles: MutableList<Particle>,
        x: Float,
        y: Float,
        shotAngle: Float,
        power: Float,
    ) {
        if (particles.size > MAX_PARTICLES) return
        val count = (5 + (power * 5f).toInt()).coerceIn(5, 10)
        val backAngle = shotAngle + PI.toFloat()
        val speedBase = 2.5f + power * 5.5f
        repeat(count) {
            val spread = (random.nextFloat() - 0.5f) * 2.2f
            val angle = backAngle + spread
            val speed = (0.3f + random.nextFloat() * 0.7f) * speedBase
            val color = if (random.nextBoolean()) 0xFFBAE6FD else 0xFFE0F2FE
            particles.add(
                Particle(
                    x = x + (random.nextFloat() - 0.5f) * 0.4f,
                    y = y + (random.nextFloat() - 0.5f) * 0.4f,
                    vx = cos(angle.toDouble()).toFloat() * speed,
                    vy = sin(angle.toDouble()).toFloat() * speed,
                    color = color,
                    life = 0.22f + random.nextFloat() * 0.26f,
                    radius = 0.16f + random.nextFloat() * 0.22f,
                ),
            )
        }
    }

    private fun spawnBurst(
        particles: MutableList<Particle>,
        x: Float,
        y: Float,
        count: Int,
        color: Long,
        speedScale: Float,
    ) {
        if (particles.size > MAX_PARTICLES) return
        repeat(count) {
            val angle = random.nextFloat() * (2f * PI.toFloat())
            val speed = (0.35f + random.nextFloat() * 0.65f) * speedScale
            particles.add(
                Particle(
                    x = x,
                    y = y,
                    vx = cos(angle.toDouble()).toFloat() * speed,
                    vy = sin(angle.toDouble()).toFloat() * speed,
                    color = color,
                    life = 0.25f + random.nextFloat() * 0.35f,
                    radius = 0.28f + random.nextFloat() * 0.42f,
                ),
            )
        }
    }

    private fun stepParticles(particles: List<Particle>, dt: Float): MutableList<Particle> {
        val next = ArrayList<Particle>(particles.size)
        val damp = (1f - dt * 3.8f).coerceIn(0f, 1f)
        for (i in particles.indices) {
            val p = particles[i]
            val newLife = p.life - dt
            if (newLife > 0f) {
                next.add(
                    p.copy(
                        x = p.x + p.vx * dt,
                        y = p.y + p.vy * dt,
                        vx = p.vx * damp,
                        vy = p.vy * damp,
                        life = newLife,
                    ),
                )
            }
        }
        return next
    }

    private fun stepRipples(ripples: List<ImpactRipple>, dt: Float): MutableList<ImpactRipple> {
        val next = ArrayList<ImpactRipple>(ripples.size)
        for (i in ripples.indices) {
            val r = ripples[i]
            val span = (r.maxRadius - Table.R * 0.6f).coerceAtLeast(1.2f)
            val nextRadius = r.radius + (span / 0.30f) * dt
            val progress = ((nextRadius - Table.R * 0.6f) / span).coerceIn(0f, 1f)
            val nextAlpha = (1f - progress) * 0.9f
            if (nextRadius < r.maxRadius && nextAlpha > 0.02f) {
                next.add(r.copy(radius = nextRadius, alpha = nextAlpha))
            }
        }
        return next
    }

    private fun ballParticleColor(number: Int): Long = when (number) {
        1, 9 -> 0xFFFACC15
        2, 10 -> 0xFF2563EB
        3, 11 -> 0xFFEF4444
        4, 12 -> 0xFF7C3AED
        5, 13 -> 0xFFF97316
        6, 14 -> 0xFF16A34A
        7, 15 -> 0xFF991B1B
        8 -> 0xFF38BDF8
        else -> 0xFFFFFFFF
    }

    private fun normalizeAngle(rad: Float): Float {
        var a = rad
        val twoPi = (2.0 * PI).toFloat()
        while (a > PI) a -= twoPi
        while (a < -PI) a += twoPi
        return a
    }

    private fun resetShotTracking() {
        shotFirstHit = -1
        shotCushionAfterContact = false
        shotPotted.clear()
        shotWasBreak = false
        shotWasEightReady = false
    }

    private fun scheduleBannerClear(delayMs: Long) {
        bannerJob?.cancel()
        bannerJob = viewModelScope.launch {
            delay(delayMs)
            _ui.update { it.copy(bannerText = null) }
        }
    }

    private fun scheduleCalloutClear(delayMs: Long) {
        calloutJob?.cancel()
        calloutJob = viewModelScope.launch {
            delay(delayMs)
            _ui.update { it.copy(calloutText = null) }
        }
    }

    private fun cancelAllJobs() {
        simJob?.cancel()
        timerJob?.cancel()
        botJob?.cancel()
        bannerJob?.cancel()
        calloutJob?.cancel()
        playerEmoteJob?.cancel()
        opponentEmoteJob?.cancel()
    }

    override fun onCleared() {
        cancelAllJobs()
        super.onCleared()
    }

    companion object {
        private const val MIN_SHOT_POWER = 0.04f
        private const val MAX_PARTICLES = 180
        private const val MAX_RIPPLES = 24
        private const val MAX_SHOT_DURATION_SEC = 16f
        private const val CUE_STRIKE_DURATION_SEC = 0.16f
    }
}
