package app.querr.lumix.desktop

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.loadImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import app.querr.lumix.desktop.core.DesktopDeepLinkParser
import app.querr.lumix.desktop.core.DesktopRepository
import app.querr.lumix.desktop.core.DesktopSingBoxEngine
import app.querr.lumix.desktop.model.DesktopVpnState
import app.querr.lumix.desktop.platform.DesktopPlatform
import app.querr.lumix.desktop.ui.DesktopViewModel
import app.querr.lumix.desktop.ui.LumixDesktopApp
import app.querr.lumix.desktop.ui.LumixDesktopTheme
import java.awt.Desktop
import java.awt.Dimension
import java.awt.GraphicsEnvironment
import java.awt.SystemTray
import java.awt.Toolkit
import java.awt.TrayIcon
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent
import java.awt.event.WindowEvent
import java.awt.event.WindowFocusListener
import java.io.File
import java.io.RandomAccessFile
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.nio.channels.FileLock
import java.nio.charset.StandardCharsets
import java.util.concurrent.CopyOnWriteArrayList
import javax.imageio.ImageIO
import javax.swing.SwingUtilities
import kotlin.concurrent.thread
import kotlin.system.exitProcess

private var singleInstanceLock: FileLock? = null
private var ipcServerSocket: ServerSocket? = null
private val pendingIncomingUris = CopyOnWriteArrayList<String>()
@Volatile
private var incomingUriListener: ((String) -> Unit)? = null

private fun deliverIncomingUri(uri: String) {
    val listener = incomingUriListener
    if (listener != null) {
        listener(uri)
    } else {
        pendingIncomingUris.add(uri)
    }
}

private fun forwardToRunningInstance(payload: String): Boolean = runCatching {
    val portFile = File(DesktopPlatform.dataDir, "lumix-ipc.port")
    if (!portFile.exists()) return@runCatching false
    val port = portFile.readText(StandardCharsets.US_ASCII).trim().toIntOrNull() ?: return@runCatching false
    Socket().use { socket ->
        socket.connect(InetSocketAddress(InetAddress.getLoopbackAddress(), port), 1200)
        socket.getOutputStream().write("$payload\n".toByteArray(StandardCharsets.UTF_8))
        socket.getOutputStream().flush()
    }
    true
}.getOrDefault(false)

private fun startSingleInstanceIpcServer() {
    runCatching {
        val dir = DesktopPlatform.dataDir.apply { mkdirs() }
        val server = ServerSocket(0, 8, InetAddress.getLoopbackAddress())
        ipcServerSocket = server
        val portFile = File(dir, "lumix-ipc.port")
        portFile.writeText(server.localPort.toString(), StandardCharsets.US_ASCII)
        portFile.deleteOnExit()
        thread(isDaemon = true, name = "lumix-ipc-server") {
            while (!server.isClosed) {
                runCatching {
                    server.accept().use { client ->
                        client.soTimeout = 2000
                        val line = client.getInputStream().bufferedReader(StandardCharsets.UTF_8).readLine()?.trim()
                        if (!line.isNullOrBlank()) {
                            deliverIncomingUri(line)
                        }
                    }
                }
            }
        }
    }
}

private fun installMacOsOpenUriHandler() {
    runCatching {
        if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.APP_OPEN_URI)) {
            Desktop.getDesktop().setOpenURIHandler { event ->
                event.uri?.toString()?.takeIf { it.isNotBlank() }?.let(::deliverIncomingUri)
            }
        }
    }
}

private fun acquireSingleInstanceOrExit(initialUri: String?): Boolean {
    return runCatching {
        val dir = DesktopPlatform.dataDir.apply { mkdirs() }
        val lockFile = File(dir, "lumix-instance.lock")
        val channel = RandomAccessFile(lockFile, "rw").channel
        val lock = channel.tryLock()
        if (lock == null) {
            forwardToRunningInstance(initialUri ?: "SHOW")
            false
        } else {
            singleInstanceLock = lock
            true
        }
    }.getOrDefault(true)
}

