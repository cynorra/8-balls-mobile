package com.rork.ballsurge.game

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

data class Pocket(
    val x: Float,
    val y: Float,
    val r: Float,
) {
    val radius: Float get() = r
}

enum class BallKind {
    CUE,
    SOLID,
    EIGHT,
    STRIPE,
}

enum class Group {
    OPEN,
    SOLIDS,
    STRIPES,
}

object Table {
    const val LENGTH = 100f
    const val WIDTH = 50f
    const val R = 1.365f
    const val PHYSICS_REV = 2
    const val RAIL = 4.2f
    const val CUSHION = 1.7f
    const val CORNER_MOUTH = 3.78f
    const val SIDE_MOUTH = 2.8f
    const val HEAD_X = 25f
    const val FOOT_X = 72f

    val pockets: List<Pocket> = listOf(
        Pocket(-0.55f, -0.55f, 3.0f),
        Pocket(50.0f, -1.35f, 2.58f),
        Pocket(100.55f, -0.55f, 3.0f),
        Pocket(-0.55f, 50.55f, 3.0f),
        Pocket(50.0f, 51.35f, 2.58f),
        Pocket(100.55f, 50.55f, 3.0f),
    )

    val jaws: List<Pair<Float, Float>> = listOf(
        3.78f to 0f,
        47.2f to 0f,
        52.8f to 0f,
        96.22f to 0f,
        3.78f to 50f,
        47.2f to 50f,
        52.8f to 50f,
        96.22f to 50f,
        0f to 3.78f,
        0f to 46.22f,
        100f to 3.78f,
        100f to 46.22f,
    )

    fun inCornerMouthX(x: Float): Boolean = x < CORNER_MOUTH || x > LENGTH - CORNER_MOUTH

    fun inCornerMouthY(y: Float): Boolean = y < CORNER_MOUTH || y > WIDTH - CORNER_MOUTH

    fun inSideMouth(x: Float): Boolean = abs(x - LENGTH / 2f) < SIDE_MOUTH
}

class Ball(val number: Int) {
    var x: Float = 0f
    var y: Float = 0f
    var vx: Float = 0f
    var vy: Float = 0f
    var wx: Float = 0f
    var wy: Float = 0f
    var sz: Float = 0f
    var pocketed: Boolean = false
    var pocketAnim: Float = 0f
    var pocketIndex: Int = -1
    val rot: FloatArray = floatArrayOf(
        1f, 0f, 0f,
        0f, 1f, 0f,
        0f, 0f, 1f,
    )
    var rotDirty: Boolean = true

    val kind: BallKind
        get() = when {
            number == 0 -> BallKind.CUE
            number == 8 -> BallKind.EIGHT
            number in 1..7 -> BallKind.SOLID
            else -> BallKind.STRIPE
        }

    val speed: Float
        get() = hypot(vx, vy)

    val slipping: Boolean
        get() = abs(vx - wx) > SLIP_EPS || abs(vy - wy) > SLIP_EPS

    val moving: Boolean
        get() = !pocketed && (abs(vx) > 0.001f || abs(vy) > 0.001f || slipping)

    fun stop() {
        vx = 0f
        vy = 0f
        wx = 0f
        wy = 0f
        sz = 0f
    }

    fun resetOrientation(twist: Float = 0f, tilt: Float = 0f) {
        val c = cos(twist.toDouble()).toFloat()
        val s = sin(twist.toDouble()).toFloat()
        rot[0] = 0f
        rot[1] = c
        rot[2] = s
        rot[3] = 0f
        rot[4] = s
        rot[5] = -c
        rot[6] = -1f
        rot[7] = 0f
        rot[8] = 0f
        if (tilt != 0f) {
            rotate(1f, 0f, 0f, tilt)
        }
        rotDirty = true
    }

    fun rotate(ax: Float, ay: Float, az: Float, angle: Float) {
        val c = cos(angle.toDouble()).toFloat()
        val s = sin(angle.toDouble()).toFloat()
        val omc = 1f - c

        val r00 = omc * ax * ax + c
        val r01 = omc * ax * ay - s * az
        val r02 = omc * ax * az + s * ay
        val r10 = omc * ax * ay + s * az
        val r11 = omc * ay * ay + c
        val r12 = omc * ay * az - s * ax
        val r20 = omc * ax * az - s * ay
        val r21 = omc * ay * az + s * ax
        val r22 = omc * az * az + c

        for (col in 0 until 3) {
            val v0 = rot[col]
            val v1 = rot[col + 3]
            val v2 = rot[col + 6]
            rot[col] = r00 * v0 + r01 * v1 + r02 * v2
            rot[col + 3] = r10 * v0 + r11 * v1 + r12 * v2
            rot[col + 6] = r20 * v0 + r21 * v1 + r22 * v2
        }
        rotDirty = true
    }

