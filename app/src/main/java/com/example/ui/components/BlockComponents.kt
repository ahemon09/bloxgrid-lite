package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BloxColors
import com.example.ui.theme.OutfitFontFamily
import kotlin.random.Random

@Composable
fun BlockCellVisual(
    colorIndex: Int?,
    modifier: Modifier = Modifier,
    isGhostValid: Boolean = false,
    isGhostClear: Boolean = false,
    isPopping: Boolean = false,
    isClearing: Boolean = false,
    cornerFraction: Float = 0.20f
) {
    val scaleAnim = remember { Animatable(1f) }
    val alphaAnim = remember { Animatable(1f) }

    LaunchedEffect(isPopping) {
        if (isPopping) {
            scaleAnim.snapTo(0.45f)
            scaleAnim.animateTo(1.12f, tween(100, easing = FastOutSlowInEasing))
            scaleAnim.animateTo(1f, tween(80))
        } else if (!isClearing) {
            scaleAnim.snapTo(1f)
        }
    }

    LaunchedEffect(isClearing) {
        if (isClearing) {
            alphaAnim.snapTo(1f)
            scaleAnim.snapTo(1.06f)
            scaleAnim.animateTo(0f, tween(280, easing = FastOutSlowInEasing))
        } else {
            alphaAnim.snapTo(1f)
            if (!isPopping) scaleAnim.snapTo(1f)
        }
    }

    val effectiveAlpha = when {
        isClearing -> (1f - (1f - scaleAnim.value) * 0.7f).coerceIn(0f, 1f)
        isGhostValid && colorIndex != null -> 0.52f
        else -> 1f
    }

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scaleAnim.value
                scaleY = scaleAnim.value
                alpha = effectiveAlpha
            }
            .drawWithContent {
                val r = minOf(size.width, size.height) * cornerFraction
                if (colorIndex == null) {
                    drawRoundRect(
                        color = BloxColors.EmptyCell,
                        cornerRadius = CornerRadius(r, r)
                    )
                } else {
                    val (light, dark) = BloxColors.BlockGradients[
                        colorIndex.coerceIn(0, BloxColors.BlockGradients.lastIndex)
                    ]
                    drawRoundRect(
                        brush = Brush.linearGradient(
                            colors = listOf(light, dark),
                            start = Offset.Zero,
                            end = Offset(size.width, size.height)
                        ),
                        cornerRadius = CornerRadius(r, r)
                    )
                    // Top inner highlight
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.36f),
                                Color.Transparent
                            ),
                            startY = 0f,
                            endY = size.height * 0.32f
                        ),
                        cornerRadius = CornerRadius(r, r)
                    )
                    // Bottom inner shadow
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.28f)
                            ),
                            startY = size.height * 0.68f,
                            endY = size.height
                        ),
                        cornerRadius = CornerRadius(r, r)
                    )
                }

                if (isGhostValid) {
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.55f),
                        cornerRadius = CornerRadius(r, r),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx())
                    )
                }
                if (isGhostClear) {
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.22f),
                        cornerRadius = CornerRadius(r, r)
                    )
                    drawRoundRect(
                        color = Color.White,
                        cornerRadius = CornerRadius(r, r),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.5.dp.toPx())
                    )
                }
                if (isClearing) {
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.45f),
                        cornerRadius = CornerRadius(r, r)
                    )
                }
            }
    )
}

enum class BloxButtonStyle { PRIMARY, GREEN, GHOST }

