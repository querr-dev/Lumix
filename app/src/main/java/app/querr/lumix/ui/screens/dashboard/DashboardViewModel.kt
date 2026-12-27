package app.querr.lumix.ui.screens.dashboard

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import app.querr.lumix.core.common.LumixDeepLinkCommand
import app.querr.lumix.core.common.LumixDeepLinkParser
import app.querr.lumix.core.network.AutoSelectExclusionRules
import app.querr.lumix.core.network.TvPairTarget
import app.querr.lumix.core.network.TvSyncClient
import app.querr.lumix.domain.model.RoutingMode
import app.querr.lumix.domain.model.ServerProfile
import app.querr.lumix.domain.model.Subscription
import app.querr.lumix.domain.model.TrafficStats
import app.querr.lumix.domain.model.VpnState
import app.querr.lumix.domain.repository.ImportResult
import app.querr.lumix.domain.repository.LumixRepository
import app.querr.lumix.vpn.state.VpnStateManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Immutable lightweight row model for smooth LazyColumn scrolling without per-frame allocations.
 */
@Immutable
data class ServerProfileUiItem(
    val id: String,
    val subscriptionId: String?,
    val name: String,
    val subtitle: String,
    val countryFlag: String?,
    val latencyMs: Int?,
    val canDelete: Boolean,
    val isExcludedFromAutoSelect: Boolean = false,
    val rawUri: String = "",
)

@Immutable
data class DashboardUiState(
    val vpnState: VpnState = VpnState.Disconnected,
    val trafficStats: TrafficStats = TrafficStats(),
    val selectedProfile: ServerProfile? = null,
    val activeSubscription: Subscription? = null,
    val subscriptions: List<Subscription> = emptyList(),
    val profileItems: List<ServerProfileUiItem> = emptyList(),
    val routingMode: RoutingMode = RoutingMode.BYPASS_RU_AND_LAN,
    val autoSelectFastest: Boolean = false,
    val isPinging: Boolean = false,
    val isRefreshing: Boolean = false,
    val isImporting: Boolean = false,
)

