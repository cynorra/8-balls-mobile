package com.rork.ballsurge.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rork.ballsurge.audio.Sfx
import com.rork.ballsurge.audio.SoundManager
import com.rork.ballsurge.data.Catalog
import com.rork.ballsurge.data.PlayerRepository
import com.rork.ballsurge.data.ShareHelper
import com.rork.ballsurge.i18n.tx
import com.rork.ballsurge.game.Ball
import com.rork.ballsurge.game.Group
import com.rork.ballsurge.game.MatchMode
import com.rork.ballsurge.game.MatchUi
import com.rork.ballsurge.game.MatchViewModel
import com.rork.ballsurge.game.Phase
import com.rork.ballsurge.game.render.PoolTableCanvas
import com.rork.ballsurge.ui.theme.SairaCondensed
import com.rork.ballsurge.ui.theme.Surge
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

private val QUICK_EMOTES = listOf(
    "Nice shot!",
    "Good luck!",
    "Oops!",
    "Close one!",
    "🔥",
    "👏",
    "😎",
    "🏆",
)

private val HUD_BALL_COLORS = arrayOf(
    Color(0xFFF7F5EE),
    Color(0xFFFFC21A),
    Color(0xFF1E5BE0),
    Color(0xFFEA1F2A),
    Color(0xFF7A2FE0),
    Color(0xFFFF7316),
    Color(0xFF12A050),
    Color(0xFF9A1E1E),
    Color(0xFF181B22),
    Color(0xFFFFC21A),
    Color(0xFF1E5BE0),
    Color(0xFFEA1F2A),
    Color(0xFF7A2FE0),
    Color(0xFFFF7316),
    Color(0xFF12A050),
    Color(0xFF9A1E1E),
)

