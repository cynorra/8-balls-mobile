package com.rork.ballsurge.game.render

import android.graphics.Paint as AndroidPaint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.rork.ballsurge.R
import com.rork.ballsurge.data.CueDef
import com.rork.ballsurge.data.TableSkin
import com.rork.ballsurge.game.AimPreview
import com.rork.ballsurge.game.Ball
import com.rork.ballsurge.game.ImpactRipple
import com.rork.ballsurge.game.Particle
import com.rork.ballsurge.game.Phase
import com.rork.ballsurge.game.Pocket
import com.rork.ballsurge.game.Table
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

private class TableTransform {
    var scale: Float = 1f
    var originX: Float = 0f
    var originY: Float = 0f

    fun update(width: Float, height: Float) {
        if (width <= 0f || height <= 0f) return
        val margin = 2.6f
        val totalW = Table.LENGTH + Table.RAIL * 2f + margin * 2f
        val totalH = Table.WIDTH + Table.RAIL * 2f + margin * 2f
        scale = min(width / totalW, height / totalH)
        originX = (width - Table.LENGTH * scale) * 0.5f
        originY = (height - Table.WIDTH * scale) * 0.5f
    }

    fun wx(x: Float): Float = originX + x * scale
    fun wy(y: Float): Float = originY + y * scale
    fun invX(px: Float): Float = (px - originX) / scale
    fun invY(py: Float): Float = (py - originY) / scale
}

private val BALL_COLORS = arrayOf(
    Color(0xFFF7F5EE), // 0: Cue ball (warm ivory)
    Color(0xFFFFC21A), // 1: Yellow
    Color(0xFF1E5BE0), // 2: Blue
    Color(0xFFEA1F2A), // 3: Red
    Color(0xFF7A2FE0), // 4: Purple
    Color(0xFFFF7316), // 5: Orange
    Color(0xFF12A050), // 6: Green
    Color(0xFF9A1E1E), // 7: Maroon
    Color(0xFF14161B), // 8: Black
    Color(0xFFFFC21A), // 9: Yellow stripe
    Color(0xFF1E5BE0), // 10: Blue stripe
    Color(0xFFEA1F2A), // 11: Red stripe
    Color(0xFF7A2FE0), // 12: Purple stripe
    Color(0xFFFF7316), // 13: Orange stripe
    Color(0xFF12A050), // 14: Green stripe
    Color(0xFF9A1E1E)  // 15: Maroon stripe
)

private val LONG_DIAMONDS = floatArrayOf(12.5f, 25f, 37.5f, 62.5f, 75f, 87.5f)
private val SHORT_DIAMONDS = floatArrayOf(12.5f, 25f, 37.5f)

private fun ballColor(number: Int): Color =
    BALL_COLORS[number.coerceIn(0, BALL_COLORS.lastIndex)]

private fun Color.darken(factor: Float): Color = Color(
    red = (red * factor).coerceIn(0f, 1f),
    green = (green * factor).coerceIn(0f, 1f),
    blue = (blue * factor).coerceIn(0f, 1f),
    alpha = alpha
)

private fun Color.lighten(amount: Float): Color = Color(
    red = (red + (1f - red) * amount).coerceIn(0f, 1f),
    green = (green + (1f - green) * amount).coerceIn(0f, 1f),
    blue = (blue + (1f - blue) * amount).coerceIn(0f, 1f),
    alpha = alpha
)

private fun normalizeAngle(angle: Float): Float {
    var a = angle
    val twoPi = (2.0 * PI).toFloat()
    val pi = PI.toFloat()
    while (a > pi) a -= twoPi
    while (a < -pi) a += twoPi
    return a
}

private fun clipRayToFelt(
    startX: Float,
    startY: Float,
    dirX: Float,
    dirY: Float,
    maxLen: Float
): Pair<Float, Float> {
    val minX = Table.R * 0.5f
    val maxX = Table.LENGTH - Table.R * 0.5f
    val minY = Table.R * 0.5f
    val maxY = Table.WIDTH - Table.R * 0.5f

    var t = maxLen.coerceAtLeast(0f)
    if (dirX > 1e-5f) {
        t = min(t, (maxX - startX) / dirX)
    } else if (dirX < -1e-5f) {
        t = min(t, (minX - startX) / dirX)
    }
    if (dirY > 1e-5f) {
        t = min(t, (maxY - startY) / dirY)
    } else if (dirY < -1e-5f) {
        t = min(t, (minY - startY) / dirY)
    }
    val clampedT = t.coerceAtLeast(0f)
    val endX = (startX + dirX * clampedT).coerceIn(minX, maxX)
    val endY = (startY + dirY * clampedT).coerceIn(minY, maxY)
    return endX to endY
}

private fun chalkColor(chalkId: String): Color = when (chalkId.lowercase()) {
    "green", "emerald" -> Color(0xFF16A34A)
    "carbon" -> Color(0xFF374151)
    "jade" -> Color(0xFF10B981)
    "ice" -> Color(0xFF7DD3FC)
    "crimson", "red" -> Color(0xFFDC2626)
    "fire", "phoenix" -> Color(0xFFF97316)
    "amethyst", "royal" -> Color(0xFF9333EA)
    "gold" -> Color(0xFFEAB308)
    "diamond" -> Color(0xFFBAE6FD)
    "neon" -> Color(0xFF22D3EE)
    "obsidian" -> Color(0xFF1F2937)
    "ottoman" -> Color(0xFF14B8A6)
    "pulse" -> Color(0xFFEC4899)
    "venom" -> Color(0xFF84CC16)
    "dragon" -> Color(0xFFEF4444)
    "galaxy" -> Color(0xFFA855F7)
    "surge" -> Color(0xFF38F2D6)
    else -> Color(0xFF2884E8)
}

