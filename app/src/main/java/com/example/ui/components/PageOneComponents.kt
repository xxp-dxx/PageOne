package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.data.model.AppTheme
import com.example.ui.theme.DustyLilacTile
import com.example.ui.theme.DustyOchreTile
import com.example.ui.theme.DustyRoseTile
import com.example.ui.theme.DustySageTile
import com.example.ui.theme.DustyTerracottaTile
import com.example.ui.theme.LocalDriftAccessibility
import com.example.ui.theme.colorSchemeFor
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/**
 * Disciplined editorial container using layering and contrast rather than noisy shadows.
 * Default outer corner radius aligns to the 28dp / 20dp concentric scale, with tactile spring press.
 */
@Composable
fun PageOneCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 28.dp,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    borderColor: Color? = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val border = borderColor?.let { BorderStroke(1.dp, it) }
    val reducedMotion = LocalDriftAccessibility.current.reducedMotion
    val haptics = LocalHapticFeedback.current

    if (onClick != null) {
        val interactionSource = remember { MutableInteractionSource() }
        val pressed by interactionSource.collectIsPressedAsState()
        val pressScale by animateFloatAsState(
            targetValue = if (pressed && !reducedMotion) 0.975f else 1f,
            animationSpec = if (reducedMotion) {
                tween(1)
            } else {
                spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            },
            label = "card_press"
        )
        Surface(
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
            interactionSource = interactionSource,
            shape = shape,
            color = containerColor,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = border,
            modifier = modifier.scale(pressScale)
        ) {
            Box(content = content)
        }
    } else {
        Surface(
            shape = shape,
            color = containerColor,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = border,
            modifier = modifier
        ) {
            Box(content = content)
        }
    }
}

/**
 * Full-pill primary action button with tactile spring squish and haptic response.
 */
@Composable
fun PageOnePillButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    outlinedAccent: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(horizontal = 22.dp, vertical = 14.dp),
    content: @Composable () -> Unit
) {
    val reducedMotion = LocalDriftAccessibility.current.reducedMotion
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled && !reducedMotion) 0.945f else 1f,
        animationSpec = if (reducedMotion) {
            tween(1)
        } else {
            spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
            )
        },
        label = "pill_press"
    )

    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val bgColor = when {
        !enabled -> MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.55f)
        outlinedAccent -> MaterialTheme.colorScheme.surfaceContainerLow
        else -> primary
    }
    val fgColor = when {
        !enabled -> MaterialTheme.colorScheme.onSurfaceVariant
        outlinedAccent -> MaterialTheme.colorScheme.onSurface
        else -> MaterialTheme.colorScheme.onPrimary
    }
    val borderStroke = if (outlinedAccent && enabled) {
        BorderStroke(
            width = 1.5.dp,
            brush = Brush.horizontalGradient(listOf(primary, secondary))
        )
    } else if (outlinedAccent) {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    } else null

    Surface(
        onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        enabled = enabled && !isLoading,
        interactionSource = interactionSource,
        shape = CircleShape,
        color = bgColor,
        contentColor = fgColor,
        border = borderStroke,
        modifier = modifier
            .heightIn(min = 52.dp)
            .scale(scale)
    ) {
        Row(
            modifier = Modifier.padding(contentPadding),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = fgColor,
                    strokeWidth = 2.dp
                )
            } else {
                content()
            }
        }
    }
}

/**
 * Reusable spring-animated sliding segmented pill selector.
 * Guarantees >= 48dp touch targets and smooth capsule travel between tabs/modes.
 */