@Composable
fun MatchScreen(
    salonId: String,
    mode: MatchMode,
    onExitToLobby: () -> Unit,
    onRematch: () -> Unit,
    opponentName: String? = null,
    opponentAvatarRes: Int? = null,
    viewModel: MatchViewModel = viewModel(),
) {
    LaunchedEffect(salonId, mode, opponentName, opponentAvatarRes) {
        viewModel.startMatch(salonId, mode, opponentName, opponentAvatarRes)
    }

    val ui by viewModel.ui.collectAsState()
    val profile by PlayerRepository.profile.collectAsState()

    var showPauseDialog by remember { mutableStateOf(false) }
    var showSpinOverlay by remember { mutableStateOf(false) }
    var showEmoteOverlay by remember { mutableStateOf(false) }

    LaunchedEffect(showPauseDialog) {
        viewModel.setPaused(showPauseDialog)
    }

    val tableSkin = remember(profile.equippedTableSkinId) {
        Catalog.tableSkin(profile.equippedTableSkinId)
    }
    val activeCue = remember(profile.equippedCueId) {
        Catalog.cue(profile.equippedCueId)
    }
    val playerAvatarRes = remember(profile.avatarId) {
        Catalog.avatar(profile.avatarId).res
    }

    val canHumanAct = when (ui.mode) {
        MatchMode.VS_BOT -> ui.playerTurn
        MatchMode.PRACTICE, MatchMode.PASS_AND_PLAY -> true
    }
    val canAimOrShoot = canHumanAct && (ui.phase == Phase.AIMING || ui.phase == Phase.BREAK)
    val isBallInHand = canHumanAct && ui.phase == Phase.BALL_IN_HAND
    val aimGuideLevel = if (profile.settings.showGuideline) profile.settings.aimGuideLevel else 0

    BackHandler(enabled = true) {
        when {
            ui.phase == Phase.MATCH_OVER -> onExitToLobby()
            showSpinOverlay -> showSpinOverlay = false
            showEmoteOverlay -> showEmoteOverlay = false
            else -> showPauseDialog = !showPauseDialog
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Surge.Charcoal),
    ) {
        // Fullscreen venue background with dark vignette overlay
        Image(
            painter = painterResource(ui.salon.bgRes),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xCC060913),
                            Color(0x66080B14),
                            Color(0xB805070E),
                        ),
                    ),
                ),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color(0x9904060B),
                        ),
                    ),
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 6.dp),
        ) {
            // Top Match HUD
            MatchTopHud(
                ui = ui,
                playerName = if (ui.mode == MatchMode.PASS_AND_PLAY) "Player 1" else profile.name,
                playerAvatarRes = playerAvatarRes,
                onPauseClick = {
                    SoundManager.play(Sfx.UI)
                    showSpinOverlay = false
                    showEmoteOverlay = false
                    showPauseDialog = true
                },
                onMoveCue = {
                    SoundManager.play(Sfx.UI)
                    viewModel.enablePracticeBallInHand()
                },
                onUndo = {
                    SoundManager.play(Sfx.UI)
                    viewModel.undoLastPracticeShot()
                },
                onReRack = {
                    SoundManager.play(Sfx.UI)
                    viewModel.startMatch(salonId, MatchMode.PRACTICE)
                },
            )

            Spacer(modifier = Modifier.height(4.dp))

            // Main Play Area: Power Bar + Pool Table + Side Quick Controls
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val powerBar: @Composable () -> Unit = {
                    VerticalPowerCueBar(
                        power = ui.power,
                        pulling = ui.pulling,
                        enabled = canAimOrShoot,
                        onPowerPull = { p, pulling -> viewModel.setPowerPull(p, pulling) },
                        onRelease = { viewModel.releaseShot() },
                        modifier = Modifier
                            .width(52.dp)
                            .fillMaxHeight()
                            .padding(vertical = 8.dp),
                    )
                }

                val sideControls: @Composable () -> Unit = {
                    SideQuickControls(
                        canAim = canAimOrShoot,
                        spinX = ui.spinX,
                        spinY = ui.spinY,
                        onFineAimDelta = { delta -> viewModel.adjustAimAngle(delta) },
                        onOpenSpin = {
                            SoundManager.play(Sfx.UI)
                            showEmoteOverlay = false
                            showSpinOverlay = !showSpinOverlay
                        },
                        onOpenEmotes = {
                            SoundManager.play(Sfx.UI)
                            showSpinOverlay = false
                            showEmoteOverlay = !showEmoteOverlay
                        },
                        modifier = Modifier
                            .width(54.dp)
                            .fillMaxHeight()
                            .padding(vertical = 8.dp),
                    )
                }

                if (profile.settings.leftHanded) {
                    sideControls()
                } else {
                    powerBar()
                }

                // Center Table Viewport
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(horizontal = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    PoolTableCanvas(
                        balls = ui.balls,
                        phase = ui.phase,
                        playerTurn = canHumanAct,
                        isBreakShot = ui.isBreakShot,
                        aimAngle = ui.aimAngle,
                        power = ui.power,
                        pulling = ui.pulling,
                        aimPreview = ui.aimPreview,
                        particles = ui.particles,
                        tableSkin = tableSkin,
                        cue = activeCue,
                        aimGuideLevel = aimGuideLevel,
                        frameTick = ui.frameTick,
                        onAimChange = { angle -> viewModel.setAimAngle(angle) },
                        onCueBallDrag = { tx, ty -> viewModel.moveCueBall(tx, ty) },
                        onCueBallDrop = {},
                        aimSensitivity = profile.settings.aimSensitivity,
                        tapToAim = profile.settings.tapToAim,
                        chalkId = profile.equippedChalkId,
                        ballSkinId = profile.equippedBallSkinId,
                        cueStrikeAnim = ui.cueStrikeAnim,
                        cueStrikeAngle = ui.cueStrikeAngle,
                        cueStrikeX = ui.cueStrikeX,
                        cueStrikeY = ui.cueStrikeY,
                        impactRipples = ui.impactRipples,
                        modifier = Modifier.fillMaxSize(),
                    )

                    // Combo Streak Badge
                    androidx.compose.animation.AnimatedVisibility(
                        visible = ui.comboCount >= 2 && ui.phase != Phase.MATCH_OVER,
                        enter = fadeIn() + scaleIn(initialScale = 0.8f),
                        exit = fadeOut() + scaleOut(targetScale = 0.8f),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 4.dp),
                    ) {
                        ComboStreakBadge(comboCount = ui.comboCount)
                    }

                    // Ball-in-hand Confirm Chip
                    androidx.compose.animation.AnimatedVisibility(
                        visible = isBallInHand,
                        enter = fadeIn() + slideInVertically { it / 2 },
                        exit = fadeOut() + slideOutVertically { it / 2 },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 8.dp),
                    ) {
                        BallInHandConfirmChip(
                            onConfirm = { viewModel.confirmCueBall() },
                        )
                    }
                }

                if (profile.settings.leftHanded) {
                    powerBar()
                } else {
                    sideControls()
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            // Animated Bottom Ball Return Tray
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                BallReturnTray(pocketedOrder = ui.pocketedOrder)
            }
        }

        // Non-blocking Animated Banner & Callout Overlay
        MatchBannerOverlay(
            bannerText = ui.bannerText,
            calloutText = ui.calloutText,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 66.dp),
        )

        // Spin Ball Overlay
        AnimatedVisibility(
            visible = showSpinOverlay && ui.phase != Phase.MATCH_OVER,
            enter = fadeIn() + scaleIn(initialScale = 0.9f),
            exit = fadeOut() + scaleOut(targetScale = 0.9f),
            modifier = Modifier.fillMaxSize(),
        ) {
            SpinOverlay(
                spinX = ui.spinX,
                spinY = ui.spinY,
                onSpinChange = { sx, sy -> viewModel.setSpin(sx, sy) },
                onReset = {
                    SoundManager.play(Sfx.UI)
                    viewModel.setSpin(0f, 0f)
                },
                onDismiss = { showSpinOverlay = false },
            )
        }

        // Quick Emote Picker Overlay
        AnimatedVisibility(
            visible = showEmoteOverlay && ui.phase != Phase.MATCH_OVER,
            enter = fadeIn() + scaleIn(initialScale = 0.92f),
            exit = fadeOut() + scaleOut(targetScale = 0.92f),
            modifier = Modifier.fillMaxSize(),
        ) {
            EmotePickerOverlay(
                onSelect = { emote ->
                    viewModel.sendEmote(emote)
                    showEmoteOverlay = false
                },
                onDismiss = { showEmoteOverlay = false },
            )
        }

        // Pause Dialog
        AnimatedVisibility(
            visible = showPauseDialog && ui.phase != Phase.MATCH_OVER,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize(),
        ) {
            PauseOverlay(
                mode = ui.mode,
                salonName = ui.salon.name,
                onResume = {
                    SoundManager.play(Sfx.UI)
                    showPauseDialog = false
                },
                onRestart = {
                    SoundManager.play(Sfx.UI)
                    showPauseDialog = false
                    viewModel.startMatch(salonId, mode, opponentName, opponentAvatarRes)
                },
                onForfeitAndExit = {
                    SoundManager.play(Sfx.UI)
                    showPauseDialog = false
                    if (ui.mode == MatchMode.VS_BOT) {
                        viewModel.forfeit()
                    }
                    onExitToLobby()
                },
            )
        }

        // Match Over Result Overlay
        AnimatedVisibility(
            visible = ui.phase == Phase.MATCH_OVER,
            enter = fadeIn() + scaleIn(initialScale = 0.92f),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize(),
        ) {
            MatchResultOverlay(
                ui = ui,
                playerCoins = profile.coins,
                onRematch = {
                    SoundManager.play(Sfx.UI)
                    onRematch()
                },
                onExitToLobby = {
                    SoundManager.play(Sfx.UI)
                    onExitToLobby()
                },
            )
        }
    }
}

