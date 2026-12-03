package com.he.egress.vm

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.he.egress.core.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class ProxyState { OFFLINE, CONNECTING, CONNECTED, ERROR }
enum class LocationState { IDLE, ARMING, ARMED, ERROR }

data class UiState(
    val profiles: List<IdentityProfile> = emptyList(),
    val activeProfile: IdentityProfile? = null,
    val proxy: ProxyState = ProxyState.OFFLINE,
    val location: LocationState = LocationState.IDLE,
    val exitIp: String = "—",
    val exitCountry: String = "—",
    val latencyMs: Long = 0,
    val mockAppGranted: Boolean = false
)

class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val store = ProfileStore(app)
    private val _ui = MutableStateFlow(UiState())
    val ui: StateFlow<UiState> = _ui.asStateFlow()

    init {
        RegionCatalog.load(app)
        val saved = store.loadAll()
        val active = saved.firstOrNull { it.id == store.activeId } ?: saved.firstOrNull()
        _ui.value = _ui.value.copy(
            profiles = saved,
            activeProfile = active,
            mockAppGranted = MockLocationArmer.isSelectedAsMockApp(app)
        )
    }

    fun refreshMockGrant() {
        _ui.value = _ui.value.copy(
            mockAppGranted = MockLocationArmer.isSelectedAsMockApp(getApplication())
        )
    }

    fun selectProfile(p: IdentityProfile) {
        store.activeId = p.id
        _ui.value = _ui.value.copy(activeProfile = p)
    }

    fun saveProfile(p: IdentityProfile) {
        val list = _ui.value.profiles.toMutableList()
        val i = list.indexOfFirst { it.id == p.id }
        if (i >= 0) list[i] = p else list.add(p)
        store.saveAll(list)
        _ui.value = _ui.value.copy(
            profiles = list,
            activeProfile = if (_ui.value.activeProfile?.id == p.id) p else _ui.value.activeProfile
        )
    }

    fun deleteProfile(p: IdentityProfile) {
        val list = _ui.value.profiles.filterNot { it.id == p.id }
        store.saveAll(list)
        val active = if (_ui.value.activeProfile?.id == p.id) list.firstOrNull() else _ui.value.activeProfile
        store.activeId = active?.id
        _ui.value = _ui.value.copy(profiles = list, activeProfile = active)
    }

    fun pingProxy() {
        val p = _ui.value.activeProfile ?: return
        if (!p.hasProxy) return
        viewModelScope.launch {
            _ui.value = _ui.value.copy(proxy = ProxyState.CONNECTING)
            val res = HealthChecker.checkDirect()
            _ui.value = _ui.value.copy(
                proxy = if (res.ok) ProxyState.CONNECTED else ProxyState.ERROR,
                exitIp = res.ip ?: "—",
                exitCountry = res.country ?: "—",
                latencyMs = res.ms
            )
        }
    }

    fun toggleLocation() {
        val app = getApplication<Application>()
        val p = _ui.value.activeProfile ?: return
        val loc = p.location ?: return
        if (!loc.hasCoords) return
        when (_ui.value.location) {
            LocationState.ARMED, LocationState.ARMING -> {
                MockLocationArmer.disarm(app)
                _ui.value = _ui.value.copy(location = LocationState.IDLE)
            }
            else -> {
                if (!MockLocationArmer.isSelectedAsMockApp(app)) {
                    _ui.value = _ui.value.copy(location = LocationState.ERROR, mockAppGranted = false)
                    return
                }
                _ui.value = _ui.value.copy(location = LocationState.ARMING)
                MockLocationArmer.arm(app, loc.latitude, loc.longitude, loc.label)
                _ui.value = _ui.value.copy(location = LocationState.ARMED)
            }
        }
    }

    fun updateActiveLocation(lat: Double, lon: Double, city: String, country: String, tz: String) {
        val p = _ui.value.activeProfile ?: return
        val updated = p.copy(location = LocationConfig(lat, lon, city, country, tz))
        saveProfile(updated)
        if (_ui.value.location == LocationState.ARMED) {
            val app = getApplication<Application>()
            MockLocationArmer.disarm(app)
            MockLocationArmer.arm(app, lat, lon, city)
        }
    }

    fun updateAllowlist(profile: IdentityProfile, packages: Set<String>) {
        saveProfile(profile.copy(appAllowlist = packages))
    }
}
