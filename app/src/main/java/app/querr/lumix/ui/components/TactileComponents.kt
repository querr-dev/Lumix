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
    watermark: TileWatermarkKind = TileWatermarkKind.NONE,
    watermarkColor: Color = MaterialTheme.colorScheme.onSurface,
    isAccentSurface: Boolean = false,
    isActive: Boolean = false,
    phaseKey: Any? = null,
    watermarkSize: Dp = 84.dp,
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

    val depthBrush = rememberTactileSurfaceBrush(
        containerColor = containerColor,
        isFocused = isFocused && enabled,
        isPressed = isPressed && enabled,
        enabled = enabled,
    )
    val rimBrush = rememberTactileBevelBrush(
        baseBorder = borderColor,
        isFocused = isFocused && enabled,
        accent = MaterialTheme.colorScheme.primary,
        isAccentSurface = isAccentSurface || isActive,
    )
    val effectiveBorderWidth = if (isFocused) 2.dp else borderWidth

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(depthBrush)
            .border(BorderStroke(effectiveBorderWidth, rimBrush), shape)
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
            },
    ) {
        if (watermark != TileWatermarkKind.NONE) {
            TileWatermarkShape(
                kind = watermark,
                color = watermarkColor,
                isAccent = isAccentSurface,
                isFocused = isFocused && enabled,
                isPressed = isPressed && enabled,
                isActive = isActive,
                phaseKey = phaseKey,
                watermarkSize = watermarkSize,
            )
        }
        if (contentPadding == PaddingValues(0.dp)) {
            content()
        } else {
            Box(modifier = Modifier.padding(contentPadding), content = content)
        }
    }
}

/**
 * Solid Tactile Squircle Card (NO glass/blur) with 1px iOS bevel rim & directional gradient.
 */
@Composable
fun TactileCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    shape: Shape = TactileSquircleShape,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    borderColor: Color = LumixTheme.extendedColors.border,
    borderWidth: Dp = 1.dp,
    watermark: TileWatermarkKind = TileWatermarkKind.NONE,
    watermarkColor: Color = MaterialTheme.colorScheme.onSurface,
    isAccentSurface: Boolean = false,
    isActive: Boolean = false,
    phaseKey: Any? = null,
    watermarkSize: Dp = 84.dp,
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
            if (contentPadding == PaddingValues(0.dp)) {
            content()
        } else {
            Box(modifier = Modifier.padding(contentPadding), content = content)
        }
        }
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
            isConnected -> MaterialTheme.colorScheme.primary
            isBusy -> ext.connecting
            isError -> MaterialTheme.colorScheme.error
            else -> MaterialTheme.colorScheme.surfaceContainerHighest
        },
        animationSpec = tween(320),
        label = "primaryConnectBase",
    )

    val iconTint by animateColorAsState(
        targetValue = when {
            isConnected -> MaterialTheme.colorScheme.onPrimary
            isBusy -> Color(0xFF1F1304)
            isError -> MaterialTheme.colorScheme.onError
            else -> MaterialTheme.colorScheme.onSurface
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
    watermark: TileWatermarkKind? = null,
    decorationColor: Color = MaterialTheme.colorScheme.primary,
    isAccentSurface: Boolean = false,
    isActive: Boolean = false,
    phaseKey: Any? = null,
    watermarkSize: Dp = 84.dp,
    contentPadding: PaddingValues = PaddingValues(14.dp),
    content: @Composable BoxScope.() -> Unit,
) {
    val resolvedKind = watermark ?: when (decoration) {
        BentoDecoration.STAR -> TileWatermarkKind.SOFT_STAR_5
        BentoDecoration.SQUIRCLE -> TileWatermarkKind.SQUIRCLE_TILTED
        BentoDecoration.CIRCLES -> TileWatermarkKind.COOKIE_9
        BentoDecoration.NONE -> TileWatermarkKind.NONE
    }

    if (onClick != null) {
        TactilePressable(
            onClick = onClick,
            modifier = modifier,
            shape = TactileLargeSquircleShape,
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
            shape = TactileLargeSquircleShape,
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
