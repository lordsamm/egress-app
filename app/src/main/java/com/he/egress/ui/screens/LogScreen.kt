package com.he.egress.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.he.egress.core.ConnectionEntry
import com.he.egress.core.ConnectionStatus
import com.he.egress.core.LogParser
import com.he.egress.ui.theme.C
import java.io.File

@Composable
fun LogScreen() {
    val ctx = LocalContext.current
    var entries by remember { mutableStateOf<List<ConnectionEntry>>(emptyList()) }
    var showRaw by remember { mutableStateOf(false) }
    var rawText by remember { mutableStateOf("") }
    var refreshKey by remember { mutableIntStateOf(0) }

    LaunchedEffect(refreshKey) {
        val file = File(ctx.filesDir, "egress.log")
        entries = LogParser.parse(file)
        rawText = if (file.exists()) file.readText() else "no raw logs."
    }

    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(C.Bg0, C.Bg1)))) {
        Column(Modifier.fillMaxSize().statusBarsPadding().padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("inspector", style = MaterialTheme.typography.headlineLarge, color = C.TextHi)
                Spacer(Modifier.weight(1f))
                
                Text(if (showRaw) "clean" else "raw", color = C.Primary, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { showRaw = !showRaw }.padding(8.dp))
                IconButton(onClick = { refreshKey++ }) { Icon(Icons.Rounded.Refresh, null, tint = C.TextMid) }
            }
            
            Spacer(Modifier.height(12.dp))

            if (showRaw) {
                Box(Modifier.fillMaxSize().clip(RoundedCornerShape(16.dp)).background(C.SurfaceHi).padding(14.dp)) {
                    Text(text = rawText, color = C.TextMid, fontSize = 10.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.fillMaxSize())
                }
            } else {
                if (entries.isEmpty()) {
                    Text("no connections recorded yet.", color = C.TextLo)
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(entries) { entry -> LogCard(entry) }
                    }
                }
            }
        }
    }
}

@Composable
private fun LogCard(entry: ConnectionEntry) {
    val color = when (entry.status) {
        ConnectionStatus.SUCCESS -> C.Success
        ConnectionStatus.FAILED -> C.Error
        ConnectionStatus.KILLED -> C.Warn
        ConnectionStatus.INFO -> C.Cyan
    }

    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(C.SurfaceHi).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(12.dp))
        
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(entry.protocol, color = C.TextLo, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clip(RoundedCornerShape(4.dp)).background(C.Bg0).padding(horizontal = 4.dp, vertical = 2.dp))
                Spacer(Modifier.width(8.dp))
                Text(entry.destination, color = C.TextHi, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(entry.time, color = C.TextLo, fontSize = 10.sp)
        }

        Text(entry.status.name, color = color, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}
