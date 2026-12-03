package com.he.egress.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.he.egress.core.IdentityProfile
import com.he.egress.core.ProxyConfig
import com.he.egress.core.ProxyType
import com.he.egress.ui.components.GlassCard
import com.he.egress.ui.theme.C
import com.he.egress.vm.MainViewModel

@Composable
fun ProfilesScreen(vm: MainViewModel) {
    val state by vm.ui.collectAsState()
    var editing by remember { mutableStateOf<IdentityProfile?>(null) }
    var creating by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(C.Bg0, C.Bg1)))) {
        Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 20.dp)) {
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("identities", style = MaterialTheme.typography.headlineLarge, color = C.TextHi)
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { creating = true }) {
                    Icon(Icons.Rounded.Add, null, tint = C.Primary)
                }
            }
            Spacer(Modifier.height(16.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(state.profiles, key = { it.id }) { p ->
                    IdentityCard(
                        p,
                        isActive = p.id == state.activeProfile?.id,
                        onSelect = { vm.selectProfile(p) },
                        onEdit = { editing = p },
                        onDelete = { vm.deleteProfile(p) }
                    )
                }
                if (state.profiles.isEmpty()) item {
                    GlassCard(Modifier.fillMaxWidth()) {
                        Text("no identities yet.", color = C.TextMid)
                        Spacer(Modifier.height(6.dp))
                        Text("tap + to create one. an identity pairs a proxy with a location and an app allowlist.",
                            color = C.TextLo, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
    if (creating) IdentityEditor(null, onDismiss = { creating = false }) { vm.saveProfile(it); creating = false }
    editing?.let { p -> IdentityEditor(p, onDismiss = { editing = null }) { vm.saveProfile(it); editing = null } }
}

@Composable
private fun IdentityCard(
    p: IdentityProfile,
    isActive: Boolean,
    onSelect: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(
                if (isActive) Brush.horizontalGradient(listOf(C.Primary.copy(alpha = 0.18f), C.SurfaceHi))
                else Brush.horizontalGradient(listOf(C.SurfaceHi, C.Surface))
            )
            .clickable(onClick = onSelect)
            .padding(18.dp)
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(10.dp).clip(RoundedCornerShape(50))
                        .background(if (isActive) C.Success else C.TextLo)
                )
                Spacer(Modifier.width(10.dp))
                Text(p.name, style = MaterialTheme.typography.titleMedium, color = C.TextHi)
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onEdit, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Rounded.Edit, null, tint = C.TextMid, modifier = Modifier.size(16.dp))
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Rounded.Delete, null, tint = C.Error, modifier = Modifier.size(16.dp))
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(p.proxy?.label ?: "no proxy", color = C.TextMid, style = MaterialTheme.typography.bodyMedium)
            if (p.location?.hasCoords == true) {
                Text("loc · ${p.location!!.label}", color = C.TextLo, fontSize = 12.sp)
            }
            if (p.appAllowlist.isNotEmpty()) {
                Text("${p.appAllowlist.size} apps routed", color = C.TextLo, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun IdentityEditor(
    initial: IdentityProfile?,
    onDismiss: () -> Unit,
    onSave: (IdentityProfile) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var type by remember { mutableStateOf(initial?.proxy?.type ?: ProxyType.SOCKS5) }
    var host by remember { mutableStateOf(initial?.proxy?.host ?: "") }
    var port by remember { mutableStateOf((initial?.proxy?.port ?: 1080).toString()) }
    var user by remember { mutableStateOf(initial?.proxy?.username ?: "") }
    var pass by remember { mutableStateOf(initial?.proxy?.password ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = C.SurfaceHi,
        title = { Text(if (initial == null) "new identity" else "edit identity", color = C.TextHi) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TypeChip("SOCKS5", type == ProxyType.SOCKS5) { type = ProxyType.SOCKS5 }
                    TypeChip("HTTP", type == ProxyType.HTTP) { type = ProxyType.HTTP }
                }
                Spacer(Modifier.height(10.dp))
                PField(name, { name = it }, "identity name")
                PField(host, { host = it }, "host")
                PField(port, { port = it.filter { c -> c.isDigit() } }, "port", numeric = true)
                PField(user, { user = it }, "username")
                PField(pass, { pass = it }, "password", password = true)
                Spacer(Modifier.height(8.dp))
                Text("location is set on the location screen after saving.",
                    color = C.TextLo, style = MaterialTheme.typography.bodyMedium)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val proxy = if (host.isNotBlank() && (port.toIntOrNull() ?: 0) > 0) {
                    ProxyConfig(type, host, port.toIntOrNull() ?: 0, user, pass)
                } else null
                val p = (initial ?: IdentityProfile(name = name.ifBlank { host })).copy(
                    name = name.ifBlank { host },
                    proxy = proxy,
                    location = initial?.location
                )
                onSave(p)
            }) { Text("save", color = C.Primary) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("cancel", color = C.TextMid) } }
    )
}

@Composable
private fun TypeChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.clip(RoundedCornerShape(12.dp))
            .background(if (selected) C.Primary else C.Surface)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Text(label, color = if (selected) Color.White else C.TextMid, fontWeight = FontWeight.Bold, fontSize = 12.sp)
    }
}

@Composable
private fun PField(
    value: String, onChange: (String) -> Unit, label: String,
    numeric: Boolean = false, password: Boolean = false
) {
    OutlinedTextField(
        value = value, onValueChange = onChange,
        label = { Text(label, color = C.TextLo) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            keyboardType = if (numeric) KeyboardType.Number else KeyboardType.Text
        ),
        visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = C.Primary, unfocusedBorderColor = C.Border,
            focusedTextColor = C.TextHi, unfocusedTextColor = C.TextHi, cursorColor = C.Primary
        ),
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
    )
}