    fun cloneState(): Ball = Ball(number).also { b ->
        b.x = x
        b.y = y
        b.vx = vx
        b.vy = vy
        b.wx = wx
        b.wy = wy
        b.sz = sz
        b.pocketed = pocketed
        b.pocketAnim = pocketAnim
        b.pocketIndex = pocketIndex
        rot.copyInto(b.rot)
        b.rotDirty = rotDirty
    }

    companion object {
        const val SLIP_EPS = 0.4f
    }
}

sealed class PhysicsEvent {
    data class BallHit(
        val a: Int,
        val b: Int,
        val speed: Float,
        val x: Float,
        val y: Float,
    ) : PhysicsEvent()

    data class CushionHit(
        val ball: Int,
        val speed: Float,
        val x: Float,
        val y: Float,
    ) : PhysicsEvent()

    data class Pocketed(
        val ball: Int,
        val pocketIndex: Int,
        val x: Float,
        val y: Float,
    ) : PhysicsEvent()
}

data class AimPreview(
    val hitX: Float,
    val hitY: Float,
    val hitBallNumber: Int?,
    val objDirX: Float,
    val objDirY: Float,
    val cueDeflectX: Float,
    val cueDeflectY: Float,
    val legalTarget: Boolean,
)

object PoolPhysics {
    private const val STEP = 1f / 720f
    private const val G = 386.0f
    private const val MU_SLIDE = 0.2f
    private const val SLIDE_DECEL = G * MU_SLIDE // 77.2f
    private const val BALL_E = 0.95f
    private const val DIAMETER = Table.R * 2f // 2.73f
    private const val DIAMETER_SQ = DIAMETER * DIAMETER // 7.4529f
    private const val RACK_SPACING = 2.75f
    private const val SQRT3_HALF = 0.8660254f

    // (coord, normalSign) for pocket mouth facings along top/bottom and left/right rails
    private val longWalls = floatArrayOf(
        3.78f, 1f,
        47.2f, -1f,
        52.8f, 1f,
        96.22f, -1f,
    )
    private val shortWalls = floatArrayOf(
        3.78f, 1f,
        46.22f, -1f,
    )

    fun launchSpeed(power: Float, cuePowerStat: Int = 5): Float {
        val base = power.coerceIn(0f, 1f).toDouble().pow(1.6).toFloat() * 230f + 12f
        val statScale = 0.85f + cuePowerStat.coerceIn(1, 10) * 0.03f
        return base * statScale
    }

    fun createRack(random: Random = Random.Default): List<Ball> {
        val balls = List(16) { Ball(it) }

        val nonEight = (1..15).filter { it != 8 }.shuffled(random).toMutableList()
        val slots = IntArray(15)
        slots[0] = nonEight.removeAt(0)
        slots[4] = 8
        var idx = 0
        for (s in 1 until 15) {
            if (s != 4) {
                slots[s] = nonEight[idx++]
            }
        }

        // Ensure one solid and one stripe in the two back corners (indices 10 and 14)
        val corner1Solid = slots[10] < 8
        val corner2Solid = slots[14] < 8
        if (corner1Solid == corner2Solid) {
            val swapIdx = (1 until 15).firstOrNull { s ->
                s != 4 && s != 10 && s != 14 && (slots[s] < 8) != corner1Solid
            }
            if (swapIdx != null) {
                val tmp = slots[14]
                slots[14] = slots[swapIdx]
                slots[swapIdx] = tmp
            }
        }

        var slotPtr = 0
        for (row in 0 until 5) {
            for (col in 0..row) {
                val ball = balls[slots[slotPtr++]]
                ball.x = Table.FOOT_X + row * RACK_SPACING * SQRT3_HALF
                ball.y = (col - row / 2f) * RACK_SPACING + Table.WIDTH / 2f
                ball.stop()
                ball.pocketed = false
                ball.pocketAnim = 0f
                ball.pocketIndex = -1
                ball.resetOrientation(
                    twist = random.nextFloat() * 6.2831855f,
                    tilt = (random.nextFloat() - 0.5f) * 0.9f,
                )
            }
        }

        val cue = balls[0]
        cue.x = Table.HEAD_X
        cue.y = Table.WIDTH / 2f
        cue.stop()
        cue.pocketed = false
        cue.pocketAnim = 0f
        cue.pocketIndex = -1
        cue.resetOrientation(0f, 0f)

        return balls
    }

