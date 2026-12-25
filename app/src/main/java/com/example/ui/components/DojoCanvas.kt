package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.sp
import com.example.game.BladeStyle
import com.example.game.DojoSprites
import com.example.game.FruitKind
import com.example.game.GameUiState
import com.example.game.SlicedHalf
import com.example.ui.theme.DojoWalnutDeep
import com.example.ui.theme.OutfitFontFamily
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun DojoCanvas(
    state: GameUiState,
    sprites: DojoSprites?,
    bladeStyle: BladeStyle,
    onCanvasSizeChanged: (Float, Float) -> Unit,
    onSwipeStart: (Offset) -> Unit,
    onSwipeMove: (Offset) -> Unit,
    onSwipeEnd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val textMeasurer = rememberTextMeasurer()
    val shakeRng = remember { Random(7) }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { size ->
                onCanvasSizeChanged(size.width.toFloat(), size.height.toFloat())
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    onSwipeStart(down.position)
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                        if (change == null || !change.pressed) {
                            onSwipeEnd()
                            break
                        }
                        if (change.position != change.previousPosition) {
                            onSwipeMove(change.position)
                        }
                    }
                }
            },
    ) {
        val shakeX = if (state.screenShake > 0.5f) {
            (shakeRng.nextFloat() - 0.5f) * state.screenShake * 1.6f
        } else 0f
        val shakeY = if (state.screenShake > 0.5f) {
            (shakeRng.nextFloat() - 0.5f) * state.screenShake * 1.6f
        } else 0f

        translate(left = shakeX, top = shakeY) {
            // 1. Realistic wooden dojo backdrop
            drawBackdrop(sprites)

            // 2. Fading wall juice splatters
            for (splat in state.splatters) {
                val alpha = (splat.life / splat.maxLife).coerceIn(0f, 1f) * 0.42f
                drawCircle(
                    color = splat.color.copy(alpha = alpha),
                    radius = splat.radius * 0.52f,
                    center = Offset(splat.x, splat.y),
                )
                for (drop in splat.dropletOffsets) {
                    drawCircle(
                        color = splat.color.copy(alpha = alpha * 0.85f),
                        radius = splat.radius * 0.14f,
                        center = Offset(splat.x + drop.x, splat.y + drop.y),
                    )
                }
            }

            if (sprites != null) {
                // 3. Sliced halves with realistic exposed inner flesh cross-section
                for (half in state.slicedHalves) {
                    val bmp = sprites.fruits[half.fruitKind] ?: continue
                    drawSlicedHalf(half, bmp)
                }

                // 4. Whole active fruits & bombs
                for (target in state.activeTargets) {
                    val bmp = if (target.isBomb) {
                        sprites.bomb
                    } else {
                        sprites.fruits[target.fruitKind] ?: continue
                    }
                    val drawSize = (target.radius * 2.15f).roundToInt().coerceAtLeast(16)
                    val topLeft = IntOffset(
                        x = (target.x - drawSize / 2f).roundToInt(),
                        y = (target.y - drawSize / 2f).roundToInt(),
                    )

                    // Projected soft drop shadow onto wooden wall
                    rotate(degrees = target.rotationDeg, pivot = Offset(target.x + 14f, target.y + 22f)) {
                        drawImage(
                            image = bmp,
                            dstOffset = IntOffset(topLeft.x + 14, topLeft.y + 22),
                            dstSize = IntSize(drawSize, drawSize),
                            alpha = 0.34f,
                            colorFilter = ColorFilter.tint(Color.Black, BlendMode.SrcIn),
                        )
                    }

                    // Golden apple warm halo
                    if (!target.isBomb && target.fruitKind == FruitKind.GOLDEN_APPLE) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color(0x88FFD859),
                                    Color(0x22FFAA00),
                                    Color.Transparent,
                                ),
                                center = Offset(target.x, target.y),
                                radius = target.radius * 1.6f,
                            ),
                            radius = target.radius * 1.6f,
                            center = Offset(target.x, target.y),
                        )
                    }

                    // Bomb fuse tip glow
                    if (target.isBomb) {
                        val rad = Math.toRadians(target.rotationDeg.toDouble()).toFloat()
                        val lx = target.radius * 0.08f
                        val ly = -target.radius * 0.98f
                        val tipX = target.x + lx * cos(rad) - ly * sin(rad)
                        val tipY = target.y + lx * sin(rad) + ly * cos(rad)
                        val pulse = 0.75f + 0.25f * sin(target.fusePhase * 22f)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color(0xCCFFE594),
                                    Color(0x66FF6E1A),
                                    Color.Transparent,
                                ),
                                center = Offset(tipX, tipY),
                                radius = target.radius * 0.42f * pulse,
                            ),
                            radius = target.radius * 0.42f * pulse,
                            center = Offset(tipX, tipY),
                        )
                    }

                    // Crisp photorealistic sprite
                    rotate(degrees = target.rotationDeg, pivot = Offset(target.x, target.y)) {
                        drawImage(
                            image = bmp,
                            dstOffset = topLeft,
                            dstSize = IntSize(drawSize, drawSize),
                            colorFilter = if (!target.isBomb && target.fruitKind == FruitKind.GOLDEN_APPLE) {
                                ColorFilter.tint(Color(0xFFFFD866), BlendMode.Modulate)
                            } else {
                                null
                            },
                        )
                    }
                }
            }

            // 5. Juice droplets & live bomb fuse sparks
            for (p in state.particles) {
                val frac = (p.life / p.maxLife).coerceIn(0f, 1f)
                if (p.isSpark) {
                    drawCircle(
                        color = p.color.copy(alpha = frac),
                        radius = p.radius * (0.6f + 0.5f * frac),
                        center = Offset(p.x, p.y),
                    )
                } else {
                    drawCircle(
                        color = p.color.copy(alpha = frac * 0.92f),
                        radius = p.radius * (0.5f + 0.5f * frac),
                        center = Offset(p.x, p.y),
                    )
                    // Tiny specular highlight for realistic wet droplet sheen
                    drawCircle(
                        color = Color.White.copy(alpha = frac * 0.55f),
                        radius = p.radius * 0.28f,
                        center = Offset(p.x - p.radius * 0.22f, p.y - p.radius * 0.22f),
                    )
                }
            }

            // 6. Katana blade slash ribbon
            drawBladeTrail(state.bladeTrail, bladeStyle)

            // 7. Combo / Critical floating callouts
            for (callout in state.callouts) {
                drawFloatingCallout(
                    textMeasurer = textMeasurer,
                    text = callout.text,
                    subText = callout.subText,
                    x = callout.x,
                    y = callout.y,
                    color = callout.color,
                    alpha = (callout.life / callout.maxLife).coerceIn(0f, 1f),
                )
            }

            // 8. Bomb explosion shockwave flash
            if (state.explosionAlpha > 0.01f) {
                val radius = max(size.width, size.height) * (1.25f - state.explosionAlpha * 0.5f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = state.explosionAlpha),
                            Color(0xFFFFA834).copy(alpha = state.explosionAlpha * 0.85f),
                            Color(0xFFE8453C).copy(alpha = state.explosionAlpha * 0.4f),
                            Color.Transparent,
                        ),
                        center = state.explosionOrigin,
                        radius = radius.coerceAtLeast(10f),
                    ),
                    radius = radius.coerceAtLeast(10f),
                    center = state.explosionOrigin,
                )
            }
        }
    }
}

