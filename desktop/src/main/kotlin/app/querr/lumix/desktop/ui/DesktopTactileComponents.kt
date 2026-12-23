package app.querr.lumix.desktop.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

val DesktopSquircleShape = RoundedCornerShape(20.dp)
val DesktopLargeSquircleShape = RoundedCornerShape(24.dp)
val DesktopPillShape = RoundedCornerShape(50)

private val DesktopSpringPress = spring<Float>(
    dampingRatio = 0.68f,
    stiffness = 400f,
)

enum class DesktopToastKind { INFO, SUCCESS, ERROR }

data class DesktopToastData(
    val id: Long = System.nanoTime(),
    val message: String,
    val kind: DesktopToastKind = DesktopToastKind.INFO,
)

@Stable
class DesktopToastState {
    var current by mutableStateOf<DesktopToastData?>(null)
        private set

    fun show(message: String, kind: DesktopToastKind = inferKind(message)) {
        val trimmed = message.trim()
        if (trimmed.isEmpty()) return
        // Immediately replace previous toast — never queue
        current = DesktopToastData(message = trimmed, kind = kind)
    }

    fun dismiss() {
        current = null
    }

    companion object {
        fun inferKind(message: String): DesktopToastKind {
            val lower = message.lowercase()
            return when {
                "ошибк" in lower || "не удалось" in lower || "не найден" in lower ||
                    "нераспознан" in lower || "сбой" in lower || "нет доступных" in lower ||
                    "заблокирован" in lower || "отклонен" in lower -> DesktopToastKind.ERROR
                "скопирован" in lower || "сохранен" in lower || "импортирован" in lower ||
                    "обновлен" in lower || "отправлен" in lower || "принят" in lower ||
                    "подключено" in lower || "экспортирован" in lower || "установлен" in lower -> DesktopToastKind.SUCCESS
                else -> DesktopToastKind.INFO
            }
        }
    }
}

@Composable
fun rememberDesktopToastState(): DesktopToastState = remember { DesktopToastState() }

/**
 * Compact themed floating toast pill (top-aligned below header, auto-dismisses in 1.8s,
 * tap or swipe to dismiss, NO bright white Material SnackBar, never blocks bottom dock/buttons).
 */
