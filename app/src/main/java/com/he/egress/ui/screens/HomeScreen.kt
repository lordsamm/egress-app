package com.he.egress.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.he.egress.ui.components.ActionPill
import com.he.egress.ui.components.ConnectionRing
import com.he.egress.ui.components.StatCard
import com.he.egress.ui.theme.C
import com.he.egress.vm.LocationState
import com.he.egress.vm.MainViewModel
import com.he.egress.vm.ProxyState

@Composable
fun HomeScreen(vm: MainViewModel, onNav: (String) -> Unit) {
    val state by vm.ui.collectAsState()
    val haptic = LocalHapticFeedback.current

    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(C.Bg0, C.Bg1)))) {
        Box(
            Modifier
                .size(340.dp)
                .offset(x = 140.dp, y = (-100).dp)
                .blur(70.dp)
                .background(
                    Brush.radialGradient(listOf(C.Primary.copy(alpha = 0.35f), Color.Transparent)),
                    CircleShape
                )
        )
        Box(
            Modifier
                .size(280.dp)
                .align(Alignment.BottomStart)
                .offset(x = (-120).dp, y = 120.dp)
                .blur(70.dp)
                .background(
                    Brush.radialGradient(listOf(C.Cyan.copy(alpha = 0.28f), Color.Transparent)),
                    CircleShape
                )
        )

        Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 20.dp)) {
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("egress", style = MaterialTheme.typography.titleLarge, color = C.TextHi, fontWeight = FontWeight.Black)
                Spacer(Modifier.weight(1f))
                IconButton(onClick = {
                    haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                    vm.refreshMockGrant()
                }) {
                    Icon(Icons.Rounded.Refresh, null, tint = C.TextMid)
                }
            }

            Spacer(Modifier.height(16.dp))

            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                ConnectionRing(
                    proxy = state.proxy,
                    loc = state.location,
                    onTap = { vm.toggleProxy() }
                )
            }

            Spacer(Modifier.height(16.dp))

            Text(
                state.activeProfile?.name ?: "no identity selected",
                style = MaterialTheme.typography.titleMedium,
                color = C.TextHi,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
            Text(
                state.activeProfile?.summary ?: "create an identity to begin",
                style = MaterialTheme.typography.bodyMedium,
                color = C.TextLo,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )

            state.proxyError?.let { err ->
                Spacer(Modifier.height(8.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(C.Error.copy(alpha = 0.15f))
                        .padding(10.dp)
                ) {
                    Text(err, color = C.Error, fontSize = 12.sp)
                }
            }

            Spacer(Modifier.height(20.dp))

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard(
                    "proxy",
                    when (state.proxy) {
                        ProxyState.CONNECTED -> "up"
                        ProxyState.CONNECTING -> "..."
                        ProxyState.ERROR -> "err"
                        ProxyState.OFFLINE -> "off"
                    },
                    Modifier.weight(1f),
                    accent = C.Cyan
                )
                StatCard(
                    "location",
                    if (state.location == LocationState.ARMED) "on" else "off",
                    Modifier.weight(1f),
                    accent = C.Primary
                )
            }

            Spacer(Modifier.height(16.dp))

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Brush.horizontalGradient(listOf(C.Primary, C.PrimaryDim)))
                        .clickable { vm.toggleProxy() }
                        .padding(vertical = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        when (state.proxy) {
                            ProxyState.CONNECTED -> "disconnect"
                            ProxyState.CONNECTING -> "connecting..."
                            else -> "connect proxy"
                        },
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
                Box(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(C.SurfaceHi)
                        .clickable { vm.toggleLocation() }
                        .padding(vertical = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        if (state.location == LocationState.ARMED) "disarm loc" else "arm loc",
                        color = C.TextHi,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(Modifier.weight(1f))

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ActionPill(Icons.Rounded.Dns, "identities", Modifier.weight(1f)) { onNav("profiles") }
                ActionPill(Icons.Rounded.Map, "location", Modifier.weight(1f)) { onNav("location") }
                ActionPill(Icons.Rounded.Apps, "apps", Modifier.weight(1f)) { onNav("apps") }
                ActionPill(Icons.Rounded.Info, "log", Modifier.weight(1f)) { onNav("log") }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}