@Composable
private fun MatchTopHud(
    ui: MatchUi,
    playerName: String,
    playerAvatarRes: Int,
    onPauseClick: () -> Unit,
    onMoveCue: () -> Unit,
    onUndo: () -> Unit,
    onReRack: () -> Unit,
) {
    val playerActive = ui.playerTurn && ui.phase != Phase.MATCH_OVER
    val opponentActive = !ui.playerTurn && ui.phase != Phase.MATCH_OVER

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        // Left: Player HUD Card + Emote
        Box(modifier = Modifier.weight(1f)) {
            PlayerHudCard(
                name = playerName,
                avatarRes = playerAvatarRes,
                group = ui.playerGroup,
                balls = ui.balls,
                active = playerActive,
                alignRight = false,
            )
            if (ui.playerEmote != null) {
                EmoteBubble(
                    text = ui.playerEmote,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 48.dp),
                )
            }
        }

        // Center: Prize Pool, Salon Name, Turn Timer
        Column(
            modifier = Modifier
                .widthIn(min = 148.dp, max = 210.dp)
                .padding(horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(Surge.NavyDeep, Surge.Navy, Surge.NavyDeep),
                        ),
                    )
                    .border(1.dp, Surge.GoldTrim.copy(alpha = 0.75f), RoundedCornerShape(50))
                    .padding(horizontal = 12.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.EmojiEvents,
                    contentDescription = null,
                    tint = Surge.Gold,
                    modifier = Modifier.size(14.dp),
                )
                val centerLabel = when (ui.mode) {
                    MatchMode.VS_BOT -> Catalog.formatChips(ui.salon.prize)
                    MatchMode.PRACTICE -> "PRACTICE"
                    MatchMode.PASS_AND_PLAY -> "2P LOCAL"
                }
                Text(
                    text = centerLabel,
                    fontFamily = SairaCondensed,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp,
                    color = Surge.Gold,
                    maxLines = 1,
                )
            }

            Text(
                text = ui.salon.name.uppercase(),
                fontFamily = SairaCondensed,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                color = Surge.TextDim,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            if (ui.mode != MatchMode.PRACTICE) {
                Spacer(modifier = Modifier.height(2.dp))
                val progress = if (ui.maxTurnTimer > 0f) {
                    (ui.turnTimer / ui.maxTurnTimer).coerceIn(0f, 1f)
                } else {
                    1f
                }
                val barColor = when {
                    ui.turnTimer <= 6f -> Surge.Loss
                    ui.turnTimer <= 12f -> Surge.Gold
                    else -> Surge.Cyan
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.86f)
                        .height(5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.14f)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(50))
                            .background(barColor),
                    )
                }
            }
        }

        // Right: Practice Stats or Opponent HUD Card + Emote + Pause Button
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.End,
        ) {
            Box(modifier = Modifier.weight(1f)) {
                if (ui.mode == MatchMode.PRACTICE) {
                    PracticeStatsCard(
                        pottedCount = ui.playerPotted.size,
                        shotCount = ui.shotNumber,
                        canUndo = ui.canUndoPractice,
                        onUndo = onUndo,
                        onMoveCue = onMoveCue,
                        onReRack = onReRack,
                    )
                } else {
                    PlayerHudCard(
                        name = ui.opponentName,
                        avatarRes = ui.opponentAvatarRes,
                        group = ui.opponentGroup,
                        balls = ui.balls,
                        active = opponentActive,
                        alignRight = true,
                    )
                    if (ui.opponentEmote != null) {
                        EmoteBubble(
                            text = ui.opponentEmote,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(end = 48.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            IconButton(
                onClick = onPauseClick,
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(Surge.Panel)
                    .border(1.dp, Surge.Stroke, CircleShape),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Pause,
                    contentDescription = "Pause",
                    tint = Surge.Text,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun PracticeStatsCard(
    pottedCount: Int,
    shotCount: Int,
    canUndo: Boolean,
    onUndo: () -> Unit,
    onMoveCue: () -> Unit,
    onReRack: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.horizontalGradient(
                    colors = listOf(Surge.Panel, Surge.Navy.copy(alpha = 0.92f)),
                ),
            )
            .border(1.dp, Surge.Cyan.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.Start,
        ) {
            Text(
                text = "POTTED: $pottedCount/15",
                fontFamily = SairaCondensed,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 12.sp,
                color = Surge.Cyan,
                maxLines = 1,
            )
            Text(
                text = "SHOTS: $shotCount",
                fontFamily = SairaCondensed,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                color = Surge.TextDim,
                maxLines = 1,
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (canUndo) Surge.EmeraldDeep else Color(0xFF1F273B))
                    .border(
                        1.dp,
                        if (canUndo) Surge.Win.copy(alpha = 0.75f) else Surge.Stroke,
                        RoundedCornerShape(8.dp),
                    )
                    .alpha(if (canUndo) 1f else 0.45f)
                    .clickable(enabled = canUndo, onClick = onUndo)
                    .padding(horizontal = 6.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "UNDO",
                    fontFamily = SairaCondensed,
                    fontWeight = FontWeight.Black,
                    fontSize = 10.sp,
                    color = Color.White,
                    maxLines = 1,
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Surge.Royal)
                    .border(1.dp, Surge.Cyan.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                    .clickable(onClick = onMoveCue)
                    .padding(horizontal = 6.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "MOVE CUE",
                    fontFamily = SairaCondensed,
                    fontWeight = FontWeight.Black,
                    fontSize = 10.sp,
                    color = Color.White,
                    maxLines = 1,
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Surge.OrangeDeep)
                    .border(1.dp, Surge.Gold.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                    .clickable(onClick = onReRack)
                    .padding(horizontal = 6.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "RE-RACK",
                    fontFamily = SairaCondensed,
                    fontWeight = FontWeight.Black,
                    fontSize = 10.sp,
                    color = Color.White,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun ComboStreakBadge(comboCount: Int) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(
                Brush.horizontalGradient(
                    colors = listOf(Color(0xE6B45309), Color(0xF0EA580C), Color(0xE6F59E0B)),
                ),
            )
            .border(1.5.dp, Surge.Gold, RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = "🔥 ${comboCount}x STREAK",
            fontFamily = SairaCondensed,
            fontWeight = FontWeight.Black,
            fontSize = 12.sp,
            letterSpacing = 0.6.sp,
            color = Color.White,
            maxLines = 1,
        )
    }
}

@Composable
private fun BallReturnTray(pocketedOrder: List<Int>) {
    Row(
        modifier = Modifier
            .widthIn(min = 240.dp, max = 380.dp)
            .height(28.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xE61F273B),
                        Color(0xF20D121F),
                        Color(0xE6192030),
                    ),
                ),
            )
            .border(
                width = 1.dp,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xFF3E4A66),
                        Surge.GoldTrim.copy(alpha = 0.65f),
                        Color(0xFF3E4A66),
                    ),
                ),
                shape = RoundedCornerShape(14.dp),
            )
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
    ) {
        if (pocketedOrder.isEmpty()) {
            Text(
                text = "BALL RETURN",
                fontFamily = SairaCondensed,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                letterSpacing = 1.6.sp,
                color = Surge.TextDim.copy(alpha = 0.45f),
                maxLines = 1,
            )
        } else {
            pocketedOrder.forEach { ballNum ->
                ReturnTrayBall(number = ballNum)
            }
        }
    }
}

@Composable
private fun ReturnTrayBall(number: Int) {
    val popScale = remember(number) { Animatable(0.35f) }
    LaunchedEffect(number) {
        popScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium,
            ),
        )
    }

    val baseColor = HUD_BALL_COLORS[number.coerceIn(0, HUD_BALL_COLORS.lastIndex)]
    val isStripe = number in 9..15

    Box(
        modifier = Modifier
            .size(20.dp)
            .scale(popScale.value)
            .clip(CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = size.minDimension * 0.5f
            if (isStripe) {
                drawCircle(color = Color(0xFFF6F4EC), radius = r)
                drawRect(
                    color = baseColor,
                    topLeft = Offset(0f, size.height * 0.24f),
                    size = Size(size.width, size.height * 0.52f),
                )
            } else {
                drawCircle(color = baseColor, radius = r)
            }
            // Subtle bottom rim shading
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Transparent, Color(0x55000000)),
                    center = Offset(size.width * 0.4f, size.height * 0.35f),
                    radius = r * 1.15f,
                ),
                radius = r,
            )
            // White number badge center
            if (number > 0) {
                drawCircle(
                    color = Color(0xFFF8F7F2),
                    radius = r * 0.46f,
                )
            }
            // Specular highlight
            drawCircle(
                color = Color.White.copy(alpha = 0.42f),
                radius = r * 0.24f,
                center = Offset(size.width * 0.32f, size.height * 0.26f),
            )
            if (number == 8) {
                drawCircle(
                    color = Surge.Gold.copy(alpha = 0.85f),
                    radius = r - 0.5.dp.toPx(),
                    style = Stroke(width = 1.dp.toPx()),
                )
            }
        }
        if (number > 0) {
            Text(
                text = number.toString(),
                fontFamily = SairaCondensed,
                fontWeight = FontWeight.Black,
                fontSize = 8.sp,
                lineHeight = 8.sp,
                color = Color(0xFF11131A),
                textAlign = TextAlign.Center,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun PlayerHudCard(
    name: String,
    avatarRes: Int,
    group: Group,
    balls: List<Ball>,
    active: Boolean,
    alignRight: Boolean,
) {
    val borderColor = if (active) Surge.Gold else Surge.Stroke
    val bgBrush = if (active) {
        Brush.horizontalGradient(
            colors = listOf(Surge.PanelHi, Surge.Navy.copy(alpha = 0.92f)),
        )
    } else {
        Brush.horizontalGradient(
            colors = listOf(Surge.Panel, Surge.Panel),
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bgBrush)
            .border(
                width = if (active) 1.5.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(14.dp),
            )
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (alignRight) Arrangement.End else Arrangement.Start,
    ) {
        val avatarBox: @Composable () -> Unit = {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .border(
                        width = if (active) 2.dp else 1.dp,
                        color = if (active) Surge.Gold else Surge.Stroke,
                        shape = CircleShape,
                    ),
            ) {
                Image(
                    painter = painterResource(avatarRes),
                    contentDescription = name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        val infoColumn: @Composable () -> Unit = {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp),
                horizontalAlignment = if (alignRight) Alignment.End else Alignment.Start,
                verticalArrangement = Arrangement.Center,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (alignRight) {
                        GroupBadge(group = group)
                    }
                    Text(
                        text = name,
                        fontFamily = SairaCondensed,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp,
                        color = if (active) Surge.Text else Surge.TextDim,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!alignRight) {
                        GroupBadge(group = group)
                    }
                }
                Spacer(modifier = Modifier.height(3.dp))
                TargetBallsMiniRow(
                    group = group,
                    balls = balls,
                    alignRight = alignRight,
                )
            }
        }

        if (alignRight) {
            infoColumn()
            avatarBox()
        } else {
            avatarBox()
            infoColumn()
        }
    }
}

@Composable
private fun GroupBadge(group: Group) {
    val (label, color) = when (group) {
        Group.SOLIDS -> "SOLIDS 1-7" to Surge.Gold
        Group.STRIPES -> "STRIPES 9-15" to Surge.Cyan
        Group.OPEN -> "OPEN" to Surge.TextDim
    }
    Text(
        text = label,
        fontFamily = SairaCondensed,
        fontWeight = FontWeight.Bold,
        fontSize = 10.sp,
        color = color,
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(color.copy(alpha = 0.16f))
            .padding(horizontal = 5.dp, vertical = 1.dp),
    )
}

@Composable
private fun TargetBallsMiniRow(
    group: Group,
    balls: List<Ball>,
    alignRight: Boolean,
) {
    val targetNumbers = when (group) {
        Group.SOLIDS -> (1..7).toList()
        Group.STRIPES -> (9..15).toList()
        Group.OPEN -> emptyList()
    }

    if (targetNumbers.isEmpty()) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(7) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.12f))
                        .border(0.75.dp, Color.White.copy(alpha = 0.22f), CircleShape),
                )
            }
        }
        return
    }

    val pocketedSet = balls.asSequence().filter { it.pocketed }.map { it.number }.toSet()
    val allCleared = targetNumbers.all { it in pocketedSet }
    val displayBalls = if (allCleared) listOf(8) else targetNumbers
    val ordered = if (alignRight) displayBalls.reversed() else displayBalls

    Row(
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (num in ordered) {
            val isPocketed = num in pocketedSet
            MiniPoolBall(
                number = num,
                pocketed = isPocketed,
            )
        }
    }
}