@Composable
fun PoolTableCanvas(
    balls: List<Ball>,
    phase: Phase,
    playerTurn: Boolean,
    isBreakShot: Boolean,
    aimAngle: Float,
    power: Float,
    pulling: Boolean,
    aimPreview: AimPreview?,
    particles: List<Particle>,
    tableSkin: TableSkin,
    cue: CueDef,
    aimGuideLevel: Int,
    frameTick: Long,
    onAimChange: (Float) -> Unit,
    onCueBallDrag: (Float, Float) -> Unit,
    onCueBallDrop: () -> Unit,
    modifier: Modifier = Modifier,
    aimSensitivity: Float = 1.0f,
    tapToAim: Boolean = true,
    chalkId: String = "classic",
    ballSkinId: String = "classic",
    cueStrikeAnim: Float = 0f,
    cueStrikeAngle: Float = 0f,
    cueStrikeX: Float = 0f,
    cueStrikeY: Float = 0f,
    impactRipples: List<ImpactRipple> = emptyList()
) {
    val transform = remember { TableTransform() }
    val resources = LocalContext.current.resources
    val feltTexture = remember(resources) {
        runCatching { ImageBitmap.imageResource(resources, R.drawable.tex_felt_hd) }.getOrNull()
    }
    val woodTexture = remember(resources) {
        runCatching { ImageBitmap.imageResource(resources, R.drawable.tex_wood_hd) }.getOrNull()
    }

    val numberPaint = remember {
        AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(20, 22, 27)
            textAlign = AndroidPaint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
    }

    val watermarkPaint = remember {
        AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(26, 255, 255, 255)
            textAlign = AndroidPaint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            letterSpacing = 0.14f
        }
    }

    val watermarkSubPaint = remember {
        AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(34, 255, 255, 255)
            textAlign = AndroidPaint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
    }

    val latestPhase by rememberUpdatedState(phase)
    val latestPlayerTurn by rememberUpdatedState(playerTurn)
    val latestIsBreak by rememberUpdatedState(isBreakShot)
    val latestAimAngle by rememberUpdatedState(aimAngle)
    val latestBalls by rememberUpdatedState(balls)
    val latestOnAimChange by rememberUpdatedState(onAimChange)
    val latestOnCueBallDrag by rememberUpdatedState(onCueBallDrag)
    val latestOnCueBallDrop by rememberUpdatedState(onCueBallDrop)
    val latestAimSensitivity by rememberUpdatedState(aimSensitivity)
    val latestTapToAim by rememberUpdatedState(tapToAim)

    Canvas(
        modifier = modifier
            .onSizeChanged { size ->
                transform.update(size.width.toFloat(), size.height.toFloat())
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val curPhase = latestPhase
                    if (!latestPlayerTurn) return@awaitEachGesture

                    if (curPhase == Phase.BALL_IN_HAND) {
                        val maxX = if (latestIsBreak) Table.HEAD_X else Table.LENGTH - Table.R
                        fun emitDrag(pos: Offset) {
                            val tx = transform.invX(pos.x).coerceIn(Table.R, maxX)
                            val ty = transform.invY(pos.y).coerceIn(Table.R, Table.WIDTH - Table.R)
                            latestOnCueBallDrag(tx, ty)
                        }
                        emitDrag(down.position)
                        down.consume()

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id }
                                ?: event.changes.firstOrNull()
                                ?: break
                            if (!change.pressed) {
                                change.consume()
                                latestOnCueBallDrop()
                                break
                            }
                            if (change.positionChanged()) {
                                emitDrag(change.position)
                                change.consume()
                            }
                        }
                    } else if (curPhase == Phase.AIMING || curPhase == Phase.BREAK) {
                        val cueBall = latestBalls.firstOrNull { it.number == 0 && !it.pocketed }
                            ?: return@awaitEachGesture
                        val cbPx = Offset(transform.wx(cueBall.x), transform.wy(cueBall.y))
                        val startPos = down.position
                        var prevTouchAngle = atan2(startPos.y - cbPx.y, startPos.x - cbPx.x)
                        var workingAim = latestAimAngle
                        var totalMoved = 0f
                        var lastPos = startPos
                        down.consume()

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id }
                                ?: event.changes.firstOrNull()
                                ?: break
                            if (!change.pressed) {
                                // Quick tap away from cue ball aims directly toward the tapped spot
                                val distFromCue = hypot(
                                    (startPos.x - cbPx.x).toDouble(),
                                    (startPos.y - cbPx.y).toDouble()
                                ).toFloat()
                                if (latestTapToAim && totalMoved < 10f && distFromCue > transform.scale * Table.R * 1.4f) {
                                    latestOnAimChange(
                                        atan2(startPos.y - cbPx.y, startPos.x - cbPx.x)
                                    )
                                }
                                change.consume()
                                break
                            }
                            if (change.positionChanged()) {
                                val pos = change.position
                                totalMoved += hypot(
                                    (pos.x - lastPos.x).toDouble(),
                                    (pos.y - lastPos.y).toDouble()
                                ).toFloat()
                                lastPos = pos

                                val distFromCue = hypot(
                                    (pos.x - cbPx.x).toDouble(),
                                    (pos.y - cbPx.y).toDouble()
                                ).toFloat()
                                if (distFromCue > 8f) {
                                    val currAngle = atan2(pos.y - cbPx.y, pos.x - cbPx.x)
                                    val delta = normalizeAngle(currAngle - prevTouchAngle)
                                    // Fine precision when close, natural 1:1 rotation at normal distance, scaled by sensitivity
                                    val sens = latestAimSensitivity.coerceIn(0.3f, 2.0f)
                                    val precisionFactor =
                                        (distFromCue / (transform.scale * 14f)).coerceIn(0.35f, 1.0f)
                                    workingAim = normalizeAngle(workingAim + delta * precisionFactor * sens)
                                    prevTouchAngle = currAngle
                                    latestOnAimChange(workingAim)
                                }
                                change.consume()
                            }
                        }
                    }
                }
            }
    ) {
        transform.update(size.width, size.height)
        val pulse = (sin(frameTick * 0.12f) * 0.5f + 0.5f)

        // 1 & 2. Table shadow, outer wood/metallic frame, corner plates, 18 diamond sights
        drawOuterFrame(transform, tableSkin, woodTexture)

        // 3. Felt cloth, cushion bevels, shadows, headstring, watermark, foot spot
        drawFeltAndMarkings(transform, tableSkin, watermarkPaint, watermarkSubPaint, feltTexture)

        // 4. 6 dark recessed pockets with leather lip & depth gradient
        drawPockets(transform, tableSkin)

        // 4b. Expanding impact shockwave ripples on the felt
        if (impactRipples.isNotEmpty()) {
            drawImpactRipples(transform, impactRipples)
        }

        // 8. Ball-in-hand placement zone highlight
        if (phase == Phase.BALL_IN_HAND && playerTurn) {
            drawBallInHandZone(transform, isBreakShot, pulse)
        }

        // 5. Pool balls (dropping balls, then shadows, then active balls)
        drawBalls(transform, balls, tableSkin, numberPaint, ballSkinId)

        // 8b. Pulsing ring & drag arrows around cue ball during ball-in-hand
        val cueBall = balls.firstOrNull { it.number == 0 && !it.pocketed }
        if (phase == Phase.BALL_IN_HAND && playerTurn && cueBall != null) {
            drawBallInHandRing(transform, cueBall, pulse)
        }

        // 6. Crisp aim guide
        val showAim = (phase == Phase.AIMING || phase == Phase.BREAK) && playerTurn
        if (showAim && aimPreview != null && cueBall != null) {
            drawAimGuide(transform, cueBall, balls, aimPreview, cue, aimGuideLevel, pulse)
        }

        // 7. Detailed cue stick (animated strike follow-through or active aiming)
        val showCue = (showAim || phase == Phase.BOT_THINKING) && cueBall != null
        if (cueStrikeAnim > 0.01f) {
            val strikeAlpha = cueStrikeAnim.coerceIn(0f, 1f)
            val progress = 1f - strikeAlpha
            val easedProgress = progress * (2f - progress)
            val lungeUnits = 2.2f * easedProgress
            drawCueStick(
                t = transform,
                anchorX = cueStrikeX,
                anchorY = cueStrikeY,
                aimAngle = cueStrikeAngle,
                power = 0f,
                pulling = false,
                cue = cue,
                chalkId = chalkId,
                pulse = pulse,
                alpha = strikeAlpha,
                tipGapOverride = (Table.R - lungeUnits) * transform.scale
            )
            if (cueStrikeAnim > 0.65f) {
                drawCueImpactFlash(
                    t = transform,
                    strikeX = cueStrikeX,
                    strikeY = cueStrikeY,
                    strikeAngle = cueStrikeAngle,
                    cueStrikeAnim = cueStrikeAnim
                )
            }
        } else if (showCue && cueBall != null) {
            drawCueStick(
                t = transform,
                anchorX = cueBall.x,
                anchorY = cueBall.y,
                aimAngle = aimAngle,
                power = power,
                pulling = pulling,
                cue = cue,
                chalkId = chalkId,
                pulse = pulse,
                alpha = if (phase == Phase.BOT_THINKING) 0.9f else 1f
            )
        }

        // 10. Spark / glow particles on top
        if (particles.isNotEmpty()) {
            drawParticles(transform, particles)
        }
    }
}