@Composable
fun DesktopFloatingToastHost(
    toastState: DesktopToastState,
    modifier: Modifier = Modifier,
) {
    val toast = toastState.current

    LaunchedEffect(toast?.id) {
        if (toast != null) {
            delay(1900L)
            if (toastState.current?.id == toast.id) {
                toastState.dismiss()
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 12.dp, start = 16.dp, end = 16.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        AnimatedVisibility(
            visible = toast != null,
            enter = fadeIn(tween(150)) + slideInVertically(
                initialOffsetY = { -it / 2 },
                animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f),
            ),
            exit = fadeOut(tween(130)) + slideOutVertically(
                targetOffsetY = { -it / 2 },
                animationSpec = tween(130),
            ),
        ) {
            if (toast != null) {
                val (icon, iconTint) = when (toast.kind) {
                    DesktopToastKind.SUCCESS -> Icons.Rounded.CheckCircle to LumixDesktopStyle.extendedColors.connected
                    DesktopToastKind.ERROR -> Icons.Rounded.ErrorOutline to MaterialTheme.colorScheme.error
                    DesktopToastKind.INFO -> Icons.Rounded.Info to MaterialTheme.colorScheme.primary
                }
                Surface(
                    shape = DesktopPillShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .widthIn(max = 360.dp)
                        .pointerInput(toast.id) {
                            detectTapGestures(onTap = { toastState.dismiss() })
                        }
                        .pointerInput(toast.id) {
                            detectVerticalDragGestures { _, dragAmount ->
                                if (dragAmount < -6f) toastState.dismiss()
                            }
                        },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = iconTint,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = toast.message,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Apple-style Tactile Pressable container for Desktop:
 * - Spring press scale (0.955) + subtle surface brightness shift
 * - Subtle hover highlight + thin contrast border on macOS / Windows / Linux
 * - NO Material ripple, NO glass/blur
 */
@Composable
fun TactilePressable(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = DesktopSquircleShape,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant,
    borderWidth: Dp = 1.dp,
    pressedScale: Float = 0.955f,
    watermark: TileWatermarkKind = TileWatermarkKind.NONE,
    watermarkColor: Color = MaterialTheme.colorScheme.onSurface,
    isAccentSurface: Boolean = false,
    isActive: Boolean = false,
    phaseKey: Any? = null,
    watermarkSize: Dp = 74.dp,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable BoxScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()

    val appleTactile = LocalDesktopAppleTactileUi.current
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled && appleTactile) pressedScale else 1f,
        animationSpec = DesktopSpringPress,
    )

    val depthBrush = rememberTactileSurfaceBrush(
        containerColor = containerColor,
        isHovered = isHovered,
        isPressed = isPressed,
        enabled = enabled,
    )

    val rimBrush = rememberTactileBevelBrush(
        baseBorder = borderColor,
        isHovered = isHovered && enabled,
        accent = MaterialTheme.colorScheme.primary,
        isAccentSurface = isAccentSurface || isActive,
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(depthBrush)
            .border(BorderStroke(borderWidth, rimBrush), shape)
            .hoverable(interactionSource = interactionSource, enabled = enabled)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            ),
    ) {
        if (watermark != TileWatermarkKind.NONE) {
            TileWatermarkShape(
                kind = watermark,
                color = watermarkColor,
                isAccent = isAccentSurface,
                isHovered = isHovered && enabled,
                isPressed = isPressed && enabled,
                isActive = isActive,
                phaseKey = phaseKey,
                watermarkSize = watermarkSize,
            )
        }
        Box(modifier = Modifier.padding(contentPadding), content = content)
    }
}

/**
 * Solid Tactile Squircle Card (NO blur/glass) with 1px iOS bevel rim & directional gradient.
 */
@Composable
fun TactileCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    shape: Shape = DesktopSquircleShape,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant,
    borderWidth: Dp = 1.dp,
    watermark: TileWatermarkKind = TileWatermarkKind.NONE,
    watermarkColor: Color = MaterialTheme.colorScheme.onSurface,
    isAccentSurface: Boolean = false,
    isActive: Boolean = false,
    phaseKey: Any? = null,
    watermarkSize: Dp = 74.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable BoxScope.() -> Unit,
) {
    if (onClick != null) {
        TactilePressable(
            onClick = onClick,
            modifier = modifier,
            shape = shape,
            containerColor = containerColor,
            borderColor = borderColor,
            borderWidth = borderWidth,
            watermark = watermark,
            watermarkColor = watermarkColor,
            isAccentSurface = isAccentSurface,
            isActive = isActive,
            phaseKey = phaseKey,
            watermarkSize = watermarkSize,
            contentPadding = contentPadding,
            content = content,
        )
    } else {
        val depthBrush = rememberTactileSurfaceBrush(containerColor = containerColor)
        val rimBrush = rememberTactileBevelBrush(
            baseBorder = borderColor,
            isAccentSurface = isAccentSurface || isActive,
        )
        Box(
            modifier = modifier
                .clip(shape)
                .background(depthBrush)
                .border(BorderStroke(borderWidth, rimBrush), shape),
        ) {
            if (watermark != TileWatermarkKind.NONE) {
                TileWatermarkShape(
                    kind = watermark,
                    color = watermarkColor,
                    isAccent = isAccentSurface,
                    isActive = isActive,
                    phaseKey = phaseKey,
                    watermarkSize = watermarkSize,
                )
            }
            Box(modifier = Modifier.padding(contentPadding), content = content)
        }
    }
}

/**
 * Apple / iOS-style Switch:
 * - Sleek pill track smoothly filling with active theme accent
 * - Solid white thumb with soft shadow that stretches slightly on press & rolls with spring physics
 */
@Composable
fun AppleSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()

    val trackColor by animateColorAsState(
        targetValue = when {
            !enabled -> MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.45f)
            checked -> MaterialTheme.colorScheme.primary
            isHovered -> lerp(MaterialTheme.colorScheme.surfaceContainerHigh, MaterialTheme.colorScheme.onSurface, 0.06f)
            else -> MaterialTheme.colorScheme.surfaceContainerHigh
        },
        animationSpec = tween(200),
    )

    val thumbWidth by animateDpAsState(
        targetValue = if (isPressed && enabled) 27.dp else 23.dp,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 420f),
    )

    val thumbOffset by animateDpAsState(
        targetValue = if (checked) (49.dp - 3.dp - thumbWidth) else 3.dp,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 380f),
    )

    Box(
        modifier = modifier
            .size(width = 49.dp, height = 29.dp)
            .clip(DesktopPillShape)
            .background(trackColor)
            .border(
                width = 1.dp,
                color = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                shape = DesktopPillShape,
            )
            .hoverable(interactionSource = interactionSource, enabled = enabled)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
            ) { onCheckedChange(!checked) },
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(width = thumbWidth, height = 23.dp)
                .shadow(2.dp, DesktopPillShape, clip = false)
                .clip(DesktopPillShape)
                .background(if (checked) MaterialTheme.colorScheme.onPrimary else Color.White),
        )
    }
}