@Composable
private fun MiniPoolBall(
    number: Int,
    pocketed: Boolean,
) {
    val baseColor = HUD_BALL_COLORS[number.coerceIn(0, HUD_BALL_COLORS.lastIndex)]
    val isStripe = number in 9..15
    Box(
        modifier = Modifier
            .size(14.dp)
            .alpha(if (pocketed) 0.22f else 1f),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = size.minDimension * 0.5f
            if (isStripe) {
                drawCircle(color = Color(0xFFF6F4EC), radius = r)
                drawRect(
                    color = baseColor,
                    topLeft = Offset(0f, size.height * 0.26f),
                    size = Size(size.width, size.height * 0.48f),
                )
            } else {
                drawCircle(color = baseColor, radius = r)
            }
            if (number == 8) {
                drawCircle(
                    color = Surge.Gold,
                    radius = r,
                    style = Stroke(width = 1.4.dp.toPx()),
                )
            } else {
                drawCircle(
                    color = Color.White.copy(alpha = 0.35f),
                    radius = r * 0.36f,
                    center = Offset(size.width * 0.35f, size.height * 0.32f),
                )
            }
        }
    }
}

@Composable
private fun EmoteBubble(
    text: String,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xF21B2236))
            .border(1.dp, Surge.Gold.copy(alpha = 0.8f), RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 2.dp),
    ) {
        Text(
            text = text,
            fontFamily = SairaCondensed,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            color = Surge.Text,
            maxLines = 1,
        )
    }
}