private fun DrawScope.drawOuterFrame(
    t: TableTransform,
    skin: TableSkin,
    woodTexture: ImageBitmap?
) {
    val rail = Table.RAIL
    val outerLeft = t.wx(-rail)
    val outerTop = t.wy(-rail)
    val outerW = (Table.LENGTH + rail * 2f) * t.scale
    val outerH = (Table.WIDTH + rail * 2f) * t.scale
    val cornerR = rail * 0.88f * t.scale

    // Layered drop shadow beneath the table
    drawRoundRect(
        color = Color.Black.copy(alpha = 0.24f),
        topLeft = Offset(outerLeft + 0.5f * t.scale, outerTop + 1.55f * t.scale),
        size = Size(outerW, outerH),
        cornerRadius = CornerRadius(cornerR * 1.08f, cornerR * 1.08f)
    )
    drawRoundRect(
        color = Color.Black.copy(alpha = 0.42f),
        topLeft = Offset(outerLeft + 0.25f * t.scale, outerTop + 0.85f * t.scale),
        size = Size(outerW, outerH),
        cornerRadius = CornerRadius(cornerR * 1.02f, cornerR * 1.02f)
    )

    val railBase = Color(skin.railColor)
    val trimBase = Color(skin.trimColor)

    // Outer wood / metallic body with overhead directional lighting
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(
                railBase.lighten(0.24f),
                railBase,
                railBase.darken(0.68f)
            ),
            start = Offset(outerLeft, outerTop),
            end = Offset(outerLeft + outerW, outerTop + outerH)
        ),
        topLeft = Offset(outerLeft, outerTop),
        size = Size(outerW, outerH),
        cornerRadius = CornerRadius(cornerR, cornerR)
    )

    // Subtle HD wood grain overlay clipped inside outer rail frame
    if (woodTexture != null) {
        val frameClip = Path().apply {
            addRoundRect(
                RoundRect(
                    left = outerLeft,
                    top = outerTop,
                    right = outerLeft + outerW,
                    bottom = outerTop + outerH,
                    cornerRadius = CornerRadius(cornerR, cornerR)
                )
            )
        }
        clipPath(frameClip) {
            drawImage(
                image = woodTexture,
                dstOffset = IntOffset(outerLeft.roundToInt(), outerTop.roundToInt()),
                dstSize = IntSize(
                    outerW.roundToInt().coerceAtLeast(1),
                    outerH.roundToInt().coerceAtLeast(1)
                ),
                alpha = 0.28f
            )
        }
    }

    // Outer metallic/dark rim bevel
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.30f),
                trimBase.copy(alpha = 0.22f),
                Color.Black.copy(alpha = 0.48f)
            ),
            start = Offset(outerLeft, outerTop),
            end = Offset(outerLeft + outerW, outerTop + outerH)
        ),
        topLeft = Offset(outerLeft, outerTop),
        size = Size(outerW, outerH),
        cornerRadius = CornerRadius(cornerR, cornerR),
        style = Stroke(width = (0.34f * t.scale).coerceAtLeast(1.5f))
    )

    // Inner decorative metallic trim inlay along the rails
    val trimInset = 0.65f * t.scale
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(
                trimBase.lighten(0.35f).copy(alpha = 0.72f),
                trimBase.copy(alpha = 0.55f),
                trimBase.darken(0.55f).copy(alpha = 0.72f)
            ),
            start = Offset(outerLeft, outerTop),
            end = Offset(outerLeft + outerW, outerTop + outerH)
        ),
        topLeft = Offset(outerLeft + trimInset, outerTop + trimInset),
        size = Size(outerW - trimInset * 2f, outerH - trimInset * 2f),
        cornerRadius = CornerRadius((cornerR - trimInset).coerceAtLeast(2f)),
        style = Stroke(width = (0.20f * t.scale).coerceAtLeast(1f))
    )

    // Gold / metallic corner plates at the 4 corners
    drawCornerPlates(t, outerLeft, outerTop, outerW, outerH, cornerR, trimBase)

    // Side pocket metallic saddle plates
    val saddleW = 5.4f * t.scale
    val saddleH = 2.0f * t.scale
    val midX = t.wx(Table.LENGTH * 0.5f)
    val metallicBrushTop = Brush.horizontalGradient(
        colors = listOf(trimBase.darken(0.6f), trimBase.lighten(0.35f), trimBase, trimBase.darken(0.6f)),
        startX = midX - saddleW * 0.5f,
        endX = midX + saddleW * 0.5f
    )
    drawRoundRect(
        brush = metallicBrushTop,
        topLeft = Offset(midX - saddleW * 0.5f, outerTop),
        size = Size(saddleW, saddleH),
        cornerRadius = CornerRadius(0.6f * t.scale)
    )
    drawRoundRect(
        brush = metallicBrushTop,
        topLeft = Offset(midX - saddleW * 0.5f, outerTop + outerH - saddleH),
        size = Size(saddleW, saddleH),
        cornerRadius = CornerRadius(0.6f * t.scale)
    )

    // 18 Diamond sights (6 top + 6 bottom + 3 left + 3 right)
    val diamondR = 0.44f * t.scale
    val topY = t.wy(-rail * 0.50f)
    val botY = t.wy(Table.WIDTH + rail * 0.50f)
    val leftX = t.wx(-rail * 0.50f)
    val rightX = t.wx(Table.LENGTH + rail * 0.50f)

    for (dx in LONG_DIAMONDS) {
        drawDiamondSight(t.wx(dx), topY, diamondR, trimBase)
        drawDiamondSight(t.wx(dx), botY, diamondR, trimBase)
    }
    for (dy in SHORT_DIAMONDS) {
        drawDiamondSight(leftX, t.wy(dy), diamondR, trimBase)
        drawDiamondSight(rightX, t.wy(dy), diamondR, trimBase)
    }
}

private fun DrawScope.drawCornerPlates(
    t: TableTransform,
    left: Float,
    top: Float,
    width: Float,
    height: Float,
    cornerR: Float,
    trimBase: Color
) {
    val plateSpan = Table.RAIL * 1.45f * t.scale
    val plateThickness = Table.RAIL * 0.62f * t.scale
    val plateStroke = Stroke(width = plateThickness, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val r = cornerR * 0.72f
    val inset = plateThickness * 0.5f

    val corners = listOf(
        // Top-left
        Path().apply {
            moveTo(left + inset, top + plateSpan)
            lineTo(left + inset, top + r)
            quadraticTo(left + inset, top + inset, left + r, top + inset)
            lineTo(left + plateSpan, top + inset)
        },
        // Top-right
        Path().apply {
            moveTo(left + width - plateSpan, top + inset)
            lineTo(left + width - r, top + inset)
            quadraticTo(left + width - inset, top + inset, left + width - inset, top + r)
            lineTo(left + width - inset, top + plateSpan)
        },
        // Bottom-left
        Path().apply {
            moveTo(left + inset, top + height - plateSpan)
            lineTo(left + inset, top + height - r)
            quadraticTo(left + inset, top + height - inset, left + r, top + height - inset)
            lineTo(left + plateSpan, top + height - inset)
        },
        // Bottom-right
        Path().apply {
            moveTo(left + width - plateSpan, top + height - inset)
            lineTo(left + width - r, top + height - inset)
            quadraticTo(left + width - inset, top + height - inset, left + width - inset, top + height - r)
            lineTo(left + width - inset, top + height - plateSpan)
        }
    )

    val metalBrush = Brush.linearGradient(
        colors = listOf(
            trimBase.lighten(0.42f),
            trimBase,
            trimBase.darken(0.55f),
            trimBase.lighten(0.22f)
        ),
        start = Offset(left, top),
        end = Offset(left + width, top + height)
    )

    for (p in corners) {
        drawPath(path = p, brush = metalBrush, style = plateStroke)
        drawPath(
            path = p,
            color = Color.White.copy(alpha = 0.28f),
            style = Stroke(width = (plateThickness * 0.22f).coerceAtLeast(1f), cap = StrokeCap.Round)
        )
    }
}

private fun DrawScope.drawDiamondSight(cx: Float, cy: Float, r: Float, trimBase: Color) {
    val path = Path().apply {
        moveTo(cx, cy - r * 1.15f)
        lineTo(cx + r * 0.85f, cy)
        lineTo(cx, cy + r * 1.15f)
        lineTo(cx - r * 0.85f, cy)
        close()
    }
    // Subtle recessed border
    drawPath(path = path, color = Color.Black.copy(alpha = 0.45f), style = Stroke(width = (r * 0.35f).coerceAtLeast(1f)))
    // Mother-of-pearl / metallic inlay fill
    drawPath(
        path = path,
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFFFFFDF5), trimBase.lighten(0.55f), trimBase.darken(0.75f)),
            start = Offset(cx - r, cy - r),
            end = Offset(cx + r, cy + r)
        )
    )
}