/**
 * Apple-style Segmented Control:
 * - Solid pill container (`surfaceContainerHigh` + 1px border)
 * - Physical sliding pill indicator with spring physics
 * - NO Material checkmarks (✓)
 */
@Composable
fun <T> SegmentedPillControl(
    items: List<T>,
    selectedItem: T,
    itemLabel: (T) -> String,
    onItemSelected: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (items.isEmpty()) return
    val selectedIndex = items.indexOf(selectedItem).coerceAtLeast(0)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(40.dp)
            .clip(DesktopPillShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, DesktopPillShape)
            .padding(3.dp),
    ) {
        val segmentWidth = maxWidth / items.size
        val indicatorOffset by animateDpAsState(
            targetValue = segmentWidth * selectedIndex,
            animationSpec = spring(dampingRatio = 0.72f, stiffness = 380f),
        )

        Box(
            modifier = Modifier
                .offset(x = indicatorOffset)
                .width(segmentWidth)
                .fillMaxHeight()
                .shadow(2.dp, DesktopPillShape, clip = false)
                .clip(DesktopPillShape)
                .background(MaterialTheme.colorScheme.primary),
        )

        Row(modifier = Modifier.fillMaxSize()) {
            items.forEachIndexed { index, item ->
                val isSelected = index == selectedIndex
                val textColor by animateColorAsState(
                    targetValue = if (isSelected) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    animationSpec = tween(160),
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(DesktopPillShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) {
                            if (!isSelected) onItemSelected(item)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = itemLabel(item),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * Apple-style tactile Slider:
 * - Clean 5dp rounded track filled with accent (NO tick marks, NO M3 vertical bar)
 * - Solid white round thumb with soft shadow that scales smoothly while dragging
 */
@Composable
fun AppleSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    modifier: Modifier = Modifier,
    steps: Int = 0,
    enabled: Boolean = true,
) {
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(1e-5f)
    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    var isDragging by remember { mutableStateOf(false) }
    var trackWidthPx by remember { mutableFloatStateOf(1f) }
    val density = LocalDensity.current

    fun snapValue(rawFraction: Float): Float {
        val clamped = rawFraction.coerceIn(0f, 1f)
        val stepped = if (steps > 0) {
            val intervals = steps + 1
            (clamped * intervals).roundToInt().toFloat() / intervals
        } else {
            clamped
        }
        return valueRange.start + stepped * span
    }

    val thumbDiameter by animateDpAsState(
        targetValue = if (isDragging) 23.dp else 20.dp,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 420f),
    )

    val trackBg = MaterialTheme.colorScheme.surfaceContainerHighest
    val activeColor = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(30.dp)
            .onSizeChanged { trackWidthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(enabled, valueRange, steps, isRtl) {
                if (!enabled) return@pointerInput
                detectTapGestures { offset ->
                    val raw = offset.x / trackWidthPx
                    val frac = if (isRtl) 1f - raw else raw
                    onValueChange(snapValue(frac))
                }
            }
            .pointerInput(enabled, valueRange, steps, isRtl) {
                if (!enabled) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        isDragging = true
                        val raw = offset.x / trackWidthPx
                        onValueChange(snapValue(if (isRtl) 1f - raw else raw))
                    },
                    onDragEnd = { isDragging = false },
                    onDragCancel = { isDragging = false },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        val raw = change.position.x / trackWidthPx
                        onValueChange(snapValue(if (isRtl) 1f - raw else raw))
                    },
                )
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        // Track
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp),
        ) {
            val r = size.height / 2f
            drawRoundRect(
                color = trackBg,
                topLeft = Offset.Zero,
                size = size,
                cornerRadius = CornerRadius(r, r),
            )
            val activeW = size.width * fraction
            drawRoundRect(
                color = activeColor,
                topLeft = if (isRtl) Offset(size.width - activeW, 0f) else Offset.Zero,
                size = Size(activeW, size.height),
                cornerRadius = CornerRadius(r, r),
            )
        }

        // Thumb
        val thumbPx = with(density) { thumbDiameter.toPx() }
        val usablePx = (trackWidthPx - thumbPx).coerceAtLeast(0f)
        val visualFraction = if (isRtl) 1f - fraction else fraction
        val thumbOffsetDp = with(density) { (usablePx * visualFraction).toDp() }

        Box(
            modifier = Modifier
                .offset(x = thumbOffsetDp)
                .size(thumbDiameter)
                .shadow(3.dp, CircleShape, clip = false)
                .clip(CircleShape)
                .background(Color.White)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), CircleShape),
        )
    }
    }
}