@Composable
fun <T> SlidingSegmentedPillBar(
    items: List<T>,
    selectedItem: T,
    labelFor: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    testTagFor: ((T) -> String)? = null,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    indicatorColor: Color = MaterialTheme.colorScheme.primary,
    selectedTextColor: Color = MaterialTheme.colorScheme.onPrimary,
    unselectedTextColor: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    if (items.isEmpty()) return
    val reducedMotion = LocalDriftAccessibility.current.reducedMotion
    val haptics = LocalHapticFeedback.current
    val selectedIndex = items.indexOf(selectedItem).coerceAtLeast(0)

    Surface(
        shape = CircleShape,
        color = containerColor,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = modifier.height(48.dp)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp)
        ) {
            val slotWidth = maxWidth / items.size
            val targetOffset = slotWidth * selectedIndex
            val animatedOffset by animateDpAsState(
                targetValue = targetOffset,
                animationSpec = if (reducedMotion) {
                    tween(120, easing = FastOutSlowInEasing)
                } else {
                    spring(
                        dampingRatio = 0.78f,
                        stiffness = Spring.StiffnessMediumLow
                    )
                },
                label = "segmented_thumb_offset"
            )

            // Sliding spring indicator capsule
            Box(
                modifier = Modifier
                    .offset { IntOffset(animatedOffset.roundToPx(), 0) }
                    .width(slotWidth)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(indicatorColor)
            )

            Row(modifier = Modifier.fillMaxSize()) {
                items.forEach { item ->
                    val isSelected = item == selectedItem
                    val textColor by animateColorAsState(
                        targetValue = if (isSelected) selectedTextColor else unselectedTextColor,
                        animationSpec = tween(180),
                        label = "segmented_text_color"
                    )
                    val tagModifier = testTagFor?.let { Modifier.testTag(it(item)) } ?: Modifier
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .then(tagModifier)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                if (!isSelected) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelect(item)
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = labelFor(item),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = textColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * Pill / soft-rounded input without noisy Material box outline.
 */
@Composable
fun PageOneInputField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    modifier: Modifier = Modifier,
    prefix: String? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 10,
    supportingText: String? = null,
    supportingColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    trailingContent: (@Composable () -> Unit)? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    textColor: Color = MaterialTheme.colorScheme.onSurface
) {
    var focused by remember { mutableStateOf(false) }
    val shape = if (singleLine) RoundedCornerShape(999.dp) else RoundedCornerShape(24.dp)
    val borderColor by animateColorAsState(
        targetValue = if (focused) MaterialTheme.colorScheme.primary else Color.Transparent,
        animationSpec = tween(180),
        label = "input_focus_border"
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (label.isNotBlank()) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 6.dp)
            )
        }

        Surface(
            shape = shape,
            color = containerColor,
            border = if (focused) BorderStroke(1.5.dp, borderColor) else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = if (singleLine) 14.dp else 16.dp),
                verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top
            ) {
                if (!prefix.isNullOrEmpty()) {
                    Text(
                        text = prefix,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(end = 2.dp)
                    )
                }

                Box(modifier = Modifier.weight(1f)) {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            maxLines = if (singleLine) 1 else 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        singleLine = singleLine,
                        minLines = minLines,
                        maxLines = maxLines,
                        keyboardOptions = keyboardOptions,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = textColor),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { focused = it.isFocused }
                    )
                }

                if (trailingContent != null) {
                    Spacer(Modifier.width(8.dp))
                    trailingContent()
                }
            }
        }

        if (!supportingText.isNullOrBlank()) {
            Text(
                text = supportingText,
                style = MaterialTheme.typography.labelSmall,
                color = supportingColor,
                modifier = Modifier.padding(start = 6.dp)
            )
        }
    }
}

/**
 * Minimal geometric circular brand badge for Page One.
 */
@Composable
fun PageOneCrest(
    modifier: Modifier = Modifier
) {
    val badgeBg = MaterialTheme.colorScheme.onBackground
    val cutout = MaterialTheme.colorScheme.background
    val accent = MaterialTheme.colorScheme.primary

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val radius = minOf(w, h) / 2f

        drawCircle(color = badgeBg, radius = radius, center = Offset(w / 2f, h / 2f))

        val pageW = w * 0.44f
        val pageH = h * 0.48f
        val left = (w - pageW) / 2f
        val top = (h - pageH) / 2f
        drawRoundRect(
            color = cutout,
            topLeft = Offset(left, top),
            size = Size(pageW, pageH),
            cornerRadius = CornerRadius(w * 0.08f, w * 0.08f)
        )
        val ribbon = Path().apply {
            moveTo(left + pageW * 0.56f, top)
            lineTo(left + pageW * 0.86f, top)
            lineTo(left + pageW * 0.86f, top + pageH * 0.40f)
            lineTo(left + pageW * 0.71f, top + pageH * 0.28f)
            lineTo(left + pageW * 0.56f, top + pageH * 0.40f)
            close()
        }
        drawPath(path = ribbon, color = accent)
    }
}

/**
 * Signature wavy 2dp hairline accent curve with subtle organic breathing phase.
 */