    fun strike(
        cueBall: Ball,
        angleRad: Float,
        power: Float,
        spinX: Float,
        spinY: Float,
        cuePowerStat: Int = 5,
    ) {
        val speed = launchSpeed(power, cuePowerStat)
        val clampedSpinX = spinX.coerceIn(-1f, 1f)
        val clampedSpinY = spinY.coerceIn(-1f, 1f)
        val squirtAngle = angleRad - 0.022f * clampedSpinX
        val vx = cos(squirtAngle.toDouble()).toFloat() * speed
        val vy = sin(squirtAngle.toDouble()).toFloat() * speed

        cueBall.vx = vx
        cueBall.vy = vy
        val spinFactor = clampedSpinY * 1.25f
        cueBall.wx = vx * spinFactor
        cueBall.wy = vy * spinFactor
        cueBall.sz = clampedSpinX * speed * 0.9f
    }

    /**
     * Advances the physics simulation by [dt] seconds using fixed sub-steps.
     * Returns `true` if any ball is still moving or animating into a pocket.
     */
    fun step(balls: List<Ball>, dt: Float, events: MutableList<PhysicsEvent>): Boolean {
        val clampedDt = dt.coerceIn(0f, 0.05f)
        val steps = max(6, (clampedDt / STEP).toInt().coerceAtMost(36))
        val h = clampedDt / steps

        repeat(steps) {
            subStep(balls, h, events)
        }

        return balls.any { it.moving || (it.pocketed && it.pocketAnim < 1f) }
    }

    private fun subStep(balls: List<Ball>, h: Float, out: MutableList<PhysicsEvent>) {
        for (i in balls.indices) {
            val ball = balls[i]
            if (ball.pocketed) {
                dropStep(ball, h)
            } else if (ball.moving) {
                friction(ball, h)
                if (ball.moving) {
                    ball.x += ball.vx * h
                    ball.y += ball.vy * h
                    val wMag = hypot(ball.wx, ball.wy)
                    if (wMag > 0.01f) {
                        ball.rotate(ball.wy / wMag, -ball.wx / wMag, 0f, (wMag * h) / Table.R)
                    }
                    if (abs(ball.sz) > 0.05f) {
                        ball.rotate(0f, 0f, 1f, (ball.sz * h) / Table.R)
                    }
                }
            }
        }

        collideBalls(balls, out)

        for (i in balls.indices) {
            val ball = balls[i]
            if (!ball.pocketed) {
                cushions(ball, out)
                jaws(ball, out)
                pockets(ball, out)
            }
        }
    }

    private fun friction(b: Ball, h: Float) {
        val slipX = b.vx - b.wx
        val slipY = b.vy - b.wy
        val slipMag = hypot(slipX, slipY)
        if (slipMag > Ball.SLIP_EPS) {
            val dv = SLIDE_DECEL * h
            if (dv * 3.5f >= slipMag) {
                b.vx -= slipX / 3.5f
                b.vy -= slipY / 3.5f
                b.wx = b.vx
                b.wy = b.vy
            } else {
                val ux = slipX / slipMag
                val uy = slipY / slipMag
                b.vx -= dv * ux
                b.vy -= dv * uy
                val dw = dv * 2.5f
                b.wx += ux * dw
                b.wy += uy * dw
            }
        } else {
            val vMag = hypot(b.vx, b.vy)
            val newSpeed = vMag - ((0.1f * vMag + 7.5f) * h)
            if (newSpeed < 0.3f) {
                b.vx = 0f
                b.vy = 0f
                b.wx = 0f
                b.wy = 0f
            } else {
                val scale = newSpeed / vMag
                b.vx *= scale
                b.vy *= scale
                b.wx = b.vx
                b.wy = b.vy
            }
        }

        if (b.sz != 0f) {
            val decelSz = (abs(b.sz) * 0.6f + 4.0f) * h
            b.sz = if (abs(b.sz) > decelSz) {
                b.sz - decelSz * (if (b.sz > 0f) 1f else -1f)
            } else {
                0f
            }
        }
    }

