package app.querr.lumix.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.querr.lumix.domain.model.VpnState
import app.querr.lumix.ui.theme.LumixTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

val TactileSquircleShape = RoundedCornerShape(20.dp)
val TactileLargeSquircleShape = RoundedCornerShape(24.dp)
val TactilePillShape = RoundedCornerShape(50)

private val TactilePressSpring = spring<Float>(
    dampingRatio = 0.68f,
    stiffness = 400f,
)

/**
 * Reusable Apple-style Tactile Pressable container with spring scale physics (0.95 on press),
 * TV D-Pad focus expansion (1.04 + accent outline), solid surface fill (NO blur/glass), and haptics.
 */
@Composable
fun TactilePressable(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = TactileSquircleShape,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    borderColor: Color = LumixTheme.extendedColors.border,
    borderWidth: Dp = 1.dp,
    pressedScale: Float = 0.955f,
    hapticType: HapticFeedbackType = HapticFeedbackType.TextHandleMove,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable BoxScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isFocused by interactionSource.collectIsFocusedAsState()
    val haptics = LocalHapticFeedback.current
    val hapticsEnabled = LumixTheme.hapticsEnabled

    val scale by animateFloatAsState(
        targetValue = when {
            !enabled -> 1f
            isPressed -> pressedScale
            isFocused -> 1.04f
            else -> 1f
        },
        animationSpec = TactilePressSpring,
        label = "tactileScale",
    )

    val effectiveBg by animateColorAsState(
        targetValue = if (isPressed && enabled) {
            lerp(containerColor, MaterialTheme.colorScheme.onSurface, 0.06f)
        } else {
            containerColor
        },
        animationSpec = tween(120),
        label = "tactileBg",
    )

    val effectiveBorder = if (isFocused) MaterialTheme.colorScheme.primary else borderColor
    val effectiveBorderWidth = if (isFocused) 2.dp else borderWidth

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(effectiveBg)
            .border(BorderStroke(effectiveBorderWidth, effectiveBorder), shape)
            .focusable(enabled = enabled, interactionSource = interactionSource)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
            ) {
                if (hapticsEnabled) {
                    haptics.performHapticFeedback(hapticType)
                }
                onClick()
            }
            .padding(contentPadding),
        content = content,
    )
}

/**
 * Solid Tactile Squircle Card (NO glass/blur) with 1px border, subtle top depth gradient,
 * and optional spring press physics when [onClick] is provided.
 */
@Composable
fun TactileCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    shape: Shape = TactileSquircleShape,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    borderColor: Color = LumixTheme.extendedColors.border,
    borderWidth: Dp = 1.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable BoxScope.() -> Unit,
) {
    val topSheen = lerp(containerColor, Color.White, 0.04f)
    val depthBrush = Brush.verticalGradient(listOf(topSheen, containerColor))

    if (onClick != null) {
        TactilePressable(
            onClick = onClick,
            modifier = modifier,
            shape = shape,
            containerColor = containerColor,
            borderColor = borderColor,
            borderWidth = borderWidth,
            contentPadding = contentPadding,
            content = content,
        )
    } else {
        Box(
            modifier = modifier
                .clip(shape)
                .background(depthBrush)
                .border(BorderStroke(borderWidth, borderColor), shape)
                .padding(contentPadding),
            content = content,
        )
    }
}