@Composable
fun WavyHairlineAccent(
    modifier: Modifier = Modifier,
    animate: Boolean = true
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val reducedMotion = LocalDriftAccessibility.current.reducedMotion

    val phase = if (animate && !reducedMotion) {
        val infinite = rememberInfiniteTransition(label = "wavy_hairline")
        val animated by infinite.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 7200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "wavy_hairline_phase"
        )
        animated
    } else {
        0f
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val shiftA = sin(phase) * h * 0.10f
        val shiftB = sin(phase + 1.8f) * h * 0.10f
        val path = Path().apply {
            moveTo(0f, h * 0.28f + shiftA * 0.4f)
            cubicTo(
                w * 0.18f, h * 0.08f + shiftA,
                w * 0.30f, h * 0.90f - shiftB,
                w * 0.50f, h * 0.78f + shiftA * 0.5f
            )
            cubicTo(
                w * 0.72f, h * 0.66f + shiftB,
                w * 0.80f, h * 0.16f - shiftA,
                w, h * 0.18f + shiftB * 0.4f
            )
        }
        drawPath(
            path = path,
            brush = Brush.horizontalGradient(listOf(primary, secondary, primary.copy(alpha = 0.75f))),
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

/**
 * Multi-ribbon animated wavy contour band for special areas
 * (Book detail hero, Algorithm Boost sheet, Creator Studio, Streaks, E2EE empty states).
 */
@Composable
fun AnimatedWavyRibbon(
    modifier: Modifier = Modifier,
    primaryColor: Color = MaterialTheme.colorScheme.primary,
    secondaryColor: Color = MaterialTheme.colorScheme.secondary,
    ribbonCount: Int = 3
) {
    val reducedMotion = LocalDriftAccessibility.current.reducedMotion
    val phase = if (!reducedMotion) {
        val infinite = rememberInfiniteTransition(label = "wavy_ribbon")
        val p by infinite.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 8400, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "wavy_ribbon_phase"
        )
        p
    } else {
        0.7f
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        val steps = 42

        for (layer in 0 until ribbonCount.coerceIn(1, 4)) {
            val layerFraction = layer.toFloat() / ribbonCount.coerceAtLeast(1)
            val baseY = h * (0.28f + layerFraction * 0.44f)
            val amplitude = h * (0.17f - layer * 0.025f)
            val freq = (1.65f + layer * 0.38f) * PI.toFloat()
            val layerPhase = phase * (if (layer % 2 == 0) 1f else -0.8f) + layer * 1.45f

            val path = Path()
            for (i in 0..steps) {
                val t = i.toFloat() / steps
                val x = w * t
                val y = baseY +
                    sin(t * freq + layerPhase) * amplitude +
                    sin(t * freq * 0.55f - layerPhase * 0.7f) * (amplitude * 0.35f)
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }

            val alpha = (0.72f - layer * 0.19f).coerceAtLeast(0.18f)
            val strokeWidth = (2.2f - layer * 0.45f).coerceAtLeast(1.1f).dp.toPx()
            drawPath(
                path = path,
                brush = Brush.horizontalGradient(
                    listOf(
                        primaryColor.copy(alpha = alpha * 0.45f),
                        primaryColor.copy(alpha = alpha),
                        secondaryColor.copy(alpha = alpha),
                        primaryColor.copy(alpha = alpha * 0.35f)
                    )
                ),
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }
    }
}

/**
 * Muted, dusty pastel tonal palette for text-only diary hero tiles & typographic book covers.
 */
fun dustyTileColorForSeed(seed: String, isLightTheme: Boolean): Color {
    val darkShellTiles = listOf(
        DustyTerracottaTile,
        DustyRoseTile,
        DustySageTile,
        DustyOchreTile,
        DustyLilacTile
    )
    val sepiaTiles = listOf(
        Color(0xFFD8B89E),
        Color(0xFFD8B1B8),
        Color(0xFFB5C7BE),
        Color(0xFFDDC894),
        Color(0xFFC5B4CF)
    )
    val palette = if (isLightTheme) sepiaTiles else darkShellTiles
    val index = abs(seed.hashCode()) % palette.size
    return palette[index]
}

/**
 * Multi-contour organic topographic wave surface rendered inside hero cards & book covers.
 */
@Composable
fun OrganicWaveCardOverlay(
    lineColor: Color,
    modifier: Modifier = Modifier,
    animated: Boolean = false
) {
    val reducedMotion = LocalDriftAccessibility.current.reducedMotion
    val phase = if (animated && !reducedMotion) {
        val infinite = rememberInfiniteTransition(label = "topo_wave")
        val p by infinite.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 11000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "topo_wave_phase"
        )
        p
    } else {
        0f
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val drift1 = sin(phase) * h * 0.03f
        val drift2 = sin(phase + 2.1f) * h * 0.03f
        val wave1 = Path().apply {
            moveTo(-w * 0.1f, h * 0.24f + drift1)
            cubicTo(w * 0.22f, h * 0.08f - drift2, w * 0.56f, h * 0.44f + drift1, w * 1.1f, h * 0.20f)
        }
        val wave2 = Path().apply {
            moveTo(-w * 0.08f, h * 0.52f - drift2)
            cubicTo(w * 0.28f, h * 0.36f + drift1, w * 0.62f, h * 0.72f - drift1, w * 1.08f, h * 0.48f)
        }
        val wave3 = Path().apply {
            moveTo(-w * 0.05f, h * 0.78f + drift2)
            cubicTo(w * 0.32f, h * 0.96f - drift1, w * 0.68f, h * 0.58f + drift2, w * 1.05f, h * 0.82f)
        }
        val stroke = Stroke(width = 1.35.dp.toPx(), cap = StrokeCap.Round)
        drawPath(wave1, color = lineColor.copy(alpha = 0.14f), style = stroke)
        drawPath(wave2, color = lineColor.copy(alpha = 0.12f), style = stroke)
        drawPath(wave3, color = lineColor.copy(alpha = 0.10f), style = stroke)
    }
}

/**
 * Distinct wavy-accented badge signaling an active 24-hour algorithm boost.
 */
@Composable
fun BoostBadgePill(
    hoursRemaining: Int,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f),
    contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer
) {
    Surface(
        shape = CircleShape,
        color = containerColor,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Bolt,
                contentDescription = "Algorithm Boost active",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = if (hoursRemaining > 0) "Boosted · ${hoursRemaining}h" else "Boosted",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = contentColor,
                maxLines = 1
            )
        }
    }
}

