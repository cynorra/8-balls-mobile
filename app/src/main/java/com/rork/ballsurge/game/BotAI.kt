package com.rork.ballsurge.game

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.sqrt
import kotlin.random.Random

data class BotShot(
    val angleRad: Float,
    val power: Float,
    val spinX: Float = 0f,
    val spinY: Float = 0f,
    val targetBall: Int = -1,
)

object BotAI {
    private data class Candidate(
        val angle: Float,
        val power: Float,
        val spinX: Float,
        val spinY: Float,
        val geoScore: Float,
        val cutAngle: Float,
        val totalDist: Float,
        val targetBall: Int,
    )

    private data class SimOutcome(
        val legalFirst: Boolean,
        val scratched: Boolean,
        val pottedOwn: Int,
        val pottedOther: Int,
        val pottedEight: Boolean,
        val anyCushion: Boolean,
    )

    fun angleBetween(a: Float, b: Float): Float {
        var diff = a - b
        while (diff > PI) diff -= (2.0 * PI).toFloat()
        while (diff < -PI) diff += (2.0 * PI).toFloat()
        return diff
    }

    private fun gaussian(random: Random): Float {
        val u1 = random.nextFloat().coerceAtLeast(1e-6f)
        val u2 = random.nextFloat()
        return sqrt(-2f * ln(u1)) * cos(u2 * 6.2831855f)
    }

    private fun pathClear(
        balls: List<Ball>,
        x0: Float,
        y0: Float,
        x1: Float,
        y1: Float,
        ignoreA: Int,
        ignoreB: Int,
    ): Boolean {
        val dx = x1 - x0
        val dy = y1 - y0
        val len = hypot(dx, dy)
        if (len < 0.01f) return true
        val ux = dx / len
        val uy = dy / len
        val blockDist = Table.R * 2f

        for (i in balls.indices) {
            val b = balls[i]
            if (b.pocketed || b.number == ignoreA || b.number == ignoreB) continue
            val rx = b.x - x0
            val ry = b.y - y0
            val proj = rx * ux + ry * uy
            if (proj in 0f..len) {
                val perp = abs(rx * uy - ry * ux)
                if (perp < blockDist) return false
            }
        }
        return true
    }

    private fun legalTargets(balls: List<Ball>, botGroup: Group, eightReady: Boolean): List<Ball> {
        return balls.filter { !it.pocketed && PoolPhysics.isLegalTarget(it.number, botGroup, eightReady) }
    }

    private fun simulateShot(
        srcBalls: List<Ball>,
        angle: Float,
        power: Float,
        spinX: Float,
        spinY: Float,
        legalNumbers: Set<Int>,
    ): SimOutcome {
        val simBalls = srcBalls.map { it.cloneState() }
        val cue = simBalls.firstOrNull { it.number == 0 } ?: return SimOutcome(
            legalFirst = false,
            scratched = true,
            pottedOwn = 0,
            pottedOther = 0,
            pottedEight = false,
            anyCushion = false,
        )

        PoolPhysics.strike(cue, angle, power, spinX, spinY)

        val events = ArrayList<PhysicsEvent>(16)
        var firstHit = -1
        var scratched = false
        var pottedOwn = 0
        var pottedOther = 0
        var pottedEight = false
        var anyCushion = false

        var elapsed = 0f
        val dt = 1f / 60f
        while (elapsed < 6.0f) {
            events.clear()
            val moving = PoolPhysics.step(simBalls, dt, events)
            for (i in events.indices) {
                when (val ev = events[i]) {
                    is PhysicsEvent.BallHit -> {
                        if (firstHit < 0 && (ev.a == 0 || ev.b == 0)) {
                            firstHit = if (ev.a == 0) ev.b else ev.a
                        }
                    }
                    is PhysicsEvent.Pocketed -> {
                        when {
                            ev.ball == 0 -> scratched = true
                            ev.ball == 8 -> pottedEight = true
                            ev.ball in legalNumbers -> pottedOwn++
                            else -> pottedOther++
                        }
                    }
                    is PhysicsEvent.CushionHit -> {
                        anyCushion = true
                    }
                }
            }
            elapsed += dt
            if (!moving) break
        }

        return SimOutcome(
            legalFirst = firstHit in legalNumbers,
            scratched = scratched,
            pottedOwn = pottedOwn,
            pottedOther = pottedOther,
            pottedEight = pottedEight,
            anyCushion = anyCushion,
        )
    }

