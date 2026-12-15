package app.querr.lumix.vpn

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.VpnService
import app.querr.lumix.data.local.datastore.SettingsDataStore
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Starts Lumix VPN automatically after device boot ONLY if the user explicitly enabled
 * «Автозапуск при загрузке» in Settings and VPN permission was already granted.
 */
@AndroidEntryPoint
class BootCompletedReceiver : BroadcastReceiver() {

    @Inject lateinit var settingsDataStore: SettingsDataStore

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_LOCKED_BOOT_COMPLETED) {
            return
        }

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val settings = settingsDataStore.settingsFlow.first()
                if (!settings.autoConnectOnBoot) return@launch
                val profileId = settings.selectedProfileId?.takeIf { it.isNotBlank() } ?: return@launch
                if (VpnService.prepare(appContext) == null) {
                    LumixVpnService.start(appContext, profileId)
                }
            } catch (_: Throwable) {
                // Never crash on boot
            } finally {
                pendingResult.finish()
            }
        }
    }
}