private fun DrawScope.drawBackdrop(sprites: DojoSprites?) {
    drawRect(color = DojoWalnutDeep)
    if (sprites != null) {
        val img = sprites.dojoBackdrop
        val scale = max(size.width / img.width.toFloat(), size.height / img.height.toFloat())
        val dw = (img.width * scale).roundToInt()
        val dh = (img.height * scale).roundToInt()
        val ox = ((size.width - dw) / 2f).roundToInt()
        val oy = ((size.height - dh) / 2f).roundToInt()
        drawImage(
            image = img,
            dstOffset = IntOffset(ox, oy),
            dstSize = IntSize(dw, dh),
        )
    }
    // Subtle warm dojo lantern vignette
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.Transparent,
                Color(0x4D0C0704),
                Color(0x99080402),
            ),
            center = Offset(size.width * 0.5f, size.height * 0.42f),
            radius = max(size.width, size.height) * 0.78f,
        ),
    )
}

private fun DrawScope.drawSlicedHalf(
    half: SlicedHalf,
    bmp: androidx.compose.ui.graphics.ImageBitmap,
) {
    val drawSize = (half.radius * 2.15f).roundToInt().coerceAtLeast(16)
    val sliceDeg = Math.toDegrees(half.sliceAngleRad.toDouble()).toFloat()
    val halfExtent = half.radius * 1.45f

    rotate(degrees = sliceDeg, pivot = Offset(half.x, half.y)) {
        val top = if (half.isTopHalf) half.y - halfExtent else half.y
        val bottom = if (half.isTopHalf) half.y else half.y + halfExtent
        clipRect(
            left = half.x - halfExtent,
            top = top,
            right = half.x + halfExtent,
            bottom = bottom,
        ) {
            // Undo sliceDeg so sprite keeps its own spinning orientation inside the clip
            rotate(degrees = half.spriteRotationDeg - sliceDeg, pivot = Offset(half.x, half.y)) {
                drawImage(
                    image = bmp,
                    dstOffset = IntOffset(
                        (half.x - drawSize / 2f).roundToInt(),
                        (half.y - drawSize / 2f).roundToInt(),
                    ),
                    dstSize = IntSize(drawSize, drawSize),
                    colorFilter = if (half.fruitKind == FruitKind.GOLDEN_APPLE) {
                        ColorFilter.tint(Color(0xFFFFD866), BlendMode.Modulate)
                    } else null,
                )
            }
        }

        // Exposed juicy inner-flesh cross-section along the cut seam
        val fleshWidth = half.radius * 1.56f
        val fleshHeight = half.radius * 0.30f
        val seamOffsetY = if (half.isTopHalf) -fleshHeight * 0.25f else fleshHeight * 0.25f
        val ovalTopLeft = Offset(half.x - fleshWidth / 2f, half.y + seamOffsetY - fleshHeight / 2f)
        val ovalSize = Size(fleshWidth, fleshHeight)

        // Outer rind lip
        drawOval(
            color = half.fruitKind.rindColor.copy(alpha = 0.95f),
            topLeft = ovalTopLeft,
            size = ovalSize,
        )
        // Juicy inner flesh
        val inset = half.radius * 0.08f
        drawOval(
            color = half.fruitKind.fleshColor,
            topLeft = Offset(ovalTopLeft.x + inset, ovalTopLeft.y + inset * 0.45f),
            size = Size((ovalSize.width - inset * 2f).coerceAtLeast(2f), (ovalSize.height - inset * 0.9f).coerceAtLeast(2f)),
        )
        // Subtle seeds along cross-section
        for (i in -2..2) {
            if (i == 0 && half.fruitKind != FruitKind.WATERMELON) continue
            val sx = half.x + i * (fleshWidth * 0.14f)
            val sy = half.y + seamOffsetY + (if (i % 2 == 0) 1f else -1f) * fleshHeight * 0.12f
            drawCircle(
                color = half.fruitKind.seedColor,
                radius = (half.radius * 0.036f).coerceAtLeast(2f),
                center = Offset(sx, sy),
            )
        }
    }
}