private fun DrawScope.drawFeltAndMarkings(
    t: TableTransform,
    skin: TableSkin,
    watermarkPaint: AndroidPaint,
    watermarkSubPaint: AndroidPaint,
    feltTexture: ImageBitmap?
) {
    val feltLeft = t.wx(0f)
    val feltTop = t.wy(0f)
    val feltW = Table.LENGTH * t.scale
    val feltH = Table.WIDTH * t.scale

    val feltCenter = Color(skin.feltCenterColor)
    val feltEdge = Color(skin.feltColor)
    val cushionDepth = 1.05f * t.scale

    // Cushion rubber lip frame just outside the felt playing area
    drawRoundRect(
        color = feltEdge.darken(0.52f),
        topLeft = Offset(feltLeft - cushionDepth, feltTop - cushionDepth),
        size = Size(feltW + cushionDepth * 2f, feltH + cushionDepth * 2f),
        cornerRadius = CornerRadius(1.2f * t.scale)
    )

    // Cushion bevel strips (top & left slightly darker underside, bottom & right catching light)
    val bevelW = cushionDepth * 0.85f
    drawRect(
        color = feltEdge.darken(0.68f),
        topLeft = Offset(feltLeft - bevelW, feltTop - bevelW),
        size = Size(feltW + bevelW * 2f, bevelW)
    )
    drawRect(
        color = feltEdge.lighten(0.08f).darken(0.86f),
        topLeft = Offset(feltLeft - bevelW, feltTop + feltH),
        size = Size(feltW + bevelW * 2f, bevelW)
    )
    drawRect(
        color = feltEdge.darken(0.72f),
        topLeft = Offset(feltLeft - bevelW, feltTop),
        size = Size(bevelW, feltH)
    )
    drawRect(
        color = feltEdge.darken(0.80f),
        topLeft = Offset(feltLeft + feltW, feltTop),
        size = Size(bevelW, feltH)
    )

    // Main radial-gradient felt cloth
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(feltCenter, feltEdge, feltEdge.darken(0.80f)),
            center = Offset(t.wx(Table.LENGTH * 0.5f), t.wy(Table.WIDTH * 0.5f)),
            radius = Table.LENGTH * 0.64f * t.scale
        ),
        topLeft = Offset(feltLeft, feltTop),
        size = Size(feltW, feltH)
    )

    // Subtle HD cloth weave texture clipped inside the felt playing area
    val feltClip = Path().apply {
        addRect(Rect(feltLeft, feltTop, feltLeft + feltW, feltTop + feltH))
    }
    if (feltTexture != null) {
        clipPath(feltClip) {
            drawImage(
                image = feltTexture,
                dstOffset = IntOffset(feltLeft.roundToInt(), feltTop.roundToInt()),
                dstSize = IntSize(
                    feltW.roundToInt().coerceAtLeast(1),
                    feltH.roundToInt().coerceAtLeast(1)
                ),
                alpha = 0.22f
            )
        }
    }

    // Overhead billiard lamp studio lighting & subtle corner/rail ambient occlusion
    clipPath(feltClip) {
        val tableCenter = Offset(t.wx(Table.LENGTH * 0.5f), t.wy(Table.WIDTH * 0.5f))

        // Broad warm chandelier studio glow across the center of the felt
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFFF8E7).copy(alpha = 0.09f),
                    Color(0xFFFFF3D4).copy(alpha = 0.045f),
                    Color.Transparent
                ),
                center = tableCenter,
                radius = feltW * 0.44f
            ),
            topLeft = Offset(feltLeft + feltW * 0.12f, feltTop + feltH * 0.10f),
            size = Size(feltW * 0.76f, feltH * 0.80f)
        )

        // Subtle overhead rectangular pool-lamp hotspot reflection in center
        val lampW = feltW * 0.52f
        val lampH = feltH * 0.30f
        drawRoundRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFFFBF0).copy(alpha = 0.065f),
                    Color(0xFFFFF5DC).copy(alpha = 0.025f),
                    Color.Transparent
                ),
                center = tableCenter,
                radius = lampW * 0.58f
            ),
            topLeft = Offset(tableCenter.x - lampW * 0.5f, tableCenter.y - lampH * 0.5f),
            size = Size(lampW, lampH),
            cornerRadius = CornerRadius(lampH * 0.45f, lampH * 0.45f)
        )

        // Subtle outer felt vignette for chandelier falloff
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.Transparent,
                    Color.Transparent,
                    Color.Black.copy(alpha = 0.14f)
                ),
                center = tableCenter,
                radius = feltW * 0.62f
            ),
            topLeft = Offset(feltLeft, feltTop),
            size = Size(feltW, feltH)
        )

        // Corner ambient occlusion pools near the 4 rail corners
        val cornerAoRadius = 15.5f * t.scale
        val corners = arrayOf(
            Offset(feltLeft, feltTop),
            Offset(feltLeft + feltW, feltTop),
            Offset(feltLeft, feltTop + feltH),
            Offset(feltLeft + feltW, feltTop + feltH)
        )
        for (corner in corners) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = 0.22f),
                        Color.Black.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    center = corner,
                    radius = cornerAoRadius
                ),
                radius = cornerAoRadius,
                center = corner
            )
        }
    }

    // Inner rail shadows cast onto the felt cloth
    val topShadowH = 1.85f * t.scale
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color.Black.copy(alpha = 0.40f), Color.Transparent),
            startY = feltTop,
            endY = feltTop + topShadowH
        ),
        topLeft = Offset(feltLeft, feltTop),
        size = Size(feltW, topShadowH)
    )
    val botShadowH = 1.25f * t.scale
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.24f)),
            startY = feltTop + feltH - botShadowH,
            endY = feltTop + feltH
        ),
        topLeft = Offset(feltLeft, feltTop + feltH - botShadowH),
        size = Size(feltW, botShadowH)
    )
    val leftShadowW = 1.65f * t.scale
    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(Color.Black.copy(alpha = 0.34f), Color.Transparent),
            startX = feltLeft,
            endX = feltLeft + leftShadowW
        ),
        topLeft = Offset(feltLeft, feltTop),
        size = Size(leftShadowW, feltH)
    )
    val rightShadowW = 1.25f * t.scale
    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.22f)),
            startX = feltLeft + feltW - rightShadowW,
            endX = feltLeft + feltW
        ),
        topLeft = Offset(feltLeft + feltW - rightShadowW, feltTop),
        size = Size(rightShadowW, feltH)
    )

    // Crisp inner cushion edge highlight
    drawRect(
        color = Color.White.copy(alpha = 0.08f),
        topLeft = Offset(feltLeft, feltTop),
        size = Size(feltW, feltH),
        style = Stroke(width = (0.14f * t.scale).coerceAtLeast(1f))
    )

    // Subtle center watermark ring ("8 BALL SURGE")
    val center = Offset(t.wx(Table.LENGTH * 0.5f), t.wy(Table.WIDTH * 0.5f))
    val ringOuterR = 7.4f * t.scale
    val ringInnerR = 6.5f * t.scale
    drawCircle(
        color = Color.White.copy(alpha = 0.075f),
        radius = ringOuterR,
        center = center,
        style = Stroke(width = (0.22f * t.scale).coerceAtLeast(1f))
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.055f),
        radius = ringInnerR,
        center = center,
        style = Stroke(width = (0.12f * t.scale).coerceAtLeast(0.8f))
    )

    drawIntoCanvas { canvas ->
        watermarkSubPaint.textSize = (3.4f * t.scale).coerceAtLeast(8f)
        val numY = center.y - 0.5f * t.scale
        canvas.nativeCanvas.drawText("8", center.x, numY, watermarkSubPaint)

        watermarkPaint.textSize = (1.55f * t.scale).coerceAtLeast(6f)
        val labelY = center.y + 2.2f * t.scale
        canvas.nativeCanvas.drawText("8 BALL SURGE", center.x, labelY, watermarkPaint)
    }

    // Headstring (baulk line) at Table.HEAD_X
    val headX = t.wx(Table.HEAD_X)
    drawLine(
        color = Color.White.copy(alpha = 0.20f),
        start = Offset(headX, feltTop + 0.5f * t.scale),
        end = Offset(headX, feltTop + feltH - 0.5f * t.scale),
        strokeWidth = (0.16f * t.scale).coerceAtLeast(1f)
    )

    // Head spot at (Table.HEAD_X, 25f)
    drawCircle(
        color = Color.White.copy(alpha = 0.28f),
        radius = 0.35f * t.scale,
        center = Offset(headX, t.wy(25f))
    )

    // Foot spot at (Table.FOOT_X, 25f)
    val footSpot = Offset(t.wx(Table.FOOT_X), t.wy(25f))
    drawCircle(
        color = Color.Black.copy(alpha = 0.35f),
        radius = 0.56f * t.scale,
        center = footSpot
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.45f),
        radius = 0.36f * t.scale,
        center = footSpot
    )
}

private fun DrawScope.drawPockets(t: TableTransform, skin: TableSkin) {
    val trimBase = Color(skin.trimColor)
    val tableCx = Table.LENGTH * 0.5f
    val tableCy = Table.WIDTH * 0.5f

    for (pocket in Table.pockets) {
        val px = t.wx(pocket.x)
        val py = t.wy(pocket.y)
        val r = pocket.r * t.scale

        // Direction from pocket toward table center for recessed depth shading
        val dx = tableCx - pocket.x
        val dy = tableCy - pocket.y
        val len = hypot(dx.toDouble(), dy.toDouble()).toFloat().coerceAtLeast(1f)
        val nx = dx / len
        val ny = dy / len

        // Subtle inner bevel shadow under the cushion nose near each pocket
        val noseShadowCenter = Offset(px + nx * r * 0.22f, py + ny * r * 0.22f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.Black.copy(alpha = 0.36f),
                    Color.Black.copy(alpha = 0.14f),
                    Color.Transparent
                ),
                center = noseShadowCenter,
                radius = r * 1.46f
            ),
            radius = r * 1.46f,
            center = noseShadowCenter
        )

        // Leather outer pocket collar
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF2B221D), Color(0xFF171210), Color(0xFF0A0807)),
                center = Offset(px, py),
                radius = r * 1.28f
            ),
            radius = r * 1.26f,
            center = Offset(px, py)
        )

        // Crisp golden/metallic pocket rim sheen catching studio light
        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color(0xFFFFEAB5).copy(alpha = 0.64f),
                    trimBase.lighten(0.32f).copy(alpha = 0.56f),
                    trimBase.darken(0.50f).copy(alpha = 0.42f),
                    Color(0xFFFFF3CE).copy(alpha = 0.44f)
                ),
                start = Offset(px - r * 1.2f, py - r * 1.2f),
                end = Offset(px + r * 1.2f, py + r * 1.2f)
            ),
            radius = r * 1.24f,
            center = Offset(px, py),
            style = Stroke(width = (0.18f * t.scale).coerceAtLeast(1.1f))
        )

        // Fine specular highlight along the upper-left metallic rim
        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.40f),
                    Color(0xFFFFE8A6).copy(alpha = 0.14f),
                    Color.Transparent
                ),
                start = Offset(px - r * 1.15f, py - r * 1.15f),
                end = Offset(px + r * 0.5f, py + r * 0.5f)
            ),
            radius = r * 1.18f,
            center = Offset(px, py),
            style = Stroke(width = (0.10f * t.scale).coerceAtLeast(0.8f))
        )

        // Deep recessed pocket interior
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFF030406),
                    Color(0xFF090B0F),
                    Color(0xFF1A1E26)
                ),
                center = Offset(px - nx * r * 0.22f, py - ny * r * 0.22f),
                radius = r * 1.15f
            ),
            radius = r * 1.02f,
            center = Offset(px, py)
        )

        // Inner bevel shadow ring inside pocket jaw
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.Transparent,
                    Color.Transparent,
                    Color.Black.copy(alpha = 0.55f)
                ),
                center = Offset(px + nx * r * 0.14f, py + ny * r * 0.14f),
                radius = r * 1.04f
            ),
            radius = r * 1.02f,
            center = Offset(px, py)
        )

        // Inner dark rim definition
        drawCircle(
            color = Color.Black.copy(alpha = 0.72f),
            radius = r * 1.02f,
            center = Offset(px, py),
            style = Stroke(width = (0.20f * t.scale).coerceAtLeast(1f))
        )
    }
}