@Composable
private fun VerticalPowerCueBar(
    power: Float,
    pulling: Boolean,
    enabled: Boolean,
    onPowerPull: (Float, Boolean) -> Unit,
    onRelease: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val latestEnabled by rememberUpdatedState(enabled)
    val latestOnPowerPull by rememberUpdatedState(onPowerPull)
    val latestOnRelease by rememberUpdatedState(onRelease)
    var cancelledBySlide by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.alpha(if (enabled) 1f else 0.4f),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = when {
                cancelledBySlide -> "CANCEL"
                pulling && power < 0.05f -> "CANCEL"
                else -> "${(power * 100).roundToInt()}%"
            },
            fontFamily = SairaCondensed,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 11.sp,
            color = when {
                cancelledBySlide -> Surge.Loss
                pulling && power < 0.05f -> Surge.TextDim
                power > 0.78f -> Surge.Loss
                power > 0.45f -> Surge.Gold
                else -> Surge.Text
            },
            maxLines = 1,
        )

        Spacer(modifier = Modifier.height(4.dp))

        Box(
            modifier = Modifier
                .width(38.dp)
                .weight(1f)
                .clip(RoundedCornerShape(19.dp))
                .background(if (cancelledBySlide) Color(0xCC2A0E14) else Color(0xCC0A0E1A))
                .border(
                    width = 1.5.dp,
                    color = when {
                        cancelledBySlide -> Surge.Loss
                        pulling -> Surge.Gold
                        else -> Surge.Stroke
                    },
                    shape = RoundedCornerShape(19.dp),
                )
                .pointerInput(Unit) {
                    val cancelThresholdPx = 64.dp.toPx()
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        if (!latestEnabled) return@awaitEachGesture
                        down.consume()

                        val startX = down.position.x
                        val startY = down.position.y
                        val maxPullPx = (size.height * 0.78f).coerceAtLeast(120f)
                        var currentPower = 0f
                        var isCancelled = false
                        var lastStep = 0
                        cancelledBySlide = false
                        latestOnPowerPull(0f, true)

                        try {
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id }
                                    ?: event.changes.firstOrNull()
                                    ?: break
                                if (!change.pressed) {
                                    change.consume()
                                    if (isCancelled || currentPower < 0.05f) {
                                        latestOnPowerPull(0f, false)
                                    } else {
                                        latestOnRelease()
                                    }
                                    break
                                }
                                if (change.positionChanged()) {
                                    val horizDist = abs(change.position.x - startX)
                                    isCancelled = horizDist > cancelThresholdPx
                                    cancelledBySlide = isCancelled
                                    if (isCancelled) {
                                        currentPower = 0f
                                        lastStep = 0
                                        latestOnPowerPull(0f, true)
                                    } else {
                                        val dragDown = (change.position.y - startY).coerceAtLeast(0f)
                                        currentPower = (dragDown / maxPullPx).coerceIn(0f, 1f)
                                        val step = when {
                                            currentPower >= 0.98f -> 4
                                            currentPower >= 0.75f -> 3
                                            currentPower >= 0.50f -> 2
                                            currentPower >= 0.25f -> 1
                                            else -> 0
                                        }
                                        if (step > lastStep) {
                                            SoundManager.play(
                                                Sfx.CUE_POWER,
                                                volume = 0.28f + step * 0.12f,
                                                rate = 0.92f + step * 0.08f,
                                            )
                                            SoundManager.vibrate(8L)
                                        }
                                        lastStep = step
                                        latestOnPowerPull(currentPower, true)
                                    }
                                    change.consume()
                                }
                            }
                        } finally {
                            cancelledBySlide = false
                        }
                    }
                },
        ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(4.dp)) {
                val trackW = size.width
                val trackH = size.height
                val clamped = power.coerceIn(0f, 1f)

                // Subtle tick marks
                for (i in 1..9) {
                    val y = trackH * (i / 10f)
                    drawLine(
                        color = Color.White.copy(alpha = 0.14f),
                        start = Offset(trackW * 0.2f, y),
                        end = Offset(trackW * 0.8f, y),
                        strokeWidth = 1.dp.toPx(),
                    )
                }

                // Gradient power fill from top down
                if (clamped > 0.005f) {
                    val fillH = trackH * clamped
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Surge.Win,
                                Surge.Gold,
                                Surge.Orange,
                                Surge.Crimson,
                            ),
                            startY = 0f,
                            endY = trackH,
                        ),
                        topLeft = Offset(0f, 0f),
                        size = Size(trackW, fillH),
                        cornerRadius = CornerRadius(trackW * 0.45f, trackW * 0.45f),
                    )
                }

                // Visual cue stick handle moving down with pull
                val cueTop = (trackH * 0.05f) + (trackH * 0.72f * clamped)
                val cueCenterX = trackW * 0.5f

                // Cue tip
                drawRoundRect(
                    color = Color(0xFF38BDF8),
                    topLeft = Offset(cueCenterX - 3.dp.toPx(), cueTop),
                    size = Size(6.dp.toPx(), 4.dp.toPx()),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                )
                // Ferrule
                drawRect(
                    color = Color(0xFFF7F5EE),
                    topLeft = Offset(cueCenterX - 3.dp.toPx(), cueTop + 4.dp.toPx()),
                    size = Size(6.dp.toPx(), 5.dp.toPx()),
                )
                // Shaft + grip
                val shaftBottom = (trackH - 2.dp.toPx()).coerceAtLeast(cueTop + 14.dp.toPx())
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFFE7C796), Color(0xFF8A4B22), Color(0xFF2B1B12)),
                        startY = cueTop + 9.dp.toPx(),
                        endY = shaftBottom,
                    ),
                    topLeft = Offset(cueCenterX - 4.dp.toPx(), cueTop + 9.dp.toPx()),
                    size = Size(8.dp.toPx(), (shaftBottom - (cueTop + 9.dp.toPx())).coerceAtLeast(6.dp.toPx())),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                )
            }
        }
    }
}

