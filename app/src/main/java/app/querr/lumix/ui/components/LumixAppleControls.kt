package app.querr.lumix.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import app.querr.lumix.ui.theme.LumixTheme
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * Apple-style tactile Slider for Android/TV:
 * - Clean 5dp rounded track filled with accent (NO tick marks, NO M3 Expressive vertical bar)
 * - Solid white round thumb with soft shadow that scales smoothly while dragging
 * - Optional haptic ticks when snapping steps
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
    var lastSnapped by remember { mutableFloatStateOf(value) }
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val hapticsEnabled = LumixTheme.hapticsEnabled

    fun emitFromFraction(rawFraction: Float) {
        val clamped = rawFraction.coerceIn(0f, 1f)
        val stepped = if (steps > 0) {
            val intervals = steps + 1
            (clamped * intervals).roundToInt().toFloat() / intervals
        } else {
            clamped
        }
        val next = valueRange.start + stepped * span
        if (steps > 0 && next != lastSnapped) {
            lastSnapped = next
            if (hapticsEnabled) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
        }
        onValueChange(next)
    }

    val thumbDiameter by animateDpAsState(
        targetValue = if (isDragging) 25.dp else 21.dp,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 420f),
        label = "appleSliderThumb",
    )

    val trackBg = MaterialTheme.colorScheme.surfaceContainerHighest
    val activeColor = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(34.dp)
            .onSizeChanged { trackWidthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(enabled, valueRange, steps, isRtl) {
                if (!enabled) return@pointerInput
                detectTapGestures { offset ->
                    val raw = offset.x / trackWidthPx
                    emitFromFraction(if (isRtl) 1f - raw else raw)
                }
            }
            .pointerInput(enabled, valueRange, steps, isRtl) {
                if (!enabled) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        isDragging = true
                        val raw = offset.x / trackWidthPx
                        emitFromFraction(if (isRtl) 1f - raw else raw)
                    },
                    onDragEnd = { isDragging = false },
                    onDragCancel = { isDragging = false },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        val raw = change.position.x / trackWidthPx
                        emitFromFraction(if (isRtl) 1f - raw else raw)
                    },
                )
            },
        contentAlignment = Alignment.CenterStart,
    ) {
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
                .border(1.dp, LumixTheme.extendedColors.border.copy(alpha = 0.6f), CircleShape),
        )
    }
    }
}

enum class LumixToastKind { INFO, SUCCESS, ERROR }

data class LumixToastData(
    val id: Long = System.nanoTime(),
    val message: String,
    val kind: LumixToastKind = LumixToastKind.INFO,
)

@Stable
class LumixToastState {
    var current by mutableStateOf<LumixToastData?>(null)
        private set

    fun show(message: String, kind: LumixToastKind = inferKind(message)) {
        val trimmed = message.trim()
        if (trimmed.isEmpty()) return
        current = LumixToastData(message = trimmed, kind = kind)
    }

    fun dismiss() {
        current = null
    }

    companion object {
        fun inferKind(message: String): LumixToastKind {
            val lower = message.lowercase()
            return when {
                "ошибк" in lower || "не удалось" in lower || "не найден" in lower ||
                    "сбой" in lower || "неверный" in lower || "отклонен" in lower -> LumixToastKind.ERROR
                "скопирован" in lower || "сохранен" in lower || "импортирован" in lower ||
                    "обновлен" in lower || "отправлен" in lower || "принят" in lower ||
                    "экспортирован" in lower -> LumixToastKind.SUCCESS
                else -> LumixToastKind.INFO
            }
        }
    }
}

@Composable
fun rememberLumixToastState(): LumixToastState = remember { LumixToastState() }

/**
 * Compact themed floating toast pill for Android (replaces bright white Material SnackBar).
 * Top-aligned below status bar, auto-dismisses in 1.8s, tap or swipe up to dismiss, never queues.
 */
@Composable
fun LumixFloatingToastHost(
    toastState: LumixToastState,
    modifier: Modifier = Modifier,
) {
    val toast = toastState.current

    LaunchedEffect(toast?.id) {
        if (toast != null) {
            delay(1850L)
            if (toastState.current?.id == toast.id) {
                toastState.dismiss()
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(top = 10.dp, start = 16.dp, end = 16.dp),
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
                    LumixToastKind.SUCCESS -> Icons.Rounded.CheckCircle to LumixTheme.extendedColors.connected
                    LumixToastKind.ERROR -> Icons.Rounded.ErrorOutline to MaterialTheme.colorScheme.error
                    LumixToastKind.INFO -> Icons.Rounded.Info to MaterialTheme.colorScheme.primary
                }
                Surface(
                    shape = TactilePillShape,
                    color = LumixTheme.extendedColors.surfaceAlt,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    border = BorderStroke(1.dp, LumixTheme.extendedColors.border),
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .widthIn(max = 340.dp)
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