enum class DesktopBentoShape { NONE, STAR_4, SQUIRCLE, CONCENTRIC_CIRCLES }

/**
 * Modular Bento tile with uniform squircle corners, 1px border, solid theme surface,
 * spring press physics, and subtle geometric Material You accents (6-10% opacity).
 */
@Composable
fun DesktopBentoTile(
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant,
    decorationShape: DesktopBentoShape = DesktopBentoShape.NONE,
    watermark: TileWatermarkKind? = null,
    decorationColor: Color = MaterialTheme.colorScheme.onSurface,
    isAccentSurface: Boolean = false,
    isActive: Boolean = false,
    phaseKey: Any? = null,
    watermarkSize: Dp = 74.dp,
    contentPadding: PaddingValues = PaddingValues(14.dp),
    content: @Composable BoxScope.() -> Unit,
) {
    val resolvedKind = watermark ?: when (decorationShape) {
        DesktopBentoShape.STAR_4 -> TileWatermarkKind.SOFT_STAR_5
        DesktopBentoShape.SQUIRCLE -> TileWatermarkKind.SQUIRCLE_TILTED
        DesktopBentoShape.CONCENTRIC_CIRCLES -> TileWatermarkKind.COOKIE_9
        DesktopBentoShape.NONE -> TileWatermarkKind.NONE
    }

    if (onClick != null) {
        TactilePressable(
            onClick = onClick,
            modifier = modifier,
            shape = DesktopLargeSquircleShape,
            containerColor = containerColor,
            borderColor = borderColor,
            watermark = resolvedKind,
            watermarkColor = decorationColor,
            isAccentSurface = isAccentSurface,
            isActive = isActive,
            phaseKey = phaseKey,
            watermarkSize = watermarkSize,
            contentPadding = contentPadding,
            content = content,
        )
    } else {
        TactileCard(
            modifier = modifier,
            shape = DesktopLargeSquircleShape,
            containerColor = containerColor,
            borderColor = borderColor,
            watermark = resolvedKind,
            watermarkColor = decorationColor,
            isAccentSurface = isAccentSurface,
            isActive = isActive,
            phaseKey = phaseKey,
            watermarkSize = watermarkSize,
            contentPadding = contentPadding,
            content = content,
        )
    }
}