@Composable
private fun SideQuickControls(
    canAim: Boolean,
    spinX: Float,
    spinY: Float,
    onFineAimDelta: (Float) -> Unit,
    onOpenSpin: () -> Unit,
    onOpenEmotes: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
    ) {
        // Fine Aim - (supports tap & hold-to-repeat)
        HoldRepeatCircleButton(
            enabled = canAim,
            onStep = { onFineAimDelta(-0.008f) },
        ) {
            Icon(
                imageVector = Icons.Rounded.Remove,
                contentDescription = "Fine Aim Left",
                tint = Surge.Text,
                modifier = Modifier.size(20.dp),
            )
        }

        // Fine Aim + (supports tap & hold-to-repeat)
        HoldRepeatCircleButton(
            enabled = canAim,
            onStep = { onFineAimDelta(0.008f) },
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "Fine Aim Right",
                tint = Surge.Text,
                modifier = Modifier.size(20.dp),
            )
        }

        // Spin Ball button
        ControlCircleButton(
            enabled = canAim,
            highlighted = spinX != 0f || spinY != 0f,
            onClick = onOpenSpin,
        ) {
            Canvas(modifier = Modifier.size(28.dp)) {
                val r = size.minDimension * 0.5f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFFFFFF), Color(0xFFE2DFD5), Color(0xFFBDB9AD)),
                        center = Offset(size.width * 0.36f, size.height * 0.34f),
                        radius = r * 1.2f,
                    ),
                    radius = r,
                )
                drawLine(
                    color = Color.Black.copy(alpha = 0.14f),
                    start = Offset(r, 2f),
                    end = Offset(r, size.height - 2f),
                    strokeWidth = 1f,
                )
                drawLine(
                    color = Color.Black.copy(alpha = 0.14f),
                    start = Offset(2f, r),
                    end = Offset(size.width - 2f, r),
                    strokeWidth = 1f,
                )
                val dotX = r + spinX.coerceIn(-1f, 1f) * (r * 0.62f)
                val dotY = r - spinY.coerceIn(-1f, 1f) * (r * 0.62f)
                drawCircle(
                    color = Color(0xFFEA1F2A),
                    radius = r * 0.24f,
                    center = Offset(dotX, dotY),
                )
            }
        }

        // Emote button
        ControlCircleButton(
            enabled = true,
            onClick = onOpenEmotes,
        ) {
            Icon(
                imageVector = Icons.Rounded.ChatBubbleOutline,
                contentDescription = "Emotes",
                tint = Surge.Gold,
                modifier = Modifier.size(19.dp),
            )
        }
    }
}

@Composable
private fun HoldRepeatCircleButton(
    enabled: Boolean,
    onStep: () -> Unit,
    content: @Composable () -> Unit,
) {
    val latestEnabled by rememberUpdatedState(enabled)
    val latestOnStep by rememberUpdatedState(onStep)
    val scope = rememberCoroutineScope()
    var pressed by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .size(42.dp)
            .alpha(if (enabled) 1f else 0.42f)
            .clip(CircleShape)
            .background(if (pressed) Surge.Navy else Surge.Panel)
            .border(
                width = if (pressed) 1.5.dp else 1.dp,
                color = if (pressed) Surge.Gold else Surge.Stroke,
                shape = CircleShape,
            )
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (!latestEnabled) return@awaitEachGesture
                    down.consume()
                    pressed = true
                    latestOnStep()
                    val repeatJob = scope.launch {
                        delay(260L)
                        while (isActive && latestEnabled) {
                            latestOnStep()
                            delay(60L)
                        }
                    }
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id }
                                ?: event.changes.firstOrNull()
                                ?: break
                            if (!change.pressed) {
                                change.consume()
                                break
                            }
                        }
                    } finally {
                        repeatJob.cancel()
                        pressed = false
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
private fun ControlCircleButton(
    enabled: Boolean,
    highlighted: Boolean = false,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(42.dp)
            .alpha(if (enabled) 1f else 0.42f)
            .clip(CircleShape)
            .background(if (highlighted) Surge.Navy else Surge.Panel)
            .border(
                width = if (highlighted) 1.5.dp else 1.dp,
                color = if (highlighted) Surge.Cyan else Surge.Stroke,
                shape = CircleShape,
            )
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
private fun BallInHandConfirmChip(
    onConfirm: () -> Unit,
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(
                Brush.horizontalGradient(
                    colors = listOf(Surge.Emerald, Surge.Win),
                ),
            )
            .border(1.5.dp, Color.White.copy(alpha = 0.7f), RoundedCornerShape(50))
            .clickable(onClick = onConfirm)
            .padding(horizontal = 18.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.Check,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = "PLACE BALL • CONFIRM",
            fontFamily = SairaCondensed,
            fontWeight = FontWeight.Black,
            fontSize = 14.sp,
            color = Color.White,
            letterSpacing = 0.8.sp,
        )
    }
}

@Composable
private fun MatchBannerOverlay(
    bannerText: String?,
    calloutText: String?,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        AnimatedVisibility(
            visible = !bannerText.isNullOrBlank(),
            enter = fadeIn() + scaleIn(initialScale = 0.86f),
            exit = fadeOut() + scaleOut(targetScale = 0.92f),
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xE60B1328),
                                Color(0xF2152347),
                                Color(0xE60B1328),
                            ),
                        ),
                    )
                    .border(1.2.dp, Surge.Gold.copy(alpha = 0.85f), RoundedCornerShape(50))
                    .padding(horizontal = 22.dp, vertical = 6.dp),
            ) {
                Text(
                    text = bannerText.orEmpty(),
                    fontFamily = SairaCondensed,
                    fontWeight = FontWeight.Black,
                    fontSize = 16.sp,
                    color = Surge.Gold,
                    letterSpacing = 1.sp,
                )
            }
        }

        AnimatedVisibility(
            visible = !calloutText.isNullOrBlank(),
            enter = fadeIn() + scaleIn(initialScale = 0.75f),
            exit = fadeOut() + scaleOut(targetScale = 0.9f),
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(Surge.OrangeDeep, Surge.Orange, Surge.Gold),
                        ),
                    )
                    .padding(horizontal = 18.dp, vertical = 4.dp),
            ) {
                Text(
                    text = calloutText.orEmpty(),
                    fontFamily = SairaCondensed,
                    fontWeight = FontWeight.Black,
                    fontSize = 15.sp,
                    color = Color.White,
                    letterSpacing = 0.8.sp,
                )
            }
        }
    }
}