    private fun dropStep(b: Ball, h: Float) {
        if (b.pocketAnim >= 1f) return
        val idx = b.pocketIndex
        if (idx !in Table.pockets.indices) {
            b.pocketAnim = 1f
            return
        }
        val pocket = Table.pockets[idx]
        b.vx += (pocket.x - b.x) * 60f * h
        b.vy += (pocket.y - b.y) * 60f * h
        val damp = 1f - min(1f, 7f * h)
        b.vx *= damp
        b.vy *= damp
        b.x += b.vx * h
        b.y += b.vy * h

        val dx = b.x - pocket.x
        val dy = b.y - pocket.y
        val dist = hypot(dx, dy)
        val innerR = pocket.r - 0.75075f
        if (dist > innerR && dist > 0f) {
            b.x = pocket.x + (dx / dist) * innerR
            b.y = pocket.y + (dy / dist) * innerR
        }

        val speed = hypot(b.vx, b.vy)
        if (speed > 0.01f) {
            b.rotate(b.vy / speed, -b.vx / speed, 0f, (speed * h) / Table.R)
        }
        b.pocketAnim = min(1f, b.pocketAnim + h * 2.6f)
    }

    private fun collideBalls(balls: List<Ball>, out: MutableList<PhysicsEvent>) {
        val n = balls.size
        for (i in 0 until n) {
            val a = balls[i]
            if (a.pocketed) continue
            for (j in i + 1 until n) {
                val b = balls[j]
                if (b.pocketed) continue
                val dx = b.x - a.x
                val dy = b.y - a.y
                val distSq = dx * dx + dy * dy
                if (distSq < DIAMETER_SQ && distSq > 1e-8f) {
                    val dist = sqrt(distSq)
                    val nx = dx / dist
                    val ny = dy / dist
                    val overlap = DIAMETER - dist
                    val halfSepX = nx * overlap * 0.5f
                    val halfSepY = ny * overlap * 0.5f
                    a.x -= halfSepX
                    a.y -= halfSepY
                    b.x += halfSepX
                    b.y += halfSepY

                    val rvx = a.vx - b.vx
                    val rvy = a.vy - b.vy
                    val vn = rvx * nx + rvy * ny
                    if (vn > 0f) {
                        val impulse = (1f + BALL_E) * vn * 0.5f
                        val ix = impulse * nx
                        val iy = impulse * ny
                        a.vx -= ix
                        a.vy -= iy
                        b.vx += ix
                        b.vy += iy

                        // Tangential throw / spin transfer
                        val tx = -ny
                        val ty = nx
                        val vt = rvx * tx + rvy * ty + (a.sz + b.sz) * 0.5f
                        val muThrow = (0.045f - 1.2e-4f * vn).coerceIn(0.012f, 0.045f)
                        val jThrow = (vt * muThrow).coerceIn(-0.06f * vn, 0.06f * vn)
                        val jtx = tx * jThrow
                        val jty = ty * jThrow
                        a.vx -= jtx
                        a.vy -= jty
                        b.vx += jtx
                        b.vy += jty

                        val hitX = (a.x + b.x) * 0.5f
                        val hitY = (a.y + b.y) * 0.5f
                        out.add(PhysicsEvent.BallHit(a.number, b.number, vn, hitX, hitY))
                    }
                }
            }
        }
    }

    private fun railBounce(b: Ball, nx: Float, ny: Float, tx: Float, ty: Float): Float {
        val vn = b.vx * nx + b.vy * ny
        if (vn >= 0f) return 0f
        val impact = -vn
        val restitution = (0.88f - 0.0011f * impact).coerceIn(0.6f, 0.88f)
        val vt = b.vx * tx + b.vy * ty
        val outVn = restitution * impact
        var outVt = 0.96f * vt + b.sz * 0.35f
        b.sz *= 0.5f
        if (abs(outVt) > abs(vt) + 40f) {
            outVt = vt + (if (outVt > vt) 40f else -40f)
        }
        b.vx = nx * outVn + tx * outVt
        b.vy = ny * outVn + ty * outVt

        val wn = b.wx * nx + b.wy * ny
        val wt = b.wx * tx + b.wy * ty
        val outWn = if (wn < 0f) outVn * 0.35f else wn * 0.5f
        b.wx = nx * outWn + tx * wt
        b.wy = ny * outWn + ty * wt
        return impact
    }