/**
 * Apple / iOS-style tactile pill Switch:
 * - Thumb stretches horizontally slightly during press
 * - Rolls with spring physics
 * - Track smoothly fills with active theme accent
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
    val haptics = LocalHapticFeedback.current
    val hapticsEnabled = LumixTheme.hapticsEnabled

    val trackColor by animateColorAsState(
        targetValue = when {
            !enabled -> MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.5f)
            checked -> MaterialTheme.colorScheme.primary
            else -> LumixTheme.extendedColors.surfaceAlt
        },
        animationSpec = tween(200),
        label = "appleSwitchTrack",
    )

    val thumbWidth by animateDpAsState(
        targetValue = if (isPressed && enabled) 28.dp else 24.dp,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 420f),
        label = "appleSwitchThumbW",
    )

    val thumbOffset by animateDpAsState(
        targetValue = if (checked) (52.dp - 3.dp - thumbWidth) else 3.dp,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 380f),
        label = "appleSwitchThumbX",
    )

    Box(
        modifier = modifier
            .size(width = 52.dp, height = 30.dp)
            .clip(TactilePillShape)
            .background(trackColor)
            .border(
                width = 1.dp,
                color = if (checked) MaterialTheme.colorScheme.primary else LumixTheme.extendedColors.border,
                shape = TactilePillShape,
            )
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
            ) {
                if (hapticsEnabled) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                onCheckedChange(!checked)
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(width = thumbWidth, height = 24.dp)
                .shadow(2.dp, TactilePillShape, clip = false)
                .clip(TactilePillShape)
                .background(if (checked) MaterialTheme.colorScheme.onPrimary else Color.White),
        )
    }
}

/**
 * Apple-style Segmented Control with a solid sliding pill indicator driven by spring physics.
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
    val haptics = LocalHapticFeedback.current
    val hapticsEnabled = LumixTheme.hapticsEnabled

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(TactilePillShape)
            .background(LumixTheme.extendedColors.surfaceAlt)
            .border(1.dp, LumixTheme.extendedColors.border, TactilePillShape)
            .padding(3.dp),
    ) {
        val segmentWidth = maxWidth / items.size
        val indicatorOffset by animateDpAsState(
            targetValue = segmentWidth * selectedIndex,
            animationSpec = spring(dampingRatio = 0.72f, stiffness = 380f),
            label = "segmentedPillOffset",
        )

        // Sliding solid pill indicator
        Box(
            modifier = Modifier
                .offset(x = indicatorOffset)
                .width(segmentWidth)
                .fillMaxHeight()
                .shadow(2.dp, TactilePillShape, clip = false)
                .clip(TactilePillShape)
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
                    animationSpec = tween(180),
                    label = "segmentedLabel_$index",
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(TactilePillShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) {
                            if (!isSelected) {
                                if (hapticsEnabled) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                onItemSelected(item)
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = itemLabel(item),
                        style = MaterialTheme.typography.labelLarge,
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
 * Large tactile Primary Connect Button (for Variation 2 Center Layout & anywhere needed):
 * Solid gradient volume, 1px accent rim, soft breathing pulse in Connected state,
 * spring press physics, and clean icon morphing. Zero blur/glass.
 */
@Composable
fun PrimaryConnectButton(
    vpnState: VpnState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 156.dp,
) {
    val isConnected = vpnState is VpnState.Connected
    val isBusy = vpnState is VpnState.Connecting || vpnState is VpnState.Disconnecting
    val isError = vpnState is VpnState.Error
    val ext = LumixTheme.extendedColors
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val haptics = LocalHapticFeedback.current
    val hapticsEnabled = LumixTheme.hapticsEnabled

    val baseColor by animateColorAsState(
        targetValue = when {
            isConnected -> ext.connected
            isBusy -> ext.connecting
            isError -> MaterialTheme.colorScheme.error
            else -> MaterialTheme.colorScheme.primary
        },
        animationSpec = tween(320),
        label = "primaryConnectBase",
    )

    val iconTint by animateColorAsState(
        targetValue = when {
            isConnected -> ext.onConnected
            isBusy -> Color(0xFF1F1304)
            isError -> MaterialTheme.colorScheme.onError
            else -> MaterialTheme.colorScheme.onPrimary
        },
        animationSpec = tween(320),
        label = "primaryConnectIcon",
    )

    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && !isBusy) 0.94f else 1f,
        animationSpec = TactilePressSpring,
        label = "primaryConnectPress",
    )

    val infiniteTransition = rememberInfiniteTransition(label = "connectBreath")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = if (isConnected) 1.08f else 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "connectPulse",
    )

    val topColor = lerp(baseColor, Color.White, 0.14f)
    val bottomColor = lerp(baseColor, Color.Black, 0.12f)

    Box(
        modifier = modifier.size(size + 28.dp),
        contentAlignment = Alignment.Center,
    ) {
        // Subtle solid outer ring (breathing when connected — NO blur!)
        if (isConnected || isBusy) {
            Box(
                modifier = Modifier
                    .size(size + 20.dp)
                    .graphicsLayer {
                        scaleX = pulseScale
                        scaleY = pulseScale
                    }
                    .clip(CircleShape)
                    .background(baseColor.copy(alpha = 0.14f))
                    .border(1.dp, baseColor.copy(alpha = 0.35f), CircleShape),
            )
        }

        Box(
            modifier = Modifier
                .size(size)
                .graphicsLayer {
                    scaleX = pressScale
                    scaleY = pressScale
                }
                .shadow(
                    elevation = if (isConnected) 14.dp else 8.dp,
                    shape = CircleShape,
                    ambientColor = baseColor,
                    spotColor = baseColor,
                )
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(topColor, bottomColor)))
                .border(1.5.dp, lerp(baseColor, Color.White, 0.28f), CircleShape)
                .clickable(
                    enabled = !isBusy,
                    interactionSource = interactionSource,
                    indication = null,
                ) {
                    if (hapticsEnabled) {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                    onClick()
                },
            contentAlignment = Alignment.Center,
        ) {
            if (isBusy) {
                CircularProgressIndicator(
                    modifier = Modifier.size(size * 0.34f),
                    color = iconTint,
                    strokeWidth = 4.dp,
                )
            } else {
                Icon(
                    imageVector = if (isConnected) Icons.Rounded.Shield else Icons.Rounded.PowerSettingsNew,
                    contentDescription = if (isConnected) "Отключить VPN" else "Подключить VPN",
                    tint = iconTint,
                    modifier = Modifier.size(size * 0.40f),
                )
            }
        }
    }
}