private fun DrawScope.drawBalls(
    t: TableTransform,
    balls: List<Ball>,
    skin: TableSkin,
    numberPaint: AndroidPaint,
    ballSkinId: String
) {
    val feltBounce = Color(skin.feltColor)

    // Pass 1: Pocket-dropping balls (rendered underneath active balls inside pocket mouths)
    for (ball in balls) {
        if (ball.pocketed && ball.pocketAnim < 1f) {
            val anim = ball.pocketAnim.coerceIn(0f, 1f)
            val ballScale = (1f - 0.55f * anim).coerceAtLeast(0.18f)
            val alpha = (1f - anim * anim).coerceIn(0f, 1f)
            drawSingleBall(t, ball, ballScale, alpha, feltBounce, numberPaint, ballSkinId)
        }
    }

    // Pass 2: Ground drop shadows for active balls (drawn before balls so shadows don't cover adjacent balls)
    val baseR = Table.R * t.scale
    for (ball in balls) {
        if (ball.pocketed) continue
        val cx = t.wx(ball.x)
        val cy = t.wy(ball.y)
        val shadowCenter = Offset(cx + baseR * 0.26f, cy + baseR * 0.34f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.Black.copy(alpha = 0.48f),
                    Color.Black.copy(alpha = 0.22f),
                    Color.Transparent
                ),
                center = shadowCenter,
                radius = baseR * 1.16f
            ),
            radius = baseR * 1.16f,
            center = shadowCenter
        )
    }

    // Pass 3: Active 3D-shaded pool balls
    for (ball in balls) {
        if (!ball.pocketed) {
            drawSingleBall(t, ball, 1f, 1f, feltBounce, numberPaint, ballSkinId)
        }
    }
}

private fun DrawScope.drawSingleBall(
    t: TableTransform,
    ball: Ball,
    ballScale: Float,
    alpha: Float,
    feltBounce: Color,
    numberPaint: AndroidPaint,
    ballSkinId: String
) {
    val cx = t.wx(ball.x)
    val cy = t.wy(ball.y)
    val r = Table.R * t.scale * ballScale
    if (r <= 0.5f || alpha <= 0.01f) return

    val center = Offset(cx, cy)
    val lightPos = Offset(cx - r * 0.34f, cy - r * 0.36f)
    val baseColor = ballColor(ball.number)
    val isStripe = ball.number in 9..15
    val isCue = ball.number == 0

    val clipCircle = Path().apply {
        addOval(Rect(cx - r, cy - r, cx + r, cy + r))
    }

    clipPath(clipCircle) {
        if (isCue) {
            // Warm ivory cue ball sphere
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFFFFFF).copy(alpha = alpha),
                        Color(0xFFF6F3EA).copy(alpha = alpha),
                        Color(0xFFD5CFC0).copy(alpha = alpha),
                        Color(0xFFA8A190).copy(alpha = alpha)
                    ),
                    center = lightPos,
                    radius = r * 1.55f
                ),
                radius = r,
                center = center
            )

            // Subtle pro-cup red spin dot driven by ball.rot
            if (ball.rot.size >= 9) {
                val dotOffX = (ball.rot[6].coerceIn(-0.65f, 0.65f)) * r * 0.55f
                val dotOffY = (ball.rot[7].coerceIn(-0.65f, 0.65f)) * r * 0.55f
                val frontFade = ((ball.rot[8] + 1f) * 0.5f).coerceIn(0.25f, 1f)
                drawCircle(
                    color = Color(0xFFD92B36).copy(alpha = 0.62f * frontFade * alpha),
                    radius = (r * 0.14f).coerceAtLeast(1.1f),
                    center = Offset(cx + dotOffX, cy + dotOffY)
                )
            }
        } else if (isStripe) {
            // Ivory base for striped ball
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFFFFFF).copy(alpha = alpha),
                        Color(0xFFF4F1E8).copy(alpha = alpha),
                        Color(0xFFD2CCC0).copy(alpha = alpha)
                    ),
                    center = lightPos,
                    radius = r * 1.55f
                ),
                radius = r,
                center = center
            )

            // Clipped colored stripe band rotated subtly using ball.rot
            val stripeAngleDeg = if (ball.rot.size >= 9) {
                (atan2(ball.rot[3].toDouble(), ball.rot[0].toDouble()) * 180.0 / PI).toFloat()
            } else {
                0f
            }
            val stripeShiftY = if (ball.rot.size >= 9) {
                (ball.rot[7].coerceIn(-0.45f, 0.45f)) * r * 0.28f
            } else {
                0f
            }

            rotate(degrees = stripeAngleDeg, pivot = center) {
                val bandHalfH = r * 0.58f
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            baseColor.darken(0.84f).copy(alpha = alpha),
                            baseColor.lighten(0.14f).copy(alpha = alpha),
                            baseColor.copy(alpha = alpha),
                            baseColor.darken(0.76f).copy(alpha = alpha)
                        ),
                        startY = cy + stripeShiftY - bandHalfH,
                        endY = cy + stripeShiftY + bandHalfH
                    ),
                    topLeft = Offset(cx - r * 1.2f, cy + stripeShiftY - bandHalfH),
                    size = Size(r * 2.4f, bandHalfH * 2f)
                )
            }

            // Spherical 3D shading overlay so stripe curves around the ball
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.Transparent,
                        Color.Black.copy(alpha = 0.22f * alpha),
                        Color.Black.copy(alpha = 0.46f * alpha)
                    ),
                    center = lightPos,
                    radius = r * 1.55f
                ),
                radius = r,
                center = center
            )
        } else {
            // Solid ball (1..8) with rich 3D spherical radial gradient
            val hi = if (ball.number == 8) Color(0xFF454B56) else baseColor.lighten(0.32f)
            val mid = baseColor
            val lo = if (ball.number == 8) Color(0xFF040507) else baseColor.darken(0.45f)

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        hi.copy(alpha = alpha),
                        mid.copy(alpha = alpha),
                        lo.copy(alpha = alpha)
                    ),
                    center = lightPos,
                    radius = r * 1.55f
                ),
                radius = r,
                center = center
            )
        }

        // Number disc & bold number text (1..15)
        if (!isCue) {
            val discOffX = if (ball.rot.size >= 9) {
                ball.rot[6].coerceIn(-0.45f, 0.45f) * r * 0.24f
            } else {
                0f
            }
            val discOffY = if (ball.rot.size >= 9) {
                ball.rot[7].coerceIn(-0.45f, 0.45f) * r * 0.24f
            } else {
                0f
            }
            val discCenter = Offset(cx + discOffX, cy + discOffY)
            val discR = r * 0.45f

            drawCircle(
                color = Color(0xFFFDFBF6).copy(alpha = 0.96f * alpha),
                radius = discR,
                center = discCenter
            )
            drawCircle(
                color = Color.Black.copy(alpha = 0.16f * alpha),
                radius = discR,
                center = discCenter,
                style = Stroke(width = (r * 0.05f).coerceAtLeast(0.6f))
            )

            drawIntoCanvas { canvas ->
                numberPaint.textSize = (r * 0.64f).coerceAtLeast(5f)
                numberPaint.alpha = (255f * alpha).toInt().coerceIn(0, 255)
                val fm = numberPaint.fontMetrics
                val baseline = discCenter.y - (fm.ascent + fm.descent) * 0.5f
                canvas.nativeCanvas.drawText(ball.number.toString(), discCenter.x, baseline, numberPaint)
            }
        }

        // Subtle felt bounce light on bottom-right rim
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    feltBounce.lighten(0.2f).copy(alpha = 0.16f * alpha),
                    Color.Transparent
                ),
                center = Offset(cx + r * 0.55f, cy + r * 0.55f),
                radius = r * 0.72f
            ),
            radius = r,
            center = center
        )

        // Equipped ball skin subtle visual treatment
        val skinKey = ballSkinId.lowercase()
        when (skinKey) {
            "blackgold" -> {
                drawCircle(
                    color = Color(0xFFF5C542).copy(alpha = 0.72f * alpha),
                    radius = r * 0.88f,
                    center = center,
                    style = Stroke(width = (r * 0.085f).coerceAtLeast(0.9f))
                )
            }
            "neon" -> {
                drawCircle(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            Color(0xFF22D3EE).copy(alpha = 0.78f * alpha),
                            Color(0xFFE879F9).copy(alpha = 0.78f * alpha),
                            Color(0xFF22D3EE).copy(alpha = 0.78f * alpha)
                        ),
                        center = center
                    ),
                    radius = r * 0.90f,
                    center = center,
                    style = Stroke(width = (r * 0.11f).coerceAtLeast(1.1f))
                )
            }
            "ice", "snowman" -> {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFE0F2FE).copy(alpha = 0.24f * alpha),
                            Color(0xFF7DD3FC).copy(alpha = 0.14f * alpha),
                            Color(0xFFBAE6FD).copy(alpha = 0.42f * alpha)
                        ),
                        center = center,
                        radius = r
                    ),
                    radius = r,
                    center = center
                )
            }
            "lava", "flame", "demon" -> {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color(0xFFF97316).copy(alpha = 0.22f * alpha),
                            Color(0xFFEF4444).copy(alpha = 0.56f * alpha)
                        ),
                        center = center,
                        radius = r
                    ),
                    radius = r,
                    center = center
                )
            }
            "chrome" -> {
                drawCircle(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.44f * alpha),
                            Color(0xFF94A3B8).copy(alpha = 0.14f * alpha),
                            Color.White.copy(alpha = 0.36f * alpha)
                        ),
                        start = Offset(cx - r, cy - r),
                        end = Offset(cx + r, cy + r)
                    ),
                    radius = r,
                    center = center
                )
            }
            "royal", "galaxy" -> {
                drawCircle(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color(0xFFA855F7).copy(alpha = 0.72f * alpha),
                            Color(0xFFF5C542).copy(alpha = 0.72f * alpha)
                        ),
                        start = Offset(cx - r, cy - r),
                        end = Offset(cx + r, cy + r)
                    ),
                    radius = r * 0.89f,
                    center = center,
                    style = Stroke(width = (r * 0.095f).coerceAtLeast(1.0f))
                )
            }
            "toxic" -> {
                drawCircle(
                    color = Color(0xFF84CC16).copy(alpha = 0.68f * alpha),
                    radius = r * 0.90f,
                    center = center,
                    style = Stroke(width = (r * 0.095f).coerceAtLeast(1.0f))
                )
            }
            "ocean", "tech" -> {
                drawCircle(
                    color = Color(0xFF38BDF8).copy(alpha = 0.62f * alpha),
                    radius = r * 0.90f,
                    center = center,
                    style = Stroke(width = (r * 0.085f).coerceAtLeast(0.9f))
                )
            }
            "classic" -> Unit
            else -> {
                drawCircle(
                    color = Color.White.copy(alpha = 0.30f * alpha),
                    radius = r * 0.88f,
                    center = center,
                    style = Stroke(width = (r * 0.07f).coerceAtLeast(0.8f))
                )
            }
        }

        // Glossy top-left specular highlight
        val specCenter = Offset(cx - r * 0.34f, cy - r * 0.36f)
        val specBoost = if (skinKey == "chrome") 1.15f else 1.0f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.White.copy(alpha = (0.78f * specBoost).coerceAtMost(0.96f) * alpha),
                    Color.White.copy(alpha = (0.22f * specBoost).coerceAtMost(0.45f) * alpha),
                    Color.Transparent
                ),
                center = specCenter,
                radius = r * (if (skinKey == "chrome") 0.50f else 0.42f)
            ),
            radius = r * (if (skinKey == "chrome") 0.50f else 0.42f),
            center = specCenter
        )
        // Sharp pinpoint gloss glint
        drawCircle(
            color = Color.White.copy(alpha = 0.92f * alpha),
            radius = (r * 0.10f).coerceAtLeast(0.9f),
            center = Offset(cx - r * 0.38f, cy - r * 0.40f)
        )
    }

    // Crisp micro-outline for clean separation against felt & adjacent balls
    drawCircle(
        color = Color.Black.copy(alpha = 0.26f * alpha),
        radius = r,
        center = center,
        style = Stroke(width = (0.06f * t.scale).coerceAtLeast(0.75f))
    )
}

