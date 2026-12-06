package com.he.egress.core

import com.he.egress.vm.ProxyState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

object TunnelState {
    private val _state = MutableStateFlow(ProxyState.OFFLINE)
    val state: StateFlow<ProxyState> = _state

    fun set(s: ProxyState) { _state.value = s }
}