    private fun facings(b: Ball): Float {
        var maxImpact = 0f
        if (b.y < 0f || b.y > Table.WIDTH) {
            var i = 0
            while (i < longWalls.size) {
                val wallX = longWalls[i]
                val dir = longWalls[i + 1]
                if (dir > 0f) {
                    val limit = wallX - Table.R
                    if (b.x > limit && b.x < wallX + 1.5f) {
                        b.x = limit
                        maxImpact = max(maxImpact, railBounce(b, -1f, 0f, 0f, -1f))
                    }
                } else {
                    val limit = wallX + Table.R
                    if (b.x < limit && b.x > wallX - 1.5f) {
                        b.x = limit
                        maxImpact = max(maxImpact, railBounce(b, 1f, 0f, 0f, 1f))
                    }
                }
                i += 2
            }
        }
        if (b.x < 0f || b.x > Table.LENGTH) {
            var i = 0
            while (i < shortWalls.size) {
                val wallY = shortWalls[i]
                val dir = shortWalls[i + 1]
                if (dir > 0f) {
                    val limit = wallY - Table.R
                    if (b.y > limit && b.y < wallY + 1.5f) {
                        b.y = limit
                        maxImpact = max(maxImpact, railBounce(b, 0f, -1f, 1f, 0f))
                    }
                } else {
                    val limit = wallY + Table.R
                    if (b.y < limit && b.y > wallY - 1.5f) {
                        b.y = limit
                        maxImpact = max(maxImpact, railBounce(b, 0f, 1f, -1f, 0f))
                    }
                }
                i += 2
            }
        }
        return maxImpact
    }

    private fun cushions(b: Ball, out: MutableList<PhysicsEvent>) {
        var maxImpact = facings(b)

        if (b.x < Table.R && !Table.inCornerMouthY(b.y)) {
            b.x = Table.R
            maxImpact = max(maxImpact, railBounce(b, 1f, 0f, 0f, 1f))
        } else if (b.x > Table.LENGTH - Table.R && !Table.inCornerMouthY(b.y)) {
            b.x = Table.LENGTH - Table.R
            maxImpact = max(maxImpact, railBounce(b, -1f, 0f, 0f, -1f))
        }

        if (b.y < Table.R && !Table.inCornerMouthX(b.x) && !Table.inSideMouth(b.x)) {
            b.y = Table.R
            maxImpact = max(maxImpact, railBounce(b, 0f, 1f, -1f, 0f))
        } else if (b.y > Table.WIDTH - Table.R && !Table.inCornerMouthX(b.x) && !Table.inSideMouth(b.x)) {
            b.y = Table.WIDTH - Table.R
            maxImpact = max(maxImpact, railBounce(b, 0f, -1f, 1f, 0f))
        }

        // Outer pocket backstop bounds
        val outerMargin = 3.276f
        if (b.x < -outerMargin) {
            b.x = -outerMargin
            maxImpact = max(maxImpact, railBounce(b, 1f, 0f, 0f, 1f))
        }
        if (b.x > Table.LENGTH + outerMargin) {
            b.x = Table.LENGTH + outerMargin
            maxImpact = max(maxImpact, railBounce(b, -1f, 0f, 0f, -1f))
        }
        if (b.y < -outerMargin) {
            b.y = -outerMargin
            maxImpact = max(maxImpact, railBounce(b, 0f, 1f, -1f, 0f))
        }
        if (b.y > Table.WIDTH + outerMargin) {
            b.y = Table.WIDTH + outerMargin
            maxImpact = max(maxImpact, railBounce(b, 0f, -1f, 1f, 0f))
        }

        if (Table.inSideMouth(b.x)) {
            val topSide = Table.pockets[1]
            if (b.y < -1.29675f && hypot(b.x - topSide.x, b.y - topSide.y) > topSide.r) {
                maxImpact = max(maxImpact, railBounce(b, 0f, 1f, -1f, 0f))
            }
            val botSide = Table.pockets[4]
            if (b.y > 51.29675f && hypot(b.x - botSide.x, b.y - botSide.y) > botSide.r) {
                maxImpact = max(maxImpact, railBounce(b, 0f, -1f, 1f, 0f))
            }
        }

        if (maxImpact > 0f) {
            out.add(PhysicsEvent.CushionHit(b.number, maxImpact, b.x, b.y))
        }
    }

