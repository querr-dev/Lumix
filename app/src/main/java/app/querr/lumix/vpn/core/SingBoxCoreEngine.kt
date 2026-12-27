package app.querr.lumix.vpn.core

import android.content.Context
import android.net.ConnectivityManager
import android.os.ParcelFileDescriptor
import android.util.Log
import com.hiddify.core.libbox.CommandServer
import com.hiddify.core.libbox.Libbox
import com.hiddify.core.libbox.OverrideOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Native sing-box engine wired directly to `com.hiddify.core.libbox` (`app/libs/hiddify-core.aar`).
 */
@Singleton
class SingBoxCoreEngine @Inject constructor() : VpnCoreEngine {

    private val running = AtomicBoolean(false)
    private var commandServer: CommandServer? = null
    private var activeNetworkCallback: ConnectivityManager.NetworkCallback? = null
    private var activeConnectivityManager: ConnectivityManager? = null

    override suspend fun start(
        context: Context,
        tunFd: ParcelFileDescriptor,
        configJson: String,
        protectSocket: (Int) -> Boolean,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            LibboxRuntime.enterVpnMode()
            stopInternal(clearVpnFlag = false)

            val workDir = LibboxRuntime.ensureInitialized(context)
            File(workDir, "config.json").writeText(configJson)

            // Validate configuration before starting
            Libbox.checkConfig(configJson)

            val connectivityManager =
                context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            activeConnectivityManager = connectivityManager

            val handler = LibboxRuntime.createNoOpHandler(
                tag = TAG,
                onStop = { stopInternal(clearVpnFlag = true) },
            )

            val platformInterface = LibboxRuntime.createPlatformInterface(
                tag = TAG,
                connectivityManager = connectivityManager,
                tunFd = tunFd,
                protectSocket = protectSocket,
                onNetworkCallbackChanged = { newCallback ->
                    if (newCallback == null) {
                        unregisterNetworkCallback()
                    } else {
                        unregisterNetworkCallback()
                        activeNetworkCallback = newCallback
                    }
                },
            )

            val server = Libbox.newCommandServer(handler, platformInterface)
            commandServer = server
            server.start()
            server.startOrReloadService(configJson, OverrideOptions())

            running.set(true)
            Log.i(TAG, "sing-box native service started successfully (fd=${tunFd.fd})")
            Unit
        }.onFailure { error ->
            Log.e(TAG, "Failed to start sing-box", error)
            stopInternal(clearVpnFlag = true)
        }
    }

    override suspend fun stop() = withContext(Dispatchers.IO) {
        stopInternal(clearVpnFlag = true)
    }

    override fun isRunning(): Boolean = running.get()

    private fun unregisterNetworkCallback() {
        val cb = activeNetworkCallback
        val cm = activeConnectivityManager
        activeNetworkCallback = null
        if (cb != null && cm != null) {
            runCatching { cm.unregisterNetworkCallback(cb) }
        }
    }

    private fun stopInternal(clearVpnFlag: Boolean) {
        unregisterNetworkCallback()
        val server = commandServer
        commandServer = null
        if (server != null) {
            LibboxRuntime.closeServerQuietly(server, "sing-box")
        }
        running.set(false)
        if (clearVpnFlag) {
            LibboxRuntime.exitVpnMode()
        }
    }

    companion object {
        private const val TAG = "SingBoxCoreEngine"
    }
}