    private fun scoreOutcome(outcome: SimOutcome, eightReady: Boolean): Float {
        if (!outcome.legalFirst) {
            return (if (outcome.scratched) -40f else 0f) - 60f
        }
        if (outcome.scratched) return -80f
        if (outcome.pottedEight) {
            return if (eightReady) 400f else -800f
        }
        var score = outcome.pottedOwn * 45f - outcome.pottedOther * 8f
        if (outcome.pottedOwn == 0 && !outcome.anyCushion) {
            score -= 10f
        }
        return score
    }

    fun chooseShot(
        balls: List<Ball>,
        botGroup: Group,
        eightReady: Boolean,
        isBreak: Boolean,
        difficulty: Float,
        random: Random = Random.Default,
    ): BotShot {
        val skill = difficulty.coerceIn(0.15f, 0.98f)
        val inv = 1f - skill
        val aimSd = (0.03f * inv * inv * 2.4f) + 0.0012f
        val powerSd = (0.16f * inv) + 0.02f
        val maxCandidates = (6 + (12 * skill).toInt()).coerceIn(6, 18)
        val temperature = (1.4f * inv * inv) + 0.02f
        val useSpin = skill > 0.6f

        val cue = balls.firstOrNull { it.number == 0 }
            ?: return BotShot(0f, 0.8f)

        if (isBreak) {
            val headBall = balls
                .filter { !it.pocketed && it.number != 0 }
                .minByOrNull { it.x }
            val baseAngle = if (headBall != null) {
                atan2((headBall.y - cue.y).toDouble(), (headBall.x - cue.x).toDouble()).toFloat()
            } else {
                0f
            }
            val jitter = gaussian(random) * aimSd * 2.0f
            val power = (0.90f + random.nextFloat() * 0.10f).coerceAtMost(1.0f)
            return BotShot(
                angleRad = baseAngle + jitter,
                power = power,
                spinX = 0f,
                spinY = 0f,
                targetBall = headBall?.number ?: -1,
            )
        }

        val targets = legalTargets(balls, botGroup, eightReady)
        if (targets.isEmpty()) {
            return BotShot(0f, 0.5f)
        }
        val targetSet = targets.map { it.number }.toSet()

        // Step 1: Geometric candidate generation across legal targets x 6 pockets
        val geoCandidates = ArrayList<Candidate>(32)
        for (target in targets) {
            for (pocket in Table.pockets) {
                val px = pocket.x.coerceIn(0.8f, Table.LENGTH - 0.8f)
                val py = pocket.y.coerceIn(0.8f, Table.WIDTH - 0.8f)
                val toPocketX = px - target.x
                val toPocketY = py - target.y
                val objDist = hypot(toPocketX, toPocketY)
                if (objDist < 0.1f) continue

                val ghostX = target.x - (toPocketX / objDist) * (Table.R * 2f)
                val ghostY = target.y - (toPocketY / objDist) * (Table.R * 2f)
                val toGhostX = ghostX - cue.x
                val toGhostY = ghostY - cue.y
                val cueDist = hypot(toGhostX, toGhostY)

                val shotAngle = atan2(toGhostY.toDouble(), toGhostX.toDouble()).toFloat()
                val pocketAngle = atan2(toPocketY.toDouble(), toPocketX.toDouble()).toFloat()
                val cut = abs(angleBetween(shotAngle, pocketAngle))
                if (cut > 1.3f) continue

                if (!pathClear(balls, cue.x, cue.y, ghostX, ghostY, 0, target.number)) continue
                if (!pathClear(balls, target.x, target.y, px, py, 0, target.number)) continue

                val totalDist = cueDist + objDist
                val geoScore = (1.6f - cut) * 2.0f - totalDist / 60f
                val recPower = (((cueDist + 1.4f * objDist) / 140f) + 0.28f + 0.12f * cut)
                    .coerceIn(0.22f, 0.88f)

                geoCandidates.add(
                    Candidate(shotAngle, recPower, 0f, 0f, geoScore, cut, totalDist, target.number),
                )
                if (useSpin) {
                    geoCandidates.add(
                        Candidate(shotAngle, recPower, 0f, -0.35f, geoScore - 0.1f, cut, totalDist, target.number),
                    )
                    geoCandidates.add(
                        Candidate(shotAngle, (recPower * 0.9f).coerceAtLeast(0.22f), 0f, 0.30f, geoScore - 0.1f, cut, totalDist, target.number),
                    )
                }
            }
        }

        val topGeo = geoCandidates
            .sortedByDescending { it.geoScore }
            .take(maxCandidates)

        val scored = ArrayList<Pair<Candidate, Float>>(topGeo.size + 4)
        for (c in topGeo) {
            val outcome = simulateShot(balls, c.angle, c.power, c.spinX, c.spinY, targetSet)
            val s = scoreOutcome(outcome, eightReady) + c.geoScore * 2f
            scored.add(c to s)
        }

        // Step 2: Safety / direct hit fallback if no positive pottable shot exists
        if (scored.none { it.second > 0f }) {
            for (target in targets) {
                if (pathClear(balls, cue.x, cue.y, target.x, target.y, 0, target.number)) {
                    val directAngle = atan2((target.y - cue.y).toDouble(), (target.x - cue.x).toDouble()).toFloat()
                    val dist = hypot(target.x - cue.x, target.y - cue.y)
                    val safetyAngle = directAngle + 0.02f
                    val safetyPower = 0.42f
                    val outcome = simulateShot(balls, safetyAngle, safetyPower, 0f, -0.15f, targetSet)
                    val c = Candidate(safetyAngle, safetyPower, 0f, -0.15f, 0f, 0.3f, dist, target.number)
                    scored.add(c to scoreOutcome(outcome, eightReady))
                }
            }
        }

        val chosen: Candidate = if (scored.isEmpty()) {
            // Completely snookered: aim at nearest legal target ball
            val nearest = targets.minByOrNull { hypot(it.x - cue.x, it.y - cue.y) } ?: targets.first()
            val angle = atan2((nearest.y - cue.y).toDouble(), (nearest.x - cue.x).toDouble()).toFloat()
            val dist = hypot(nearest.x - cue.x, nearest.y - cue.y)
            Candidate(angle, 0.55f, 0f, 0f, 0f, 0.5f, dist, nearest.number)
        } else {
            val maxScore = scored.maxOf { it.second }
            val tempScaled = temperature * 40f
            if (tempScaled >= 1.0f) {
                val weights = scored.map { exp(((it.second - maxScore) / tempScaled).toDouble()).toFloat() }
                var pick = random.nextFloat() * weights.sum()
                var picked = scored.last().first
                for (i in scored.indices) {
                    pick -= weights[i]
                    if (pick <= 0f) {
                        picked = scored[i].first
                        break
                    }
                }
                picked
            } else {
                scored.maxByOrNull { it.second }!!.first
            }
        }

        val angleJitter = gaussian(random) * aimSd * (1f + chosen.cutAngle * 1.3f + chosen.totalDist / 90f)
        val finalPower = (chosen.power * (1f + gaussian(random) * powerSd)).coerceIn(0.15f, 1.0f)

        return BotShot(
            angleRad = chosen.angle + angleJitter,
            power = finalPower,
            spinX = if (useSpin) chosen.spinX else 0f,
            spinY = if (useSpin) chosen.spinY else 0f,
            targetBall = chosen.targetBall,
        )
    }