private fun DrawScope.drawBladeTrail(
    points: List<com.example.game.BladePoint>,
    bladeStyle: BladeStyle,
) {
    if (points.size < 2) return
    val pathOuter = Path()
    val pathInner = Path()

    val leftOuter = mutableListOf<Offset>()
    val rightOuter = mutableListOf<Offset>()
    val leftInner = mutableListOf<Offset>()
    val rightInner = mutableListOf<Offset>()

    for (i in points.indices) {
        val curr = points[i]
        val next = points.getOrNull(i + 1) ?: curr
        val prev = points.getOrNull(i - 1) ?: curr
        val dx = next.x - prev.x
        val dy = next.y - prev.y
        val len = hypot(dx, dy).coerceAtLeast(1f)
        val nx = -dy / len
        val ny = dx / len

        val progress = i.toFloat() / (points.size - 1).coerceAtLeast(1)
        val freshness = (1f - curr.ageSec / 0.16f).coerceIn(0f, 1f)
        val halfWOuter = 20f * progress * freshness
        val halfWInner = 8.5f * progress * freshness

        leftOuter += Offset(curr.x + nx * halfWOuter, curr.y + ny * halfWOuter)
        rightOuter += Offset(curr.x - nx * halfWOuter, curr.y - ny * halfWOuter)
        leftInner += Offset(curr.x + nx * halfWInner, curr.y + ny * halfWInner)
        rightInner += Offset(curr.x - nx * halfWInner, curr.y - ny * halfWInner)
    }

    if (leftOuter.isNotEmpty()) {
        pathOuter.moveTo(leftOuter.first().x, leftOuter.first().y)
        for (p in leftOuter) pathOuter.lineTo(p.x, p.y)
        for (p in rightOuter.asReversed()) pathOuter.lineTo(p.x, p.y)
        pathOuter.close()
        drawPath(pathOuter, color = bladeStyle.glowColor.copy(alpha = 0.55f))

        pathInner.moveTo(leftInner.first().x, leftInner.first().y)
        for (p in leftInner) pathInner.lineTo(p.x, p.y)
        for (p in rightInner.asReversed()) pathInner.lineTo(p.x, p.y)
        pathInner.close()
        drawPath(pathInner, color = bladeStyle.coreColor.copy(alpha = 0.96f))
    }

    // Extra tip spark
    val tip = points.last()
    val tipFresh = (1f - tip.ageSec / 0.16f).coerceIn(0f, 1f)
    if (tipFresh > 0.2f) {
        drawCircle(
            color = bladeStyle.coreColor.copy(alpha = tipFresh),
            radius = 7f * tipFresh,
            center = Offset(tip.x, tip.y),
        )
    }
}