@Composable
private fun SpinOverlay(
    spinX: Float,
    spinY: Float,
    onSpinChange: (Float, Float) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    val latestOnSpinChange by rememberUpdatedState(onSpinChange)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x9904060C))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .width(248.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Surge.PanelHi)
                .border(1.5.dp, Surge.GoldTrim.copy(alpha = 0.7f), RoundedCornerShape(20.dp))
                .clickable(enabled = false, onClick = {})
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "CUE BALL SPIN",
                    fontFamily = SairaCondensed,
                    fontWeight = FontWeight.Black,
                    fontSize = 17.sp,
                    color = Surge.Text,
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(28.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = Surge.TextDim,
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Canvas(
                modifier = Modifier
                    .size(148.dp)
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            fun updateSpin(pos: Offset) {
                                val cx = size.width * 0.5f
                                val cy = size.height * 0.5f
                                val maxR = (size.width.coerceAtMost(size.height) * 0.5f) * 0.78f
                                val dx = pos.x - cx
                                val dy = cy - pos.y // +Y is top spin (follow)
                                val dist = hypot(dx.toDouble(), dy.toDouble()).toFloat()
                                val scale = if (dist > maxR && dist > 0f) maxR / dist else 1f
                                val sx = ((dx * scale) / maxR).coerceIn(-1f, 1f)
                                val sy = ((dy * scale) / maxR).coerceIn(-1f, 1f)
                                latestOnSpinChange(sx, sy)
                            }
                            updateSpin(down.position)
                            down.consume()

                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id }
                                    ?: event.changes.firstOrNull()
                                    ?: break
                                if (!change.pressed) {
                                    change.consume()
                                    break
                                }
                                if (change.positionChanged()) {
                                    updateSpin(change.position)
                                    change.consume()
                                }
                            }
                        }
                    },
            ) {
                val cx = size.width * 0.5f
                val cy = size.height * 0.5f
                val r = size.minDimension * 0.48f

                // Cue ball shading
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFFFFFFF),
                            Color(0xFFF3F0E6),
                            Color(0xFFC9C3B4),
                        ),
                        center = Offset(cx - r * 0.25f, cy - r * 0.25f),
                        radius = r * 1.35f,
                    ),
                    radius = r,
                    center = Offset(cx, cy),
                )

                // Safe spin ring
                drawCircle(
                    color = Color.Black.copy(alpha = 0.16f),
                    radius = r * 0.78f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.2.dp.toPx()),
                )

                // Crosshair
                drawLine(
                    color = Color.Black.copy(alpha = 0.18f),
                    start = Offset(cx - r * 0.8f, cy),
                    end = Offset(cx + r * 0.8f, cy),
                    strokeWidth = 1.dp.toPx(),
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = Color.Black.copy(alpha = 0.18f),
                    start = Offset(cx, cy - r * 0.8f),
                    end = Offset(cx, cy + r * 0.8f),
                    strokeWidth = 1.dp.toPx(),
                    cap = StrokeCap.Round,
                )

                // Red impact dot
                val dotX = cx + spinX.coerceIn(-1f, 1f) * (r * 0.78f)
                val dotY = cy - spinY.coerceIn(-1f, 1f) * (r * 0.78f)
                drawCircle(
                    color = Color(0x44EA1F2A),
                    radius = r * 0.22f,
                    center = Offset(dotX, dotY),
                )
                drawCircle(
                    color = Color(0xFFEA1F2A),
                    radius = r * 0.13f,
                    center = Offset(dotX, dotY),
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onReset,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "RESET",
                        fontFamily = SairaCondensed,
                        fontWeight = FontWeight.Bold,
                    )
                }

                Button(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = Surge.Orange),
                    contentPadding = PaddingValues(vertical = 6.dp),
                ) {
                    Text(
                        text = "DONE",
                        fontFamily = SairaCondensed,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                    )
                }
            }
        }
    }
}

@Composable
private fun EmotePickerOverlay(
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x8804060C))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .width(320.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Surge.PanelHi)
                .border(1.2.dp, Surge.GoldTrim.copy(alpha = 0.7f), RoundedCornerShape(18.dp))
                .clickable(enabled = false, onClick = {})
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "QUICK CHAT",
                fontFamily = SairaCondensed,
                fontWeight = FontWeight.Black,
                fontSize = 16.sp,
                color = Surge.Gold,
            )
            Spacer(modifier = Modifier.height(10.dp))

            val rows = QUICK_EMOTES.chunked(2)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (row in rows) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        for (emote in row) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Surge.Navy.copy(alpha = 0.85f))
                                    .border(1.dp, Surge.Stroke, RoundedCornerShape(10.dp))
                                    .clickable { onSelect(emote) }
                                    .padding(vertical = 8.dp, horizontal = 6.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = emote,
                                    fontFamily = SairaCondensed,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = Surge.Text,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PauseOverlay(
    mode: MatchMode,
    salonName: String,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onForfeitAndExit: () -> Unit,
) {
    var showRules by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xB804060D))
            .clickable(onClick = onResume),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .width(320.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(Surge.PanelHi)
                .border(1.5.dp, Surge.GoldTrim.copy(alpha = 0.75f), RoundedCornerShape(22.dp))
                .clickable(enabled = false, onClick = {})
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = tx("PAUSED", "DURAKLATILDI"),
                fontFamily = SairaCondensed,
                fontWeight = FontWeight.Black,
                fontSize = 26.sp,
                color = Surge.Gold,
            )
            Text(
                text = salonName.uppercase(),
                fontFamily = SairaCondensed,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = Surge.TextDim,
            )

            Spacer(modifier = Modifier.height(14.dp))

            if (showRules) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0x66060C20))
                        .border(1.dp, Surge.Stroke, RoundedCornerShape(12.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = tx(
                            "• Drag table to aim; hold +/- for precision.\n• Pull power bar down & release to shoot (slide sideways to cancel).\n• Tap spin ball for draw/follow/english.\n• Clear your group (1-7 or 9-15), then pot 8-Ball to win!",
                            "• Nişan için masayı sürükle; hassas ayar için +/- basılı tut.\n• Güç çubuğunu aşağı çekip bırak (iptal için yana kaydır).\n• Falso için sağdaki beyaz topa dokun.\n• Kendi grubunu bitir, ardından 8-Topu sokup kazan!",
                        ),
                        fontFamily = SairaCondensed,
                        fontSize = 12.sp,
                        color = Surge.Text,
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            Button(
                onClick = onResume,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Surge.Emerald),
            ) {
                Text(
                    text = tx("RESUME MATCH", "DEVAM ET"),
                    fontFamily = SairaCondensed,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp,
                    color = Color.White,
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedButton(
                onClick = { showRules = !showRules },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Surge.Cyan),
            ) {
                Text(
                    text = if (showRules) tx("HIDE RULES", "KURALLARI GİZLE") else tx("HOW TO PLAY", "NASIL OYNANIR"),
                    fontFamily = SairaCondensed,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp,
                )
            }

            if (mode == MatchMode.PRACTICE || mode == MatchMode.PASS_AND_PLAY) {
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = onRestart,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Surge.Royal),
                ) {
                    Text(
                        text = "RESTART TABLE",
                        fontFamily = SairaCondensed,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp,
                        color = Color.White,
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedButton(
                onClick = onForfeitAndExit,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Surge.Loss),
            ) {
                Text(
                    text = if (mode == MatchMode.VS_BOT) "FORFEIT & EXIT" else "EXIT TO LOBBY",
                    fontFamily = SairaCondensed,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp,
                )
            }
        }
    }
}