sealed interface DashboardEvent {
    data class ShowMessage(val message: String) : DashboardEvent
    data class RequestVpnStart(val profileId: String) : DashboardEvent
    data class RequestSilentVpnStart(val profileId: String) : DashboardEvent
    data object RequestVpnStop : DashboardEvent
}

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val repository: LumixRepository,
    private val vpnStateManager: VpnStateManager,
    private val tvSyncClient: TvSyncClient,
) : ViewModel() {

    private val isPinging = MutableStateFlow(false)
    private val isRefreshing = MutableStateFlow(false)
    private val isImporting = MutableStateFlow(false)

    private val _pendingTvTarget = MutableStateFlow<TvPairTarget?>(null)
    val pendingTvTarget: StateFlow<TvPairTarget?> = _pendingTvTarget

    private val _pendingDeepLinkImport = MutableStateFlow<LumixDeepLinkCommand.Import?>(null)
    val pendingDeepLinkImport: StateFlow<LumixDeepLinkCommand.Import?> = _pendingDeepLinkImport

    private val _isSendingToTv = MutableStateFlow(false)
    val isSendingToTv: StateFlow<Boolean> = _isSendingToTv

    private val _events = MutableSharedFlow<DashboardEvent>()
    val events: SharedFlow<DashboardEvent> = _events.asSharedFlow()

    private val dataFlow = combine(
        repository.observeSelectedProfile(),
        repository.observeSubscriptions(),
        repository.observeAllProfiles(),
        repository.observeSettings(),
    ) { selected, subs, profiles, settings ->
        val uiItems = profiles.map { p ->
            ServerProfileUiItem(
                id = p.id,
                subscriptionId = p.subscriptionId,
                name = p.name,
                subtitle = "${p.protocolBadge} · ${p.serverAddress}",
                countryFlag = p.countryFlag,
                latencyMs = p.latencyMs,
                canDelete = p.subscriptionId == null,
                rawUri = p.rawUri,
                isExcludedFromAutoSelect = AutoSelectExclusionRules.isExcluded(
                    profileId = p.id,
                    profileName = p.name,
                    excludedIds = settings.autoSelectExcludedIds,
                    forceIncludedIds = settings.autoSelectForceIncludedIds,
                ),
            )
        }
        val activeSub = selected?.subscriptionId?.let { subId ->
            subs.firstOrNull { it.id == subId }
        } ?: subs.firstOrNull()
        DataSnapshot(selected, activeSub, subs, uiItems, settings.routingMode, settings.autoSelectFastest)
    }.flowOn(Dispatchers.Default)

    private val busyFlow = combine(isPinging, isRefreshing, isImporting) { pinging, refreshing, importing ->
        Triple(pinging, refreshing, importing)
    }

    val trafficStats: StateFlow<TrafficStats> = vpnStateManager.trafficStats

    val uiState: StateFlow<DashboardUiState> = combine(
        vpnStateManager.vpnState,
        dataFlow,
        busyFlow,
    ) { vpnState, data, busy ->
        DashboardUiState(
            vpnState = vpnState,
            selectedProfile = data.selectedProfile,
            activeSubscription = data.activeSubscription,
            subscriptions = data.subscriptions,
            profileItems = data.profileItems,
            routingMode = data.routingMode,
            autoSelectFastest = data.autoSelectFastest,
            isPinging = busy.first,
            isRefreshing = busy.second,
            isImporting = busy.third,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DashboardUiState(),
    )

    init {
        runStartupActions()
    }

    private var lastAutoPingAtMillis: Long = 0L

    private fun runStartupActions() {
        viewModelScope.launch {
            val settings = repository.observeSettings().first()
            if (settings.subUpdateOnAppOpen) {
                isRefreshing.value = true
                repository.refreshAllSubscriptions()
                isRefreshing.value = false
            }
            if (settings.pingOnAppOpen || settings.autoSelectFastest) {
                isPinging.value = true
                repository.pingProfiles(autoSelectBest = settings.autoSelectFastest)
                lastAutoPingAtMillis = System.currentTimeMillis()
                isPinging.value = false
            }
            if (settings.connectOnAppOpen) {
                val refreshedSettings = repository.observeSettings().first()
                val targetId = refreshedSettings.selectedProfileId
                if (targetId != null && vpnStateManager.vpnState.value is VpnState.Disconnected) {
                    _events.emit(DashboardEvent.RequestSilentVpnStart(targetId))
                }
            }
        }
    }

    fun onToggleConnection() {
        viewModelScope.launch {
            val state = uiState.value
            when (state.vpnState) {
                is VpnState.Connected, is VpnState.Connecting -> {
                    _events.emit(DashboardEvent.RequestVpnStop)
                }
                else -> {
                    if (state.autoSelectFastest) {
                        val current = state.selectedProfile
                        val isStale = (System.currentTimeMillis() - lastAutoPingAtMillis) > AUTO_PING_STALE_MS
                        val needsFreshPing = current == null ||
                            current.latencyMs == null ||
                            current.latencyMs < 0 ||
                            isStale

                        if (needsFreshPing && state.profileItems.isNotEmpty()) {
                            _events.emit(DashboardEvent.ShowMessage("Поиск самого быстрого сервера…"))
                            isPinging.value = true
                            val best = repository.pingProfiles(autoSelectBest = true)
                            lastAutoPingAtMillis = System.currentTimeMillis()
                            isPinging.value = false

                            if (best != null) {
                                _events.emit(DashboardEvent.RequestVpnStart(best.id))
                                return@launch
                            } else {
                                val fallback = state.selectedProfile ?: state.profileItems.firstOrNull()?.let {
                                    repository.getProfileById(it.id)
                                }
                                if (fallback != null) {
                                    _events.emit(
                                        DashboardEvent.ShowMessage("Ни один сервер не ответил на пинг, пробуем ${fallback.name}"),
                                    )
                                    _events.emit(DashboardEvent.RequestVpnStart(fallback.id))
                                } else {
                                    _events.emit(DashboardEvent.ShowMessage("Нет доступных серверов"))
                                }
                                return@launch
                            }
                        }
                    }

                    val profile = state.selectedProfile
                    if (profile == null) {
                        _events.emit(DashboardEvent.ShowMessage("Добавьте и выберите сервер для подключения"))
                    } else {
                        _events.emit(DashboardEvent.RequestVpnStart(profile.id))
                    }
                }
            }
        }
    }

    fun onEnableAutoSelectFastest() {
        if (isPinging.value) return
        viewModelScope.launch {
            repository.setAutoSelectFastest(true)
            isPinging.value = true
            val best = repository.pingProfiles(autoSelectBest = true)
            lastAutoPingAtMillis = System.currentTimeMillis()
            isPinging.value = false

            if (best != null) {
                _events.emit(
                    DashboardEvent.ShowMessage("Автовыбор: ${best.name} (${best.latencyMs} мс)"),
                )
                if (uiState.value.vpnState is VpnState.Connected) {
                    _events.emit(DashboardEvent.RequestVpnStart(best.id))
                }
            } else {
                _events.emit(
                    DashboardEvent.ShowMessage("Автовыбор включён, но ни один сервер не ответил на пинг"),
                )
            }
        }
    }

    fun onRoutingModeSelected(mode: RoutingMode) {
        viewModelScope.launch {
            repository.setRoutingMode(mode)
            val current = uiState.value
            if (current.vpnState is VpnState.Connected && current.selectedProfile != null) {
                _events.emit(DashboardEvent.RequestVpnStart(current.selectedProfile.id))
            }
        }
    }

    fun onSelectProfileId(profileId: String) {
        viewModelScope.launch {
            repository.selectProfile(profileId)
            if (uiState.value.vpnState is VpnState.Connected) {
                _events.emit(DashboardEvent.RequestVpnStart(profileId))
            }
        }
    }

    fun onQrPayloadScanned(rawPayload: String) {
        val tvTarget = TvPairTarget.parse(rawPayload)
        if (tvTarget != null) {
            _pendingTvTarget.value = tvTarget
            return
        }
        if (LumixDeepLinkParser.isLumixUri(rawPayload)) {
            handleLumixDeepLink(rawPayload)
            return
        }
        onImportFromText(rawPayload)
    }

    fun handleLumixDeepLink(rawUri: String) {
        val cmd = LumixDeepLinkParser.parse(rawUri)
        if (cmd == null) {
            viewModelScope.launch { _events.emit(DashboardEvent.ShowMessage("Нераспознанная ссылка lumix://")) }
            return
        }
        when (cmd) {
            is LumixDeepLinkCommand.Import -> {
                _pendingDeepLinkImport.value = cmd
            }
            is LumixDeepLinkCommand.Connect -> {
                viewModelScope.launch {
                    val state = uiState.value
                    val profileName = cmd.profileName
                    if (profileName != null) {
                        val matched = state.profileItems.firstOrNull {
                            it.name.equals(profileName, ignoreCase = true)
                        } ?: state.profileItems.firstOrNull {
                            it.name.contains(profileName, ignoreCase = true)
                        }
                        if (matched != null) {
                            repository.selectProfile(matched.id)
                            _events.emit(DashboardEvent.RequestVpnStart(matched.id))
                        } else {
                            _events.emit(DashboardEvent.ShowMessage("Профиль «$profileName» не найден"))
                        }
                    } else if (state.vpnState !is VpnState.Connected && state.vpnState !is VpnState.Connecting) {
                        onToggleConnection()
                    }
                }
            }
            LumixDeepLinkCommand.Disconnect -> {
                viewModelScope.launch {
                    if (uiState.value.vpnState is VpnState.Connected || uiState.value.vpnState is VpnState.Connecting) {
                        _events.emit(DashboardEvent.RequestVpnStop)
                    }
                }
            }
            LumixDeepLinkCommand.Toggle -> onToggleConnection()
            is LumixDeepLinkCommand.SetMode -> {
                viewModelScope.launch {
                    val label = if (cmd.mode == "tun") "VPN (TUN)" else "Прокси (на Android используется системный VPN)"
                    _events.emit(DashboardEvent.ShowMessage("Режим: $label"))
                }
            }
        }
    }

    fun onConfirmDeepLinkImport() {
        val pending = _pendingDeepLinkImport.value ?: return
        _pendingDeepLinkImport.value = null
        onImportFromText(rawText = pending.url, customName = pending.name)
    }

    fun onDismissDeepLinkImport() {
        _pendingDeepLinkImport.value = null
    }

    fun onDismissTvTransfer() {
        _pendingTvTarget.value = null
    }

    fun onConfirmSendToTv(url: String, name: String?) {
        val target = _pendingTvTarget.value ?: return
        if (_isSendingToTv.value) return
        viewModelScope.launch {
            _isSendingToTv.value = true
            tvSyncClient.sendToTv(target, url, name)
                .onSuccess {
                    _pendingTvTarget.value = null
                    _events.emit(DashboardEvent.ShowMessage("Подписка успешно отправлена на Android TV!"))
                }
                .onFailure { error ->
                    _events.emit(
                        DashboardEvent.ShowMessage(error.message ?: "Не удалось отправить подписку на ТВ"),
                    )
                }
            _isSendingToTv.value = false
        }
    }

    fun onImportFromText(rawText: String, customName: String? = null) {
        if (isImporting.value) return
        viewModelScope.launch {
            isImporting.value = true
            repository.importFromText(rawText, customName)
                .onSuccess { result ->
                    val message = when (result) {
                        is ImportResult.SubscriptionImported ->
                            "Подписка «${result.subscription.name}» добавлена (${result.profilesCount} серв.)"
                        is ImportResult.ProfilesImported ->
                            "Импортировано серверов: ${result.profiles.size}"
                    }
                    _events.emit(DashboardEvent.ShowMessage(message))
                }
                .onFailure { error ->
                    _events.emit(
                        DashboardEvent.ShowMessage(error.message ?: "Ошибка импорта"),
                    )
                }
            isImporting.value = false
        }
    }

    fun onRefreshSubscription(subscriptionId: String) {
        if (isRefreshing.value) return
        viewModelScope.launch {
            isRefreshing.value = true
            repository.refreshSubscription(subscriptionId)
                .onSuccess { count ->
                    _events.emit(DashboardEvent.ShowMessage("Подписка обновлена: $count серверов"))
                }
                .onFailure { error ->
                    _events.emit(DashboardEvent.ShowMessage(error.message ?: "Не удалось обновить подписку"))
                }
            isRefreshing.value = false
        }
    }

    fun onRenameSubscription(subscriptionId: String, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            repository.renameSubscription(subscriptionId, trimmed)
            _events.emit(DashboardEvent.ShowMessage("Подписка переименована"))
        }
    }

    fun onDeleteSubscription(subscriptionId: String) {
        viewModelScope.launch {
            repository.deleteSubscription(subscriptionId)
            _events.emit(DashboardEvent.ShowMessage("Подписка удалена"))
        }
    }

    fun onDeleteProfile(profileId: String) {
        viewModelScope.launch {
            repository.deleteProfile(profileId)
            _events.emit(DashboardEvent.ShowMessage("Профиль удалён"))
        }
    }

    fun onToggleAutoSelectExclusion(profileId: String, profileName: String) {
        viewModelScope.launch {
            val nowExcluded = repository.toggleAutoSelectExclusion(profileId, profileName)
            val msg = if (nowExcluded) {
                "Исключён из автовыбора: $profileName"
            } else {
                "Возвращён в автовыбор: $profileName"
            }
            _events.emit(DashboardEvent.ShowMessage(msg))
        }
    }

    fun onPingAll(subscriptionId: String? = null, autoSelectBest: Boolean = false) {
        if (isPinging.value) return
        viewModelScope.launch {
            if (vpnStateManager.vpnState.value is VpnState.Connected || vpnStateManager.vpnState.value is VpnState.Connecting) {
                val settings = repository.observeSettings().first()
                if (settings.pingType == app.querr.lumix.data.local.datastore.PingType.PROXY_GET ||
                    settings.pingType == app.querr.lumix.data.local.datastore.PingType.PROXY_HEAD
                ) {
                    _events.emit(DashboardEvent.ShowMessage("Отключите VPN для точной проверки серверов"))
                    return@launch
                }
            }
            isPinging.value = true
            val best = repository.pingProfiles(
                subscriptionId = subscriptionId,
                autoSelectBest = autoSelectBest,
            )
            isPinging.value = false
            val msg = when {
                best == null -> "Нет доступных серверов"
                autoSelectBest -> "Выбран лучший узел: ${best.name} (${best.latencyMs} мс)"
                else -> "Пинг завершён. Лучший: ${best.name} (${best.latencyMs} мс)"
            }
            _events.emit(DashboardEvent.ShowMessage(msg))
        }
    }

    private data class DataSnapshot(
        val selectedProfile: ServerProfile?,
        val activeSubscription: Subscription?,
        val subscriptions: List<Subscription>,
        val profileItems: List<ServerProfileUiItem>,
        val routingMode: RoutingMode,
        val autoSelectFastest: Boolean,
    )

    companion object {
        private const val AUTO_PING_STALE_MS = 3 * 60 * 1_000L
    }
}
