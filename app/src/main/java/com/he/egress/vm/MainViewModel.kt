package com.he.egress.vm

import android.annotation.SuppressLint
import android.app.Application
import android.content.Intent
import android.location.LocationManager
import android.net.VpnService
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.he.egress.core.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class ProxyState { OFFLINE, CONNECTING, CONNECTED, KILLED, ERROR }
enum class LocationState { IDLE, ARMING, ARMED, ERROR }

data class UiState(
    val profiles: List<IdentityProfile> = emptyList(),
    val activeProfile: IdentityProfile? = null,
    val proxy: ProxyState = ProxyState.OFFLINE,
    val location: LocationState = LocationState.IDLE,
    val exitIp: String = "—",
    val proxyCity: String? = null,
    val latencyMs: Long = 0,
    val mockAppGranted: Boolean = false,
    val vpnPrepareIntent: Intent? = null,
    val proxyError: String? = null,
    val realLat: Double? = null,
    val realLon: Double? = null,
    val realLocationError: String? = null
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
        fetchRealLocation()

        viewModelScope.launch {
            TunnelState.state.collect { proxyState ->
                _ui.value = _ui.value.copy(proxy = proxyState)

                if (proxyState == ProxyState.CONNECTED) {
                    pingProxy(_ui.value.activeProfile)
                }

                if (proxyState == ProxyState.KILLED) {
                    if (_ui.value.location == LocationState.ARMED || _ui.value.location == LocationState.ARMING) {
                        MockLocationArmer.disarm(getApplication())
                        _ui.value = _ui.value.copy(location = LocationState.IDLE)
                    }
                    _ui.value = _ui.value.copy(proxyError = "Kill Switch Engaged. Auto-probing...")
                    
                    // AUTO-PROBE LOOP
                    viewModelScope.launch(Dispatchers.IO) {
                        while (TunnelState.state.value == ProxyState.KILLED) {
                            kotlinx.coroutines.delay(15_000) // Wait 15s
                            if (TunnelState.state.value != ProxyState.KILLED) break
                            
                            val profile = _ui.value.activeProfile ?: break
                            val proxyConfig = profile.proxy ?: break
                            
                            val health = HealthChecker.checkProxy(proxyConfig)
                            if (health.ok) {
      cat > app/src/main/java/com/he/egress/vm/MainViewModel.kt << 'EOF'
package com.he.egress.vm

import android.annotation.SuppressLint
import android.app.Application
import android.content.Intent
import android.location.LocationManager
import android.net.VpnService
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.he.egress.core.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class ProxyState { OFFLINE, CONNECTING, CONNECTED, KILLED, ERROR }
enum class LocationState { IDLE, ARMING, ARMED, ERROR }

data class UiState(
    val profiles: List<IdentityProfile> = emptyList(),
    val activeProfile: IdentityProfile? = null,
    val proxy: ProxyState = ProxyState.OFFLINE,
    val location: LocationState = LocationState.IDLE,
    val exitIp: String = "—",
    val proxyCity: String? = null,
    val latencyMs: Long = 0,
    val mockAppGranted: Boolean = false,
    val vpnPrepareIntent: Intent? = null,
    val proxyError: String? = null,
    val realLat: Double? = null,
    val realLon: Double? = null,
    val realLocationError: String? = null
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
        fetchRealLocation()

        viewModelScope.launch {
            TunnelState.state.collect { proxyState ->
                _ui.value = _ui.value.copy(proxy = proxyState)

                if (proxyState == ProxyState.CONNECTED) {
                    pingProxy(_ui.value.activeProfile)
                }

                if (proxyState == ProxyState.KILLED) {
                    if (_ui.value.location == LocationState.ARMED || _ui.value.location == LocationState.ARMING) {
                        MockLocationArmer.disarm(getApplication())
                        _ui.value = _ui.value.copy(location = LocationState.IDLE)
                    }
                    _ui.value = _ui.value.copy(proxyError = "Kill Switch Engaged. Auto-probing...")
                    
                    // AUTO-PROBE LOOP
                    viewModelScope.launch(Dispatchers.IO) {
                        while (TunnelState.state.value == ProxyState.KILLED) {
                            kotlinx.coroutines.delay(15_000) // Wait 15s
                            if (TunnelState.state.value != ProxyState.KILLED) break
                            
                            val profile = _ui.value.activeProfile ?: break
                            val proxyConfig = profile.proxy ?: break
                            
                            val health = HealthChecker.checkProxy(proxyConfig)
                            if (health.ok) {
                                withContext(Dispatchers.Main) {
                                    _ui.value = _ui.value.copy(proxyError = "Proxy restored. Reconnecting...")
                                    stopProxy()
                                    kotlinx.coroutines.delay(500)
                                    requestProxyStart()
                                }
                                break
                            }
                        }
                    }
                }

                if ((proxyState == ProxyState.ERROR || proxyState == ProxyState.OFFLINE) 
                    && (_ui.value.location == LocationState.ARMED || _ui.value.location == LocationState.ARMING)) {
                    MockLocationArmer.disarm(getApplication())
                    _ui.value = _ui.value.copy(location = LocationState.IDLE)
                }
                
                if (proxyState == ProxyState.OFFLINE) {
                    fetchRealLocation()
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun fetchRealLocation() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val lm = getApplication<Application>().getSystemService(Application.LOCATION_SERVICE) as LocationManager
                val provider = lm.getBestProvider(android.location.Criteria(), true)
                val loc = if (provider != null) lm.getLastKnownLocation(provider) else null
                if (loc != null) {
                    _ui.value = _ui.value.copy(realLat = loc.latitude, realLon = loc.longitude, realLocationError = null)
                } else {
                    _ui.value = _ui.value.copy(realLocationError = "Location unavailable")
                }
            } catch (e: SecurityException) {
                _ui.value = _ui.value.copy(realLocationError = "Permission denied")
            } catch (e: Exception) {
                _ui.value = _ui.value.copy(realLocationError = "GPS error")
            }
        }
    }

    fun pingProxy(profile: IdentityProfile?) {
        val p = profile ?: return
        val proxyConfig = p.proxy ?: return
        viewModelScope.launch {
            val res = HealthChecker.checkProxy(proxyConfig)
            if (res.ok) {
                _ui.value = _ui.value.copy(exitIp = res.ip ?: "—", proxyCity = res.city ?: res.country ?: "—")
            }
        }
    }

    fun refreshMockGrant() {
        _ui.value = _ui.value.copy(mockAppGranted = MockLocationArmer.isSelectedAsMockApp(getApplication()))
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
        _ui.value = _ui.value.copy(profiles = list, activeProfile = if (_ui.value.activeProfile?.id == p.id) p else _ui.value.activeProfile)
    }

    fun deleteProfile(p: IdentityProfile) {
        val list = _ui.value.profiles.filterNot { it.id == p.id }
        store.saveAll(list)
        val active = if (_ui.value.activeProfile?.id == p.id) list.firstOrNull() else _ui.value.activeProfile
        store.activeId = active?.id
        _ui.value = _ui.value.copy(profiles = list, activeProfile = active)
    }

    fun toggleProxy() {
        when (_ui.value.proxy) {
            ProxyState.CONNECTED, ProxyState.CONNECTING -> stopProxy()
            ProxyState.KILLED, ProxyState.ERROR -> {
                stopProxy()
                viewModelScope.launch {
                    kotlinx.coroutines.delay(300)
                    requestProxyStart()
                }
            }
            else -> requestProxyStart()
        }
    }

    private fun requestProxyStart() {
        val profile = _ui.value.activeProfile ?: return
        if (!profile.hasProxy) { _ui.value = _ui.value.copy(proxyError = "no proxy configured"); return }
        if (profile.appAllowlist.isEmpty()) { _ui.value = _ui.value.copy(proxyError = "pick at least one app first"); return }
        _ui.value = _ui.value.copy(proxyError = null)

        val prepare = VpnService.prepare(getApplication())
        if (prepare != null) {
            _ui.value = _ui.value.copy(vpnPrepareIntent = prepare)
            return
        }
        doStartProxy(profile.id)
    }

    fun onVpnPermissionResult(granted: Boolean) {
        _ui.value = _ui.value.copy(vpnPrepareIntent = null)
        if (!granted) { _ui.value = _ui.value.copy(proxyError = "vpn permission denied"); return }
        doStartProxy(_ui.value.activeProfile?.id ?: return)
    }

    private fun doStartProxy(profileId: String) {
        val app = getApplication<Application>()
        val intent = Intent(app, EgressVpnService::class.java).apply {
            action = EgressVpnService.ACTION_START
            putExtra(EgressVpnService.EXTRA_PROFILE_ID, profileId)
        }
        ContextCompat.startForegroundService(app, intent)
        TunnelState.set(ProxyState.CONNECTING)
    }

    private fun stopProxy() {
        val app = getApplication<Application>()
        val intent = Intent(app, EgressVpnService::class.java).apply { action = EgressVpnService.ACTION_STOP }
        app.startService(intent)
        TunnelState.set(ProxyState.OFFLINE)
    }

    fun clearVpnIntent() { _ui.value = _ui.value.copy(vpnPrepareIntent = null) }

    fun toggleLocation() {
        val app = getApplication<Application>()
        val loc = _ui.value.activeProfile?.location ?: return
        if (!loc.hasCoords) return
        
        when (_ui.value.location) {
            LocationState.ARMED, LocationState.ARMING -> {
                MockLocationArmer.disarm(app)
                _ui.value = _ui.value.copy(location = LocationState.IDLE)
                fetchRealLocation()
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