    private fun jaws(b: Ball, out: MutableList<PhysicsEvent>) {
        for (i in Table.jaws.indices) {
            val (jx, jy) = Table.jaws[i]
            val dx = b.x - jx
            val dy = b.y - jy
            val dist = hypot(dx, dy)
            if (dist < Table.R && dist > 1e-5f) {
                val nx = dx / dist
                val ny = dy / dist
                b.x = jx + nx * Table.R
                b.y = jy + ny * Table.R
                val impact = railBounce(b, nx, ny, -ny, nx)
                if (impact > 0f) {
                    out.add(PhysicsEvent.CushionHit(b.number, impact, jx, jy))
                }
            }
        }
    }

    private fun pockets(b: Ball, out: MutableList<PhysicsEvent>) {
        for (idx in Table.pockets.indices) {
            val pocket = Table.pockets[idx]
            val dist = hypot(b.x - pocket.x, b.y - pocket.y)
            if (dist < pocket.r) {
                b.pocketed = true
                b.pocketIndex = idx
                b.pocketAnim = 0f
                b.wx = 0f
                b.wy = 0f
                b.sz = 0f
                out.add(PhysicsEvent.Pocketed(b.number, idx, b.x, b.y))
                return
            }
        }
    }

    fun isLegalTarget(ballNumber: Int, targetGroup: Group, eightReady: Boolean): Boolean {
        if (ballNumber == 0) return false
        if (eightReady) return ballNumber == 8
        return when (targetGroup) {
            Group.OPEN -> ballNumber in 1..15 && ballNumber != 8
            Group.SOLIDS -> ballNumber in 1..7
            Group.STRIPES -> ballNumber in 9..15
        }
    }

    fun computeAim(
        balls: List<Ball>,
        angleRad: Float,
        targetGroup: Group,
        eightReady: Boolean,
    ): AimPreview {
        val cue = balls.firstOrNull { it.number == 0 }
            ?: return AimPreview(Table.HEAD_X, Table.WIDTH / 2f, null, 0f, 0f, 0f, 0f, false)

        val dx = cos(angleRad.toDouble()).toFloat()
        val dy = sin(angleRad.toDouble()).toFloat()

        // Ray-box intersection with cushion bounds [R, LENGTH - R] x [R, WIDTH - R]
        var tWall = Float.MAX_VALUE
        var wallNormalX = 0f
        var wallNormalY = 0f

        if (dx > 1e-6f) {
            val t = (Table.LENGTH - Table.R - cue.x) / dx
            if (t >= 0f && t < tWall) {
                tWall = t
                wallNormalX = -1f
                wallNormalY = 0f
            }
        } else if (dx < -1e-6f) {
            val t = (Table.R - cue.x) / dx
            if (t >= 0f && t < tWall) {
                tWall = t
                wallNormalX = 1f
                wallNormalY = 0f
            }
        }

        if (dy > 1e-6f) {
            val t = (Table.WIDTH - Table.R - cue.y) / dy
            if (t >= 0f && t < tWall) {
                tWall = t
                wallNormalX = 0f
                wallNormalY = -1f
            }
        } else if (dy < -1e-6f) {
            val t = (Table.R - cue.y) / dy
            if (t >= 0f && t < tWall) {
                tWall = t
                wallNormalX = 0f
                wallNormalY = 1f
            }
        }
        if (tWall == Float.MAX_VALUE) tWall = 0f

        // Ray-circle sweep against all non-pocketed object balls
        var bestT = tWall
        var hitBall: Ball? = null

        for (i in balls.indices) {
            val b = balls[i]
            if (b.number == 0 || b.pocketed) continue
            val rx = b.x - cue.x
            val ry = b.y - cue.y
            val proj = rx * dx + ry * dy
            if (proj <= 0f) continue
            val perpSq = rx * rx + ry * ry - proj * proj
            if (perpSq >= DIAMETER_SQ) continue
            val t = proj - sqrt(DIAMETER_SQ - perpSq)
            if (t >= 0f && t < bestT) {
                bestT = t
                hitBall = b
            }
        }

        val hitX = cue.x + dx * bestT
        val hitY = cue.y + dy * bestT

        if (hitBall != null) {
            val ox = hitBall.x - hitX
            val oy = hitBall.y - hitY
            val oLen = hypot(ox, oy).coerceAtLeast(1e-5f)
            val nx = ox / oLen
            val ny = oy / oLen

            // Cue ball tangent deflection perpendicular to line of centers
            val dot = dx * nx + dy * ny
            val tx = dx - dot * nx
            val ty = dy - dot * ny
            val tLen = hypot(tx, ty)
            val defX = if (tLen > 1e-4f) tx / tLen else 0f
            val defY = if (tLen > 1e-4f) ty / tLen else 0f

            return AimPreview(
                hitX = hitX,
                hitY = hitY,
                hitBallNumber = hitBall.number,
                objDirX = nx,
                objDirY = ny,
                cueDeflectX = defX,
                cueDeflectY = defY,
                legalTarget = isLegalTarget(hitBall.number, targetGroup, eightReady),
            )
        }

        // Cushion reflection preview
        val dotW = dx * wallNormalX + dy * wallNormalY
        val refX = dx - 2f * dotW * wallNormalX
        val refY = dy - 2f * dotW * wallNormalY
        val refLen = hypot(refX, refY).coerceAtLeast(1e-5f)

        return AimPreview(
            hitX = hitX,
            hitY = hitY,
            hitBallNumber = null,
            objDirX = 0f,
            objDirY = 0f,
            cueDeflectX = refX / refLen,
            cueDeflectY = refY / refLen,
            legalTarget = false,
        )
    }

