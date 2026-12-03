package com.he.egress.ui.screens

import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.he.egress.ui.theme.C
import com.he.egress.vm.MainViewModel

data class AppEntry(val packageName: String, val label: String, val icon: android.graphics.Bitmap)

@Composable
fun AppPickerScreen(vm: MainViewModel) {
    val ctx = LocalContext.current
    val state by vm.ui.collectAsState()
    val profile = state.activeProfile
    val selected = remember(profile) { mutableStateOf(profile?.appAllowlist ?: emptySet()) }
    val apps = remember {
        val pm = ctx.packageManager
        val intent = Intent(Intent.ACTION_MAIN, null).addCategory(Intent.CATEGORY_LAUNCHER)
        pm.queryIntentActivities(intent, 0)
            .asSequence()
            .filter { it.activityInfo.packageName != ctx.packageName }
            .mapNotNull {
                runCatching {
                    AppEntry(
                        it.activityInfo.packageName,
                        it.loadLabel(pm).toString(),
                        it.loadIcon(pm).toBitmap(96, 96)
                    )
                }.getOrNull()
            }
            .sortedBy { it.label.lowercase() }
            .toList()
    }

    LaunchedEffect(selected.value) {
        if (profile != null && profile.appAllowlist != selected.value) {
            vm.updateAllowlist(profile, selected.value)
        }
    }

    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(C.Bg0, C.Bg1)))) {
        Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 20.dp)) {
            Spacer(Modifier.height(8.dp))
            Text("apps", style = MaterialTheme.typography.headlineLarge, color = C.TextHi)
            Text("deny by default · tick an app to route it through the proxy",
                color = C.TextLo, fontSize = 12.sp)
            Spacer(Modifier.height(6.dp))
            Text("${selected.value.size} routed · ${apps.size - selected.value.size} direct",
                color = C.TextMid, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            if (profile == null) {
                Text("select an identity first.", color = C.TextLo)
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(apps, key = { it.packageName }) { app ->
                        AppRow(
                            app = app,
                            checked = app.packageName in selected.value,
                            onToggle = { on ->
                                selected.value = if (on) selected.value + app.packageName
                                                  else selected.value - app.packageName
                            }
                        )
                    }
                    item { Spacer(Modifier.height(24.dp)) }
                }
            }
        }
    }
}

@Composable
private fun AppRow(app: AppEntry, checked: Boolean, onToggle: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (checked) C.Primary.copy(alpha = 0.12f) else Color.Transparent)
            .clickable { onToggle(!checked) }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(app.icon.asImageBitmap(), null, Modifier.size(36.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(app.label, color = C.TextHi, fontSize = 14.sp)
            Text(app.packageName, color = C.TextLo, fontSize = 10.sp)
        }
        if (!checked) Icon(Icons.Rounded.Lock, null, tint = C.TextLo, modifier = Modifier.size(14.dp))
        Switch(
            checked = checked, onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White, checkedTrackColor = C.Primary,
                uncheckedThumbColor = C.TextLo, uncheckedTrackColor = C.Surface
            )
        )
    }
}