private fun DrawScope.drawAimGuide(
    t: TableTransform,
    cueBall: Ball,
    balls: List<Ball>,
    preview: AimPreview,
    cue: CueDef,
    aimGuideLevel: Int,
    pulse: Float
) {
    val start = Offset(t.wx(cueBall.x), t.wy(cueBall.y))
    val hit = Offset(t.wx(preview.hitX), t.wy(preview.hitY))
    val rPx = Table.R * t.scale

    val hitNum = preview.hitBallNumber
    val isCushionHit = hitNum == null
    val isIllegalBall = hitNum != null && !preview.legalTarget

    val legalColor = Color(0xFF42F5E6)
    val cushionColor = Color(0xFFF6D365)
    val illegalColor = Color(0xFFFF4D5A)
    val guideColor = when {
        isCushionHit -> cushionColor
        isIllegalBall -> illegalColor
        else -> legalColor
    }

    val dash = PathEffect.dashPathEffect(
        floatArrayOf((0.9f * t.scale).coerceAtLeast(6f), (0.65f * t.scale).coerceAtLeast(4.5f)),
        0f
    )

    // Soft outer glow on primary aim line
    drawLine(
        color = guideColor.copy(alpha = 0.18f),
        start = start,
        end = hit,
        strokeWidth = (0.42f * t.scale).coerceAtLeast(3.5f),
        cap = StrokeCap.Round
    )

    // Crisp dashed primary aim line
    drawLine(
        color = Color.White.copy(alpha = 0.90f),
        start = start,
        end = hit,
        strokeWidth = (0.16f * t.scale).coerceAtLeast(1.6f),
        cap = StrokeCap.Round,
        pathEffect = dash
    )

    // Ghost ball at impact point
    drawCircle(
        color = guideColor.copy(alpha = if (isCushionHit) 0.12f else 0.14f),
        radius = rPx,
        center = hit
    )
    drawCircle(
        color = if (isCushionHit) Color.White.copy(alpha = 0.88f) else guideColor.copy(alpha = 0.92f),
        radius = rPx,
        center = hit,
        style = Stroke(width = (0.18f * t.scale).coerceAtLeast(1.8f))
    )
    if (isCushionHit) {
        drawCircle(
            color = cushionColor.copy(alpha = 0.60f),
            radius = rPx * 0.84f,
            center = hit,
            style = Stroke(width = (0.10f * t.scale).coerceAtLeast(1.1f))
        )
    }
    drawCircle(
        color = Color.White.copy(alpha = 0.92f),
        radius = (0.18f * t.scale).coerceAtLeast(1.8f),
        center = hit
    )

    // Illegal target X indicator inside ghost ball (only when aiming at an illegal object ball)
    if (isIllegalBall) {
        val cross = rPx * 0.44f
        val xStroke = (0.20f * t.scale).coerceAtLeast(2f)
        drawLine(
            color = illegalColor,
            start = Offset(hit.x - cross, hit.y - cross),
            end = Offset(hit.x + cross, hit.y + cross),
            strokeWidth = xStroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = illegalColor,
            start = Offset(hit.x + cross, hit.y - cross),
            end = Offset(hit.x - cross, hit.y + cross),
            strokeWidth = xStroke,
            cap = StrokeCap.Round
        )
    }

    // Cushion bank/kick reflection line (clipped strictly to felt bounds)
    if (isCushionHit && aimGuideLevel >= 1) {
        val refMag = hypot(preview.cueDeflectX.toDouble(), preview.cueDeflectY.toDouble()).toFloat()
        if (refMag > 0.001f) {
            val rnx = preview.cueDeflectX / refMag
            val rny = preview.cueDeflectY / refMag
            val bankLen = (11f + cue.aim * 2.0f + aimGuideLevel * 4.5f).coerceIn(11f, 44f)
            val (endX, endY) = clipRayToFelt(preview.hitX, preview.hitY, rnx, rny, bankLen)
            val bankEnd = Offset(t.wx(endX), t.wy(endY))
            drawLine(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.85f),
                        cushionColor.copy(alpha = 0.72f),
                        cushionColor.copy(alpha = 0.06f)
                    ),
                    start = hit,
                    end = bankEnd
                ),
                start = hit,
                end = bankEnd,
                strokeWidth = (0.17f * t.scale).coerceAtLeast(1.6f),
                cap = StrokeCap.Round,
                pathEffect = dash
            )
        }
    }

    // Object ball target path & cue ball deflection tangent
    if (hitNum != null) {
        val hitBall = balls.firstOrNull { it.number == hitNum && !it.pocketed }
        val objStartX = hitBall?.x ?: (preview.hitX + preview.objDirX * Table.R * 2f)
        val objStartY = hitBall?.y ?: (preview.hitY + preview.objDirY * Table.R * 2f)
        val objStart = Offset(t.wx(objStartX), t.wy(objStartY))

        val objDirMag = hypot(preview.objDirX.toDouble(), preview.objDirY.toDouble()).toFloat()
        if (preview.legalTarget && objDirMag > 0.001f) {
            val nx = preview.objDirX / objDirMag
            val ny = preview.objDirY / objDirMag
            val objLen = (9f + cue.aim * 2.2f + aimGuideLevel * 4.5f).coerceIn(9f, 46f)
            val (clippedObjX, clippedObjY) = clipRayToFelt(objStartX, objStartY, nx, ny, objLen)
            val objEnd = Offset(t.wx(clippedObjX), t.wy(clippedObjY))

            drawLine(
                brush = Brush.linearGradient(
                    colors = listOf(Color.White.copy(alpha = 0.95f), legalColor.copy(alpha = 0.85f), legalColor.copy(alpha = 0.05f)),
                    start = objStart,
                    end = objEnd
                ),
                start = objStart,
                end = objEnd,
                strokeWidth = (0.24f * t.scale).coerceAtLeast(2.2f),
                cap = StrokeCap.Round
            )
            // Target highlight ring on the hit ball
            drawCircle(
                color = legalColor.copy(alpha = 0.55f),
                radius = rPx * 1.12f,
                center = objStart,
                style = Stroke(width = (0.14f * t.scale).coerceAtLeast(1.4f))
            )

            // Target pocket highlight glow if object-ball ray is lined up with a pocket
            var targetPocket: Pocket? = null
            var bestProj = Float.POSITIVE_INFINITY
            for (pocket in Table.pockets) {
                val px = pocket.x - objStartX
                val py = pocket.y - objStartY
                val proj = px * nx + py * ny
                if (proj > 0f && proj < bestProj) {
                    val perpX = px - proj * nx
                    val perpY = py - proj * ny
                    val perpDist = hypot(perpX.toDouble(), perpY.toDouble()).toFloat()
                    if (perpDist <= pocket.r * 1.15f) {
                        bestProj = proj
                        targetPocket = pocket
                    }
                }
            }
            if (targetPocket != null) {
                val pCenter = Offset(t.wx(targetPocket.x), t.wy(targetPocket.y))
                val pRadius = targetPocket.r * t.scale
                val pocketGlow = Color(0xFF34F5C5)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            pocketGlow.copy(alpha = 0.30f + 0.14f * pulse),
                            legalColor.copy(alpha = 0.14f + 0.08f * pulse),
                            Color.Transparent
                        ),
                        center = pCenter,
                        radius = pRadius * (1.55f + 0.15f * pulse)
                    ),
                    radius = pRadius * (1.55f + 0.15f * pulse),
                    center = pCenter
                )
                drawCircle(
                    color = pocketGlow.copy(alpha = 0.72f + 0.24f * pulse),
                    radius = pRadius * (1.16f + 0.06f * pulse),
                    center = pCenter,
                    style = Stroke(width = (0.20f * t.scale).coerceAtLeast(1.8f))
                )
            }
        }

        // Subtle cue ball deflection tangent line (clipped strictly to felt bounds)
        val defMag = hypot(preview.cueDeflectX.toDouble(), preview.cueDeflectY.toDouble()).toFloat()
        if (defMag > 0.001f) {
            val dnx = preview.cueDeflectX / defMag
            val dny = preview.cueDeflectY / defMag
            val defLen = (5.5f + cue.aim * 0.85f + aimGuideLevel * 1.6f).coerceIn(5.5f, 18f)
            val (clippedDefX, clippedDefY) = clipRayToFelt(preview.hitX, preview.hitY, dnx, dny, defLen)
            val defEnd = Offset(t.wx(clippedDefX), t.wy(clippedDefY))
            drawLine(
                brush = Brush.linearGradient(
                    colors = listOf(Color.White.copy(alpha = 0.65f), Color.White.copy(alpha = 0.04f)),
                    start = hit,
                    end = defEnd
                ),
                start = hit,
                end = defEnd,
                strokeWidth = (0.14f * t.scale).coerceAtLeast(1.3f),
                cap = StrokeCap.Round,
                pathEffect = dash
            )
        }
    }
}