private fun relaunchAsAdministratorIfNeeded(args: Array<String>) {
    // Only Windows uses full-process UAC elevation; on Linux/macOS GUI stays in the user session.
    if (!DesktopPlatform.isWindows) return
    if (DesktopPlatform.isElevated()) return
    val currentExe = runCatching { ProcessHandle.current().info().command().orElse(null) }.getOrNull() ?: return
    if (!currentExe.endsWith("Lumix.exe", ignoreCase = true)) return
    val escaped = currentExe.replace("'", "''")
    val argListClause = if (args.isNotEmpty()) {
        val escapedArgs = args.joinToString(",") { "'${it.replace("'", "''")}'" }
        " -ArgumentList @($escapedArgs)"
    } else {
        ""
    }
    val launched = runCatching {
        ProcessBuilder(
            "powershell", "-NoProfile", "-WindowStyle", "Hidden", "-Command",
            "Start-Process -FilePath '$escaped'$argListClause -Verb RunAs",
        ).start().waitFor() == 0
    }.getOrDefault(false)
    if (launched) {
        exitProcess(0)
    }
}

fun main(args: Array<String>) {
    if (DesktopPlatform.isMacOs) {
        System.setProperty("apple.awt.application.name", "Lumix")
        System.setProperty("apple.awt.application.appearance", "system")
    }
    if (DesktopPlatform.isLinux) {
        // Crisp subpixel/AA font rendering on KDE Plasma (Wayland/XWayland)
        System.setProperty("awt.useSystemAAFontSettings", "on")
        System.setProperty("swing.aatext", "true")
    }
    val initialUri = args.firstOrNull { DesktopDeepLinkParser.isLumixUri(it) }
    // Check single-instance BEFORE UAC relaunch so clicking lumix:// while Lumix is running never pops up UAC
    if (!acquireSingleInstanceOrExit(initialUri)) {
        exitProcess(0)
    }
    relaunchAsAdministratorIfNeeded(args)
    DesktopPlatform.registerWindowsUrlScheme()
    installMacOsOpenUriHandler()
    startSingleInstanceIpcServer()
    if (initialUri != null) {
        pendingIncomingUris.add(initialUri)
    }
    application {
        val configDir = remember { DesktopPlatform.configDir.apply { mkdirs() } }
        val dataDir = remember { DesktopPlatform.dataDir.apply { mkdirs() } }
        val repository = remember { DesktopRepository(configDir = configDir, appDataDir = dataDir) }
        val engine = remember { DesktopSingBoxEngine(configDir = configDir, appDataDir = dataDir) }
        val viewModel = remember { DesktopViewModel(repository, engine) }
        val singBoxPath = remember { engine.resolveSingBoxExecutable()?.absolutePath }
        val xrayPath = remember { engine.resolveXrayExecutable()?.absolutePath }
        val uiState by viewModel.uiState.collectAsState()

        LaunchedEffect(Unit) {
            app.querr.lumix.desktop.core.DesktopCrashReporter.install(
                isOptInProvider = { viewModel.uiState.value.settings.diagnosticsOptIn },
                coreEngineProvider = { viewModel.uiState.value.settings.coreEngine.title },
            )
            app.querr.lumix.desktop.core.DesktopCrashReporter.flushPendingAsync(
                isOptIn = viewModel.uiState.value.settings.diagnosticsOptIn,
            )
        }

        var isWindowVisible by remember { mutableStateOf(true) }
        var isTrayMenuOpen by remember { mutableStateOf(false) }
        var trayMenuPos by remember { mutableStateOf<WindowPosition>(WindowPosition.Aligned(Alignment.BottomEnd)) }

        DisposableEffect(viewModel) {
            val handler: (String) -> Unit = { payload ->
                SwingUtilities.invokeLater {
                    if (payload.equals("SHOW", ignoreCase = true)) {
                        isWindowVisible = true
                    } else if (DesktopDeepLinkParser.isLumixUri(payload)) {
                        val parsed = DesktopDeepLinkParser.parse(payload)
                        if (parsed is app.querr.lumix.desktop.core.DesktopDeepLinkCommand.Import) {
                            isWindowVisible = true
                        }
                        viewModel.handleDeepLink(payload)
                    }
                }
            }
            incomingUriListener = handler
            val queued = pendingIncomingUris.toList()
            pendingIncomingUris.clear()
            queued.forEach(handler)
            onDispose {
                if (incomingUriListener === handler) {
                    incomingUriListener = null
                }
                runCatching { ipcServerSocket?.close() }
            }
        }

        val iconPainter = remember {
            runCatching {
                val stream = Thread.currentThread().contextClassLoader.getResourceAsStream("lumix.png")
                stream?.use { BitmapPainter(loadImageBitmap(it)) }
            }.getOrNull()
        }

        // Modern System Tray icon (no 2006 AWT PopupMenu — opens a Material 3 Compose popup!)
        DisposableEffect(Unit) {
            var trayIcon: TrayIcon? = null
            if (SystemTray.isSupported()) {
                runCatching {
                    val imgStream = Thread.currentThread().contextClassLoader.getResourceAsStream("lumix.png")
                    val awtImg = imgStream?.use { ImageIO.read(it) }
                    if (awtImg != null) {
                        val icon = TrayIcon(awtImg, "Lumix").apply {
                            isImageAutoSize = true
                            addMouseListener(
                                object : MouseAdapter() {
                                    override fun mouseReleased(e: MouseEvent) {
                                        if (SwingUtilities.isRightMouseButton(e)) {
                                            val screenBounds = GraphicsEnvironment.getLocalGraphicsEnvironment()
                                                .maximumWindowBounds
                                            val dpi = Toolkit.getDefaultToolkit().screenResolution
                                            val scale = if (DesktopPlatform.isMacOs) 1f else if (dpi > 0) (dpi / 96f).coerceIn(1f, 3f) else 1f
                                            val menuW = 248
                                            val menuH = 216
                                            val rawX = (e.xOnScreen / scale).toInt() - (menuW / 2)
                                            val rawY = if (DesktopPlatform.isMacOs) {
                                                // macOS menu bar is at the top of the screen
                                                (e.yOnScreen / scale).toInt() + 12
                                            } else {
                                                (e.yOnScreen / scale).toInt() - menuH - 12
                                            }
                                            val maxX = (screenBounds.width / scale).toInt() - menuW - 8
                                            val clampedX = rawX.coerceIn(8, maxX.coerceAtLeast(8))
                                            val clampedY = rawY.coerceAtLeast(8)
                                            trayMenuPos = WindowPosition(clampedX.dp, clampedY.dp)
                                            isTrayMenuOpen = true
                                        } else if (SwingUtilities.isLeftMouseButton(e)) {
                                            isTrayMenuOpen = false
                                            isWindowVisible = true
                                        }
                                    }
                                },
                            )
                        }
                        SystemTray.getSystemTray().add(icon)
                        trayIcon = icon
                    }
                }
            }
            onDispose {
                trayIcon?.let { runCatching { SystemTray.getSystemTray().remove(it) } }
            }
        }

        // Modern 2026 Material 3 Tray Popup Menu
        if (isTrayMenuOpen) {
            val trayState = rememberWindowState(
                size = DpSize(248.dp, 216.dp),
                position = trayMenuPos,
            )
            Window(
                onCloseRequest = { isTrayMenuOpen = false },
                state = trayState,
                undecorated = true,
                transparent = true,
                resizable = false,
                alwaysOnTop = true,
                focusable = true,
                title = "Lumix Tray",
            ) {
                DisposableEffect(window) {
                    val listener = object : WindowFocusListener {
                        override fun windowGainedFocus(e: WindowEvent?) = Unit
                        override fun windowLostFocus(e: WindowEvent?) {
                            isTrayMenuOpen = false
                        }
                    }
                    window.addWindowFocusListener(listener)
                    window.toFront()
                    window.requestFocus()
                    onDispose { window.removeWindowFocusListener(listener) }
                }

                LumixDesktopTheme(activeTheme = uiState.activeTheme) {
                    val isConnected = uiState.vpnState is DesktopVpnState.Connected
                    Surface(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(6.dp),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shadowElevation = 8.dp,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            // Status header
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(if (isConnected) Color(0xFF4CE0A8) else MaterialTheme.colorScheme.outline),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isConnected) {
                                        uiState.selectedProfile?.name ?: "Подключено"
                                    } else {
                                        "Lumix · Отключено"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                            TrayMenuItemRow(
                                icon = if (isConnected) Icons.Rounded.Shield else Icons.Rounded.PowerSettingsNew,
                                label = if (isConnected) "Отключить VPN" else "Подключить VPN",
                                highlighted = true,
                                onClick = {
                                    isTrayMenuOpen = false
                                    viewModel.toggleConnection()
                                },
                            )

                            TrayMenuItemRow(
                                icon = if (isWindowVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.OpenInNew,
                                label = if (isWindowVisible) "Свернуть в трей" else "Открыть Lumix",
                                onClick = {
                                    isTrayMenuOpen = false
                                    isWindowVisible = !isWindowVisible
                                },
                            )

                            TrayMenuItemRow(
                                icon = Icons.AutoMirrored.Rounded.Logout,
                                label = "Выход",
                                isDestructive = true,
                                onClick = {
                                    isTrayMenuOpen = false
                                    viewModel.shutdown()
                                    exitApplication()
                                },
                            )
                        }
                    }
                }
            }
        }

        // Compact mobile-proportioned window (420x820) with smooth resizing
        val windowState = rememberWindowState(
            size = DpSize(420.dp, 820.dp),
            position = WindowPosition.Aligned(Alignment.Center),
        )

        Window(
            visible = isWindowVisible,
            onCloseRequest = {
                viewModel.shutdown()
                exitApplication()
            },
            state = windowState,
            title = "Lumix",
            icon = iconPainter,
            onPreviewKeyEvent = { event ->
                val primaryModifier = if (DesktopPlatform.isMacOs) (event.isMetaPressed || event.isCtrlPressed) else event.isCtrlPressed
                if (event.type == KeyEventType.KeyDown && primaryModifier) {
                    when (event.key) {
                        Key.K -> {
                            viewModel.toggleConnection()
                            true
                        }
                        Key.P -> {
                            viewModel.pingAll()
                            true
                        }
                        Key.R -> {
                            viewModel.refreshAllSubscriptions()
                            true
                        }
                        else -> false
                    }
                } else {
                    false
                }
            },
        ) {
            window.minimumSize = Dimension(380, 680)
            val reduceMotion = remember { app.querr.lumix.desktop.ui.detectDesktopReduceMotion() }
            val tileAnimsEnabled = isWindowVisible && !windowState.isMinimized && !reduceMotion
            CompositionLocalProvider(
                app.querr.lumix.desktop.ui.LocalTileAnimationsEnabled provides tileAnimsEnabled,
            ) {
                LumixDesktopApp(
                    viewModel = viewModel,
                    singBoxPath = singBoxPath,
                    xrayPath = xrayPath,
                )
            }
        }
    }
}

@Composable
private fun TrayMenuItemRow(
    icon: ImageVector,
    label: String,
    highlighted: Boolean = false,
    isDestructive: Boolean = false,
    onClick: () -> Unit,
) {
    val bg = when {
        highlighted -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f)
        else -> Color.Transparent
    }
    val tint = when {
        isDestructive -> MaterialTheme.colorScheme.error
        highlighted -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onSurface
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (highlighted) FontWeight.SemiBold else FontWeight.Medium,
            color = tint,
        )
    }
}