/**
 * Special wavy-line modal sheet to activate one of the user's 5 free 24-hour algorithm boosts.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BoostActionSheet(
    targetTitle: String,
    targetKindLabel: String,
    freeBoostsRemaining: Int,
    isAlreadyBoosted: Boolean,
    hoursRemaining: Int,
    isBusy: Boolean,
    onConfirmBoost: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 24.dp)
        ) {
            // Special wavy-line ribbon header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp)
            ) {
                AnimatedWavyRibbon(
                    modifier = Modifier.fillMaxSize(),
                    ribbonCount = 3
                )
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "$freeBoostsRemaining of 5 free boosts left",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (isAlreadyBoosted) "Boost Already Active" else "Boost This $targetKindLabel",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Text(
                    text = "\"${targetTitle.ifBlank { "Untitled $targetKindLabel" }}\"",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = if (isAlreadyBoosted) {
                        "This $targetKindLabel is already prioritized at the top of the For You discovery stream for the next ${hoursRemaining}h."
                    } else if (freeBoostsRemaining > 0) {
                        "Spend 1 free boost to give this $targetKindLabel 24 hours of priority placement in Page One's For You feed with a transparent Boosted badge."
                    } else {
                        "You have used all 5 free algorithm boosts included with your account."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Visual 5-dot boost ledger
                Row(
                    modifier = Modifier.padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(5) { idx ->
                        val available = idx < freeBoostsRemaining
                        Box(
                            modifier = Modifier
                                .height(8.dp)
                                .weight(1f)
                                .clip(CircleShape)
                                .background(
                                    if (available) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                )
                        )
                    }
                }

                Spacer(Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PageOnePillButton(
                        onClick = onDismiss,
                        outlinedAccent = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("cancel_boost_button")
                    ) {
                        Text(if (isAlreadyBoosted || freeBoostsRemaining <= 0) "Close" else "Not now")
                    }

                    if (!isAlreadyBoosted && freeBoostsRemaining > 0) {
                        PageOnePillButton(
                            onClick = onConfirmBoost,
                            isLoading = isBusy,
                            modifier = Modifier
                                .weight(1.35f)
                                .testTag("confirm_boost_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Bolt,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Activate 24h Boost")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ThemeSelectorGrid(
    selectedTheme: AppTheme,
    onSelectTheme: (AppTheme) -> Unit,
    modifier: Modifier = Modifier
) {
    val themes = AppTheme.entries
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        themes.chunked(2).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowItems.forEach { theme ->
                    ThemeSwatchCard(
                        theme = theme,
                        selected = theme == selectedTheme,
                        onClick = { onSelectTheme(theme) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
fun ThemeSwatchCard(
    theme: AppTheme,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val previewScheme = colorSchemeFor(theme)
    val haptics = LocalHapticFeedback.current
    val borderColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        animationSpec = tween(200),
        label = "theme_border"
    )

    Surface(
        onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        shape = RoundedCornerShape(20.dp),
        color = previewScheme.surfaceContainerLow,
        border = BorderStroke(if (selected) 2.dp else 1.dp, borderColor),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(previewScheme.background)
                            .border(1.dp, previewScheme.outline, CircleShape)
                    )
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(previewScheme.primary)
                    )
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(previewScheme.onSurface)
                    )
                }
                if (selected) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = "${theme.label} selected",
                        tint = previewScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = theme.label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = previewScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = theme.subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = previewScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