private fun DrawScope.drawCueStick(
    t: TableTransform,
    anchorX: Float,
    anchorY: Float,
    aimAngle: Float,
    power: Float,
    pulling: Boolean,
    cue: CueDef,
    chalkId: String,
    pulse: Float,
    alpha: Float,
    tipGapOverride: Float? = null
) {
    val cb = Offset(t.wx(anchorX), t.wy(anchorY))
    val deg = (aimAngle * 180.0 / PI).toFloat()

    val clampedPower = power.coerceIn(0f, 1f)
    val tipGap = tipGapOverride ?: ((Table.R + 0.95f + clampedPower * 14.5f) * t.scale)
    val cueLen = 54f * t.scale

    val tipLen = 0.60f * t.scale
    val ferruleLen = 1.45f * t.scale
    val shaftEnd = cueLen * 0.48f
    val jointEnd = cueLen * 0.515f
    val wrapStart = cueLen * 0.66f
    val wrapEnd = cueLen * 0.86f
    val bumperStart = cueLen * 0.965f

    val rTip = 0.34f * t.scale
    val rButt = 0.78f * t.scale

    fun radiusAt(distFromTip: Float): Float {
        val frac = (distFromTip / cueLen).coerceIn(0f, 1f)
        return rTip + (rButt - rTip) * frac
    }

    val shaftColor = Color(cue.shaftColor)
    val buttColor = Color(cue.buttColor)
    val accentColor = Color(cue.accentColor)

    rotate(degrees = deg, pivot = cb) {
        val x0 = cb.x - tipGap

        // Helper to draw a tapered cue segment from d0..d1 (distance behind tip)
        fun drawSegment(d0: Float, d1: Float, color: Color, shadowOnly: Boolean = false) {
            val sx0 = x0 - d0
            val sx1 = x0 - d1
            val r0 = radiusAt(d0)
            val r1 = radiusAt(d1)
            val yOff = if (shadowOnly) 0.48f * t.scale else 0f
            val path = Path().apply {
                moveTo(sx0, cb.y + yOff - r0)
                lineTo(sx1, cb.y + yOff - r1)
                lineTo(sx1, cb.y + yOff + r1)
                lineTo(sx0, cb.y + yOff + r0)
                close()
            }
            if (shadowOnly) {
                drawPath(path = path, color = Color.Black.copy(alpha = 0.32f * alpha))
            } else {
                drawPath(
                    path = path,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            color.lighten(0.36f).copy(alpha = alpha),
                            color.copy(alpha = alpha),
                            color.darken(0.45f).copy(alpha = alpha)
                        ),
                        startY = cb.y - r1,
                        endY = cb.y + r1
                    )
                )
            }
        }

        // 1. Cue drop shadow
        drawSegment(0f, cueLen, Color.Black, shadowOnly = true)

        // 2. Equipped chalk tip
        val tipChalk = chalkColor(chalkId)
        val tipCenter = Offset(x0 - tipLen * 0.5f, cb.y)
        drawCircle(
            color = tipChalk.darken(0.88f).copy(alpha = alpha),
            radius = rTip * 1.02f,
            center = Offset(x0 - tipLen * 0.2f, cb.y)
        )
        drawSegment(0f, tipLen, tipChalk)

        // 3. White ferrule
        drawSegment(tipLen, tipLen + ferruleLen, Color(0xFFF4F1E8))

        // 4. Tapered wooden/carbon shaft
        drawSegment(tipLen + ferruleLen, shaftEnd, shaftColor)

        // 5. Metallic joint collar with accent ring
        drawSegment(shaftEnd, jointEnd, accentColor)
        drawSegment(shaftEnd, shaftEnd + 0.3f * t.scale, Color(0xFF1A1C22))
        drawSegment(jointEnd - 0.3f * t.scale, jointEnd, Color(0xFF1A1C22))

        // 6. Forearm (buttColor) with decorative accent inlay point
        drawSegment(jointEnd, wrapStart, buttColor)
        val inlayStart = jointEnd + 1.2f * t.scale
        val inlayEnd = wrapStart - 1.2f * t.scale
        val inlayPath = Path().apply {
            val rIn1 = radiusAt(inlayEnd) * 0.45f
            moveTo(x0 - inlayStart, cb.y)
            lineTo(x0 - inlayEnd, cb.y - rIn1)
            lineTo(x0 - inlayEnd, cb.y + rIn1)
            close()
        }
        drawPath(
            path = inlayPath,
            brush = Brush.horizontalGradient(
                colors = listOf(accentColor.lighten(0.3f).copy(alpha = alpha), accentColor.copy(alpha = alpha)),
                startX = x0 - inlayEnd,
                endX = x0 - inlayStart
            )
        )

        // 7. Textured dark grip wrap
        drawSegment(wrapStart, wrapEnd, buttColor.darken(0.38f))
        drawSegment(wrapStart, wrapStart + 0.4f * t.scale, accentColor)
        drawSegment(wrapEnd - 0.4f * t.scale, wrapEnd, accentColor)

        // 8. Butt sleeve & rubber bumper
        drawSegment(wrapEnd, bumperStart, buttColor)
        drawSegment(bumperStart, cueLen, Color(0xFF181A20))
        drawCircle(
            color = Color(0xFF181A20).copy(alpha = alpha),
            radius = rButt,
            center = Offset(x0 - cueLen, cb.y)
        )

        // 9. Power glow at tip when power > 0.7
        if (clampedPower > 0.7f) {
            val intensity = ((clampedPower - 0.7f) / 0.3f).coerceIn(0f, 1f)
            val glowMult = if (pulling) 1.0f else 0.7f
            val glowR = (1.8f + 1.1f * intensity + 0.35f * pulse) * t.scale
            val glowColor = accentColor.lighten(0.35f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.85f * intensity * glowMult),
                        glowColor.copy(alpha = 0.62f * intensity * glowMult),
                        Color.Transparent
                    ),
                    center = tipCenter,
                    radius = glowR
                ),
                radius = glowR,
                center = tipCenter
            )
        }
    }
}