enum class BentoDecoration { NONE, STAR, SQUIRCLE, CIRCLES }

/**
 * Modular Bento squircle tile with uniform 20dp corners, 1px border, solid color fill,
 * and clean subtle Material You geometric watermark (6–10% opacity, NO flowers/clouds/blobs).
 */
@Composable
fun BentoTile(
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    borderColor: Color = LumixTheme.extendedColors.border,
    decoration: BentoDecoration = BentoDecoration.NONE,
    decorationColor: Color = MaterialTheme.colorScheme.primary,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable BoxScope.() -> Unit,
) {
    val body: @Composable BoxScope.() -> Unit = {
        if (decoration != BentoDecoration.NONE) {
            Canvas(
                modifier = Modifier
                    .matchParentSize()
                    .clip(TactileSquircleShape),
            ) {
                val tint = decorationColor.copy(alpha = 0.08f)
                when (decoration) {
                    BentoDecoration.STAR -> {
                        val cx = size.width * 0.85f
                        val cy = size.height * 0.22f
                        val outerR = size.minDimension * 0.36f
                        val innerR = outerR * 0.48f
                        val path = Path()
                        for (i in 0 until 8) {
                            val angle = (i * PI / 4.0) - PI / 2.0
                            val r = if (i % 2 == 0) outerR else innerR
                            val x = cx + (cos(angle) * r).toFloat()
                            val y = cy + (sin(angle) * r).toFloat()
                            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                        }
                        path.close()
                        drawPath(path, color = tint)
                    }
                    BentoDecoration.SQUIRCLE -> {
                        val s = size.minDimension * 0.52f
                        rotate(degrees = 18f, pivot = Offset(size.width * 0.86f, size.height * 0.82f)) {
                            drawRoundRect(
                                color = tint,
                                topLeft = Offset(size.width * 0.86f - s / 2f, size.height * 0.82f - s / 2f),
                                size = Size(s, s),
                                cornerRadius = CornerRadius(s * 0.30f, s * 0.30f),
                            )
                        }
                    }
                    BentoDecoration.CIRCLES -> {
                        drawCircle(
                            color = tint,
                            radius = size.minDimension * 0.34f,
                            center = Offset(size.width * 0.88f, size.height * 0.84f),
                        )
                        drawCircle(
                            color = tint.copy(alpha = 0.05f),
                            radius = size.minDimension * 0.20f,
                            center = Offset(size.width * 0.72f, size.height * 0.24f),
                        )
                    }
                    BentoDecoration.NONE -> Unit
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding),
            content = content,
        )
    }

    if (onClick != null) {
        TactilePressable(
            onClick = onClick,
            modifier = modifier,
            shape = TactileSquircleShape,
            containerColor = containerColor,
            borderColor = borderColor,
            contentPadding = PaddingValues(0.dp),
            content = body,
        )
    } else {
        Surface(
            modifier = modifier,
            shape = TactileSquircleShape,
            color = containerColor,
            border = BorderStroke(1.dp, borderColor),
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
        ) {
            Box(modifier = Modifier.fillMaxSize(), content = body)
        }
    }
}
