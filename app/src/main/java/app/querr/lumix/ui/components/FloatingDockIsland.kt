package app.querr.lumix.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Settings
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.querr.lumix.domain.model.HomeLayoutStyle
import app.querr.lumix.domain.model.VpnState
import app.querr.lumix.ui.theme.LumixTheme

enum class DockTab(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val showLabelWhenSelected: Boolean,
) {
    HOME(
        route = "dashboard",
        label = "Главная",
        icon = Icons.Rounded.Home,
        showLabelWhenSelected = false,
    ),
    SERVERS(
        route = "servers",
        label = "Серверы",
        icon = Icons.Rounded.Dns,
        showLabelWhenSelected = true,
    ),
    ADD(
        route = "add",
        label = "Добавить",
        icon = Icons.Rounded.Add,
        showLabelWhenSelected = true,
    ),
    SETTINGS(
        route = "settings",
        label = "Настройки",
        icon = Icons.Rounded.Settings,
        showLabelWhenSelected = true,
    ),
}

private val DockPillShape = RoundedCornerShape(50)
private val DockSizeSpring = spring<androidx.compose.ui.unit.IntSize>(
    dampingRatio = Spring.DampingRatioLowBouncy,
    stiffness = Spring.StiffnessMediumLow,
)

/**
 * Unified Floating Dock Island used across ALL themes (fixed presets, Void Black, Lumix Light/Dark,
 * and Android 12+ Monet presets). Solid fill, 1px border, soft shadow, NO blur/glass.
 *
 * When [HomeLayoutStyle.DOCK_MINIMAL] (Variation 3) is active, embeds a tactile center power button
 * directly inside the capsule between Servers and Add.
 */
@Composable
fun LumixBottomNavigation(
    selectedTab: DockTab,
    onTabSelected: (DockTab) -> Unit,
    vpnState: VpnState = VpnState.Disconnected,
    onToggleConnection: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val showCenterPower = LumixTheme.homeLayoutStyle == HomeLayoutStyle.DOCK_MINIMAL && onToggleConnection != null
    FloatingDockIsland(
        selectedTab = selectedTab,
        onTabSelected = onTabSelected,
        showCenterPower = showCenterPower,
        vpnState = vpnState,
        onToggleConnection = onToggleConnection,
        modifier = modifier,
    )
}

@Composable
fun FloatingDockIsland(
    selectedTab: DockTab,
    onTabSelected: (DockTab) -> Unit,
    showCenterPower: Boolean = false,
    vpnState: VpnState = VpnState.Disconnected,
    onToggleConnection: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val hapticsEnabled = LumixTheme.hapticsEnabled

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = DockPillShape,
            color = MaterialTheme.colorScheme.surfaceContainer,
            tonalElevation = 0.dp,
            shadowElevation = 8.dp,
            border = BorderStroke(
                width = 1.dp,
                color = LumixTheme.extendedColors.border,
            ),
        ) {
            Row(
                modifier = Modifier
                    .padding(horizontal = 8.dp, vertical = 7.dp)
                    .animateContentSize(animationSpec = DockSizeSpring),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val leftTabs = listOf(DockTab.HOME, DockTab.SERVERS)
                val rightTabs = listOf(DockTab.ADD, DockTab.SETTINGS)

                leftTabs.forEach { tab ->
                    val isSelected = tab == selectedTab
                    DockTabItem(
                        tab = tab,
                        isSelected = isSelected,
                        compact = showCenterPower,
                        onClick = {
                            if (!isSelected) {
                                if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onTabSelected(tab)
                            }
                        },
                    )
                }

                if (showCenterPower && onToggleConnection != null) {
                    DockCenterPowerButton(
                        vpnState = vpnState,
                        onClick = onToggleConnection,
                    )
                }

                rightTabs.forEach { tab ->
                    val isSelected = tab == selectedTab
                    DockTabItem(
                        tab = tab,
                        isSelected = isSelected,
                        compact = showCenterPower,
                        onClick = {
                            if (!isSelected) {
                                if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onTabSelected(tab)
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun DockCenterPowerButton(
    vpnState: VpnState,
    onClick: () -> Unit,
) {
    val isConnected = vpnState is VpnState.Connected
    val isBusy = vpnState is VpnState.Connecting || vpnState is VpnState.Disconnecting
    val isError = vpnState is VpnState.Error
    val ext = LumixTheme.extendedColors
    val haptics = LocalHapticFeedback.current
    val hapticsEnabled = LumixTheme.hapticsEnabled
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed && !isBusy) 0.90f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 420f),
        label = "dockPowerScale",
    )

    val bgColor by animateColorAsState(
        targetValue = when {
            isConnected -> MaterialTheme.colorScheme.primary
            isBusy -> MaterialTheme.colorScheme.primaryContainer
            isError -> MaterialTheme.colorScheme.error
            else -> MaterialTheme.colorScheme.surfaceContainerHighest
        },
        animationSpec = tween(260),
        label = "dockPowerBg",
    )

    val iconTint by animateColorAsState(
        targetValue = when {
            isConnected -> MaterialTheme.colorScheme.onPrimary
            isBusy -> MaterialTheme.colorScheme.onPrimaryContainer
            isError -> MaterialTheme.colorScheme.onError
            else -> MaterialTheme.colorScheme.onSurface
        },
        animationSpec = tween(260),
        label = "dockPowerTint",
    )

    Box(
        modifier = Modifier
            .padding(horizontal = 4.dp)
            .size(46.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(bgColor)
            .border(1.dp, bgColor.copy(alpha = 0.85f), CircleShape)
            .clickable(
                enabled = !isBusy,
                interactionSource = interactionSource,
                indication = null,
            ) {
                if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        if (isBusy) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = iconTint,
                strokeWidth = 2.5.dp,
            )
        } else {
            Icon(
                imageVector = if (isConnected) Icons.Rounded.Shield else Icons.Rounded.PowerSettingsNew,
                contentDescription = if (isConnected) "Отключить VPN" else "Подключить VPN",
                tint = iconTint,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun DockTabItem(
    tab: DockTab,
    isSelected: Boolean,
    compact: Boolean,
    onClick: () -> Unit,
) {
    val containerColor by animateColorAsState(
        targetValue = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            Color.Transparent
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "dockContainerColor_${tab.name}",
    )

    val contentColor by animateColorAsState(
        targetValue = if (isSelected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "dockContentColor_${tab.name}",
    )

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 420f),
        label = "dockTabScale_${tab.name}",
    )
    val showLabel = isSelected && tab.showLabelWhenSelected && !compact

    Row(
        modifier = Modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(DockPillShape)
            .background(containerColor)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .animateContentSize(animationSpec = DockSizeSpring)
            .padding(
                horizontal = if (compact) 14.dp else 16.dp,
                vertical = 11.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = tab.icon,
            contentDescription = tab.label,
            tint = contentColor,
            modifier = Modifier.size(22.dp),
        )

        AnimatedVisibility(
            visible = showLabel,
            enter = fadeIn(tween(150)) + expandHorizontally(animationSpec = DockSizeSpring),
            exit = fadeOut(tween(100)) + shrinkHorizontally(animationSpec = DockSizeSpring),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = tab.label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = contentColor,
                    maxLines = 1,
                )
            }
        }
    }
}