private fun DrawScope.drawBallInHandZone(
    t: TableTransform,
    isBreakShot: Boolean,
    pulse: Float
) {
    val minX = Table.R
    val maxX = if (isBreakShot) Table.HEAD_X else Table.LENGTH - Table.R
    val minY = Table.R
    val maxY = Table.WIDTH - Table.R

    val left = t.wx(minX)
    val top = t.wy(minY)
    val width = (maxX - minX) * t.scale
    val height = (maxY - minY) * t.scale
    val zoneColor = Color(0xFF38F2D6)

    drawRoundRect(
        color = zoneColor.copy(alpha = 0.06f + 0.05f * pulse),
        topLeft = Offset(left, top),
        size = Size(width, height),
        cornerRadius = CornerRadius(1.2f * t.scale)
    )

    drawRoundRect(
        color = zoneColor.copy(alpha = 0.42f + 0.28f * pulse),
        topLeft = Offset(left, top),
        size = Size(width, height),
        cornerRadius = CornerRadius(1.2f * t.scale),
        style = Stroke(
            width = (0.18f * t.scale).coerceAtLeast(1.5f),
            pathEffect = PathEffect.dashPathEffect(
                floatArrayOf((1.2f * t.scale).coerceAtLeast(8f), (0.8f * t.scale).coerceAtLeast(6f))
            )
        )
    )
}

private fun DrawScope.drawBallInHandRing(
    t: TableTransform,
    cueBall: Ball,
    pulse: Float
) {
    val center = Offset(t.wx(cueBall.x), t.wy(cueBall.y))
    val baseR = Table.R * t.scale
    val ringColor = Color(0xFF38F2D6)

    // Breathing outer halo
    val outerR = baseR * (1.45f + 0.35f * pulse)
    drawCircle(
        color = ringColor.copy(alpha = 0.14f + 0.12f * (1f - pulse)),
        radius = outerR,
        center = center
    )
    drawCircle(
        color = ringColor.copy(alpha = 0.72f + 0.24f * pulse),
        radius = outerR,
        center = center,
        style = Stroke(width = (0.20f * t.scale).coerceAtLeast(1.8f))
    )

    // 4 directional drag chevrons (N, S, E, W)
    val arrowDist = outerR + 0.55f * t.scale
    val arrowSize = 0.55f * t.scale
    val arrowStroke = Stroke(
        width = (0.18f * t.scale).coerceAtLeast(1.6f),
        cap = StrokeCap.Round,
        join = StrokeJoin.Round
    )
    val arrowAlpha = 0.65f + 0.30f * pulse

    for (dir in 0 until 4) {
        rotate(degrees = dir * 90f, pivot = center) {
            val tipY = center.y - arrowDist - arrowSize
            val path = Path().apply {
                moveTo(center.x - arrowSize * 0.65f, tipY + arrowSize * 0.65f)
                lineTo(center.x, tipY)
                lineTo(center.x + arrowSize * 0.65f, tipY + arrowSize * 0.65f)
            }
            drawPath(path = path, color = ringColor.copy(alpha = arrowAlpha), style = arrowStroke)
        }
    }
}

private fun DrawScope.drawParticles(t: TableTransform, particles: List<Particle>) {
    for (p in particles) {
        val alpha = p.life.coerceIn(0f, 1f)
        if (alpha <= 0.01f) continue

        val center = Offset(t.wx(p.x), t.wy(p.y))
        val rPx = (p.radius * t.scale * (0.45f + 0.55f * alpha)).coerceAtLeast(1.4f)
        val pColor = Color(p.color)

        // Outer soft glow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    pColor.copy(alpha = alpha * 0.52f),
                    pColor.copy(alpha = alpha * 0.14f),
                    Color.Transparent
                ),
                center = center,
                radius = rPx * 2.5f
            ),
            radius = rPx * 2.5f,
            center = center
        )

        // Bright hot core
        drawCircle(
            color = Color.White.copy(alpha = alpha * 0.88f),
            radius = rPx * 0.65f,
            center = center
        )
    }
}

private fun DrawScope.drawCueImpactFlash(
    t: TableTransform,
    strikeX: Float,
    strikeY: Float,
    strikeAngle: Float,
    cueStrikeAnim: Float
) {
    val intensity = ((cueStrikeAnim - 0.65f) / 0.35f).coerceIn(0f, 1f)
    if (intensity <= 0.01f) return

    val center = Offset(t.wx(strikeX), t.wy(strikeY))
    val flashR = (1.5f + 1.6f * (1f - intensity)) * t.scale
    val deg = (strikeAngle * 180.0 / PI).toFloat()

    // Soft warm white/gold radial burst at the impact point
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.92f * intensity),
                Color(0xFFFFD86B).copy(alpha = 0.62f * intensity),
                Color(0xFFFFB300).copy(alpha = 0.18f * intensity),
                Color.Transparent
            ),
            center = center,
            radius = flashR
        ),
        radius = flashR,
        center = center
    )

    // Crisp directional impact flare aligned with the cue strike
    rotate(degrees = deg, pivot = center) {
        val flareHalf = flashR * 0.95f
        val flareStroke = (0.20f * t.scale).coerceAtLeast(1.6f)
        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    Color.White.copy(alpha = 0.85f * intensity),
                    Color(0xFFFFE082).copy(alpha = 0.65f * intensity),
                    Color.Transparent
                ),
                startX = center.x - flareHalf,
                endX = center.x + flareHalf
            ),
            start = Offset(center.x - flareHalf, center.y),
            end = Offset(center.x + flareHalf, center.y),
            strokeWidth = flareStroke,
            cap = StrokeCap.Round
        )
        val crossHalf = flashR * 0.55f
        drawLine(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.Transparent,
                    Color.White.copy(alpha = 0.78f * intensity),
                    Color.Transparent
                ),
                startY = center.y - crossHalf,
                endY = center.y + crossHalf
            ),
            start = Offset(center.x, center.y - crossHalf),
            end = Offset(center.x, center.y + crossHalf),
            strokeWidth = (flareStroke * 0.8f).coerceAtLeast(1.2f),
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawImpactRipples(t: TableTransform, ripples: List<ImpactRipple>) {
    val ringStrokeWidth = 2.2f.dp.toPx()
    val glowStrokeWidth = 5.2f.dp.toPx()
    for (ripple in ripples) {
        val alpha = ripple.alpha.coerceIn(0f, 1f)
        val rPx = ripple.radius * t.scale
        if (alpha <= 0.01f || rPx <= 0.5f) continue

        val center = Offset(t.wx(ripple.x), t.wy(ripple.y))
        val ringColor = Color(ripple.color)

        // Subtle outer glow halo around the shockwave ring
        drawCircle(
            color = ringColor.copy(alpha = alpha * 0.28f),
            radius = rPx,
            center = center,
            style = Stroke(width = glowStrokeWidth)
        )

        // Crisp expanding glowing ring on the felt
        drawCircle(
            color = ringColor.copy(alpha = alpha),
            radius = rPx,
            center = center,
            style = Stroke(width = ringStrokeWidth)
        )
    }
}