@Composable
private fun MatchResultOverlay(
    ui: MatchUi,
    playerCoins: Long,
    onRematch: () -> Unit,
    onExitToLobby: () -> Unit,
) {
    val won = ui.playerWon == true
    val accent = if (won) Surge.Gold else Surge.Loss
    val canRematch = ui.mode != MatchMode.VS_BOT || playerCoins >= ui.salon.stake
    val title = when {
        ui.mode == MatchMode.PASS_AND_PLAY && won -> "PLAYER 1 WINS!"
        ui.mode == MatchMode.PASS_AND_PLAY && !won -> "PLAYER 2 WINS!"
        won -> "VICTORY!"
        else -> "DEFEAT"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xCC04060D)),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .width(360.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Surge.PanelHi, Surge.NavyDeep),
                    ),
                )
                .border(2.dp, accent.copy(alpha = 0.85f), RoundedCornerShape(24.dp))
                .padding(horizontal = 22.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = title,
                fontFamily = SairaCondensed,
                fontWeight = FontWeight.Black,
                fontSize = 34.sp,
                color = accent,
                letterSpacing = 1.5.sp,
            )

            if (!ui.endReason.isNullOrBlank()) {
                Text(
                    text = ui.endReason,
                    fontFamily = SairaCondensed,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    color = Surge.Text,
                    textAlign = TextAlign.Center,
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.06f))
                    .border(1.dp, Surge.Stroke, RoundedCornerShape(14.dp))
                    .padding(vertical = 10.dp, horizontal = 14.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (ui.mode == MatchMode.PASS_AND_PLAY) {
                    ResultStatColumn(
                        label = "P1 POTTED",
                        value = ui.playerPotted.size.toString(),
                        valueColor = Surge.Cyan,
                    )
                    ResultStatColumn(
                        label = "P2 POTTED",
                        value = ui.opponentPotted.size.toString(),
                        valueColor = Surge.Orange,
                    )
                } else {
                    if (ui.mode == MatchMode.VS_BOT) {
                        val prizeLabel = if (won) {
                            "+${Catalog.formatChips(ui.salon.prize)}"
                        } else {
                            "-${Catalog.formatChips(ui.salon.stake)}"
                        }
                        ResultStatColumn(
                            label = if (won) "PRIZE WON" else "STAKE LOST",
                            value = prizeLabel,
                            valueColor = if (won) Surge.Win else Surge.Loss,
                        )
                    }

                    ResultStatColumn(
                        label = "BALLS POTTED",
                        value = ui.playerPotted.size.toString(),
                        valueColor = Surge.Cyan,
                    )
                }

                ResultStatColumn(
                    label = "SHOTS",
                    value = ui.shotNumber.toString(),
                    valueColor = Surge.Text,
                )
            }

            if (won) {
                val shareCtx = androidx.compose.ui.platform.LocalContext.current
                val curProfile = PlayerRepository.profile.value
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = {
                        SoundManager.play(Sfx.UI)
                        ShareHelper.shareVictoryCard(
                            context = shareCtx,
                            playerName = curProfile.name,
                            salonName = ui.salon.name,
                            prizeCoins = ui.salon.prize,
                            ballsPotted = ui.playerPotted.size,
                            winStreak = curProfile.winStreak,
                            rankLabel = Catalog.rankLabel(curProfile.trophies),
                            referralCode = curProfile.referralCode,
                        )
                        if (PlayerRepository.recordSocialShare()) {
                            SoundManager.play(Sfx.COIN_BURST)
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Surge.Cyan),
                ) {
                    Text(
                        text = tx("SHARE VICTORY CARD (+1.5K)", "ZAFER KARTINI PAYLAŞ (+1.5K)"),
                        fontFamily = SairaCondensed,
                        fontWeight = FontWeight.Black,
                        fontSize = 15.sp,
                        color = Color(0xFF06101C),
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onExitToLobby,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = "LOBBY",
                        fontFamily = SairaCondensed,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp,
                        color = Surge.Text,
                    )
                }

                Button(
                    onClick = onRematch,
                    enabled = canRematch,
                    modifier = Modifier.weight(1.2f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (won) Surge.Orange else Surge.Royal,
                        disabledContainerColor = Color(0xFF2B3247),
                        disabledContentColor = Surge.TextDim,
                    ),
                ) {
                    Text(
                        text = if (canRematch) "REMATCH" else "NEED COINS",
                        fontFamily = SairaCondensed,
                        fontWeight = FontWeight.Black,
                        fontSize = 16.sp,
                        color = if (canRematch) Color.White else Surge.Loss,
                    )
                }
            }
        }
    }
}

@Composable
private fun ResultStatColumn(
    label: String,
    value: String,
    valueColor: Color,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            fontFamily = SairaCondensed,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            color = Surge.TextDim,
        )
        Text(
            text = value,
            fontFamily = SairaCondensed,
            fontWeight = FontWeight.Black,
            fontSize = 20.sp,
            color = valueColor,
        )
    }
}