@Composable
fun BloxButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: BloxButtonStyle = BloxButtonStyle.PRIMARY,
    content: @Composable RowScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(stiffness = 700f),
        label = "btnScale"
    )
    val shape = RoundedCornerShape(16.dp)
    val bgBrush = when (style) {
        BloxButtonStyle.PRIMARY -> Brush.linearGradient(
            listOf(BloxColors.AccentLight, BloxColors.AccentDark)
        )
        BloxButtonStyle.GREEN -> Brush.linearGradient(
            listOf(BloxColors.GreenLight, BloxColors.GreenDark)
        )
        BloxButtonStyle.GHOST -> Brush.linearGradient(
            listOf(Color.White.copy(alpha = 0.07f), Color.White.copy(alpha = 0.05f))
        )
    }
    val borderColor = if (style == BloxButtonStyle.GHOST) {
        Color.White.copy(alpha = 0.14f)
    } else {
        Color.White.copy(alpha = 0.24f)
    }
    val shadowColor = when (style) {
        BloxButtonStyle.PRIMARY -> BloxColors.Accent.copy(alpha = 0.45f)
        BloxButtonStyle.GREEN -> BloxColors.GreenLight.copy(alpha = 0.35f)
        BloxButtonStyle.GHOST -> Color.Transparent
    }
    val verticalPadding = if (style == BloxButtonStyle.GHOST) 13.dp else 16.dp

    Row(
        modifier = modifier
            .widthIn(max = 340.dp)
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(
                if (style != BloxButtonStyle.GHOST) {
                    Modifier.shadow(
                        elevation = 10.dp,
                        shape = shape,
                        ambientColor = shadowColor,
                        spotColor = shadowColor
                    )
                } else {
                    Modifier
                }
            )
            .clip(shape)
            .background(bgBrush)
            .border(1.dp, borderColor, shape)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 20.dp, vertical = verticalPadding),
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

@Composable
fun BloxIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(stiffness = 700f),
        label = "iconBtnScale"
    )
    val shape = RoundedCornerShape(12.dp)

    Box(
        modifier = modifier
            .size(48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(bounded = false, radius = 24.dp),
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(shape)
                .background(Color.White.copy(alpha = 0.08f))
                .border(1.dp, Color.White.copy(alpha = 0.13f), shape),
            contentAlignment = Alignment.Center,
            content = content
        )
    }
}

private data class ConfettiParticle(
    val xFraction: Float,
    val color: Color,
    val delayFraction: Float,
    val speedFactor: Float,
    val initialRotation: Float,
    val rotationSpeed: Float
)

@Composable
fun ConfettiOverlay(
    burstId: Long,
    count: Int,
    modifier: Modifier = Modifier
) {
    if (burstId == 0L || count <= 0) return

    var activeParticles by remember { mutableStateOf<List<ConfettiParticle>>(emptyList()) }
    val progress = remember { Animatable(0f) }

    LaunchedEffect(burstId) {
        val rnd = Random(burstId)
        val palette = BloxColors.BlockGradients.map { it.first }
        activeParticles = List(count) { idx ->
            ConfettiParticle(
                xFraction = rnd.nextFloat(),
                color = palette[idx % palette.size],
                delayFraction = rnd.nextFloat() * 0.15f,
                speedFactor = 0.7f + rnd.nextFloat() * 0.6f,
                initialRotation = rnd.nextFloat() * 360f,
                rotationSpeed = 360f + rnd.nextFloat() * 480f
            )
        }
        progress.snapTo(0f)
        progress.animateTo(1f, tween(durationMillis = 2600, easing = LinearEasing))
        activeParticles = emptyList()
    }

    if (activeParticles.isNotEmpty()) {
        Canvas(modifier = modifier.fillMaxSize()) {
            val tGlobal = progress.value
            val w = 9.dp.toPx()
            val h = 14.dp.toPx()
            for (p in activeParticles) {
                val localT = ((tGlobal - p.delayFraction) / (1f - p.delayFraction)).coerceIn(0f, 1f)
                if (localT > 0f) {
                    val x = p.xFraction * size.width
                    val y = -h + localT * p.speedFactor * (size.height + h * 4)
                    if (y <= size.height + h) {
                        val rot = p.initialRotation + localT * p.rotationSpeed
                        rotate(degrees = rot, pivot = Offset(x + w / 2f, y + h / 2f)) {
                            drawRoundRect(
                                color = p.color.copy(alpha = (1f - localT * 0.35f).coerceIn(0f, 1f)),
                                topLeft = Offset(x, y),
                                size = Size(w, h),
                                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ToastPill(
    message: String?,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(bottom = 26.dp, start = 20.dp, end = 20.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        AnimatedVisibility(
            visible = message != null,
            enter = fadeIn(tween(200)) + slideInVertically(tween(220)) { it / 2 },
            exit = fadeOut(tween(200)) + slideOutVertically(tween(200)) { it / 2 }
        ) {
            Surface(
                color = BloxColors.ToastBg,
                shape = RoundedCornerShape(99.dp),
                shadowElevation = 12.dp
            ) {
                Text(
                    text = message.orEmpty(),
                    color = Color.White,
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 11.dp)
                )
            }
        }
    }
}