private fun DrawScope.drawFloatingCallout(
    textMeasurer: TextMeasurer,
    text: String,
    subText: String?,
    x: Float,
    y: Float,
    color: Color,
    alpha: Float,
) {
    val mainStyle = TextStyle(
        fontFamily = OutfitFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 24.sp,
        color = color.copy(alpha = alpha),
    )
    val shadowStyle = mainStyle.copy(color = Color.Black.copy(alpha = alpha * 0.75f))
    val layout = textMeasurer.measure(text, mainStyle)
    val tx = (x - layout.size.width / 2f).coerceIn(16f, (size.width - layout.size.width - 16f).coerceAtLeast(16f))
    val ty = y - layout.size.height / 2f

    drawText(
        textMeasurer = textMeasurer,
        text = text,
        topLeft = Offset(tx + 2.5f, ty + 3.5f),
        style = shadowStyle,
    )
    drawText(
        textMeasurer = textMeasurer,
        text = text,
        topLeft = Offset(tx, ty),
        style = mainStyle,
    )

    if (!subText.isNullOrBlank()) {
        val subStyle = TextStyle(
            fontFamily = OutfitFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            color = Color.White.copy(alpha = alpha),
        )
        val subLayout = textMeasurer.measure(subText, subStyle)
        val sx = (x - subLayout.size.width / 2f).coerceIn(16f, (size.width - subLayout.size.width - 16f).coerceAtLeast(16f))
        val sy = ty + layout.size.height + 2f
        drawText(
            textMeasurer = textMeasurer,
            text = subText,
            topLeft = Offset(sx + 2f, sy + 2f),
            style = subStyle.copy(color = Color.Black.copy(alpha = alpha * 0.7f)),
        )
        drawText(
            textMeasurer = textMeasurer,
            text = subText,
            topLeft = Offset(sx, sy),
            style = subStyle,
        )
    }
}