    fun chooseCuePlacement(
        balls: List<Ball>,
        botGroup: Group,
        eightReady: Boolean,
        breakOnly: Boolean,
    ): Pair<Float, Float> {
        if (breakOnly) {
            return PoolPhysics.findSafeCueSpot(balls, breakOnly = true)
        }
        val targets = legalTargets(balls, botGroup, eightReady)
        var bestSpot: Pair<Float, Float>? = null
        var bestScore = Float.NEGATIVE_INFINITY

        for (target in targets) {
            for (pocket in Table.pockets) {
                val px = pocket.x.coerceIn(0.8f, Table.LENGTH - 0.8f)
                val py = pocket.y.coerceIn(0.8f, Table.WIDTH - 0.8f)
                val dx = px - target.x
                val dy = py - target.y
                val dist = hypot(dx, dy)
                if (dist < 1f) continue
                val ux = dx / dist
                val uy = dy / dist
                val cx = target.x - ux * 16f
                val cy = target.y - uy * 16f
                if (PoolPhysics.isValidCuePlacement(balls, cx, cy, breakOnly = false) &&
                    pathClear(balls, target.x, target.y, px, py, 0, target.number) &&
                    pathClear(balls, cx, cy, target.x, target.y, 0, target.number)
                ) {
                    val score = 100f - dist
                    if (score > bestScore) {
                        bestScore = score
                        bestSpot = cx to cy
                    }
                }
            }
        }

        return bestSpot ?: PoolPhysics.findSafeCueSpot(balls, breakOnly = false)
    }
}