    fun isValidCuePlacement(
        balls: List<Ball>,
        x: Float,
        y: Float,
        breakOnly: Boolean,
    ): Boolean {
        val maxX = if (breakOnly) Table.HEAD_X else Table.LENGTH - Table.R
        if (x < Table.R || x > maxX || y < Table.R || y > Table.WIDTH - Table.R) {
            return false
        }
        val minClearance = DIAMETER * 1.025f // 2.79825f
        for (i in balls.indices) {
            val b = balls[i]
            if (b.number != 0 && !b.pocketed && hypot(b.x - x, b.y - y) < minClearance) {
                return false
            }
        }
        return true
    }

    fun findSafeCueSpot(balls: List<Ball>, breakOnly: Boolean): Pair<Float, Float> {
        val startX = Table.HEAD_X
        val startY = Table.WIDTH / 2f
        if (isValidCuePlacement(balls, startX, startY, breakOnly)) {
            return startX to startY
        }

        // Spiral search around head spot
        var radius = 2.0f
        while (radius <= 45f) {
            var deg = 0
            while (deg < 360) {
                val rad = Math.toRadians(deg.toDouble())
                val cx = startX + (cos(rad) * radius).toFloat()
                val cy = startY + (sin(rad) * radius).toFloat()
                if (isValidCuePlacement(balls, cx, cy, breakOnly)) {
                    return cx to cy
                }
                deg += 20
            }
            radius += 2.0f
        }

        // Grid fallback
        val maxX = if (breakOnly) Table.HEAD_X else Table.LENGTH - Table.R - 1f
        var gx = Table.R + 1f
        while (gx <= maxX) {
            var gy = Table.R + 1f
            while (gy <= Table.WIDTH - Table.R - 1f) {
                if (isValidCuePlacement(balls, gx, gy, breakOnly)) {
                    return gx to gy
                }
                gy += 2.5f
            }
            gx += 2.5f
        }

        return Table.HEAD_X to Table.WIDTH / 2f
    }

    fun respotBall(balls: List<Ball>, ballNumber: Int) {
        val ball = balls.firstOrNull { it.number == ballNumber } ?: return
        var x = Table.FOOT_X
        val y = Table.WIDTH / 2f
        val minClearance = DIAMETER * 1.025f
        while (x < Table.LENGTH - Table.R) {
            val blocked = balls.any {
                it.number != ballNumber && !it.pocketed && hypot(it.x - x, it.y - y) < minClearance
            }
            if (!blocked) break
            x += 0.5f
        }
        ball.x = x.coerceIn(Table.R, Table.LENGTH - Table.R)
        ball.y = y
        ball.pocketed = false
        ball.pocketAnim = 0f
        ball.pocketIndex = -1
        ball.stop()
    }
}
