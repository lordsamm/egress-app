package com.he.egress.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.he.egress.ui.theme.C
import java.io.File

@Composable
fun LogScreen() {
    val ctx = LocalContext.current
    val text = remember {
        val sb = StringBuilder()
        val crashFile = File(ctx.filesDir, "last_crash.txt")
        if (crashFile.exists()) {
            sb.append("=== LAST CRASH ===\n").append(crashFile.readText()).append("\n\n")
        }
        val logFile = File(ctx.filesDir, "egress.log")
        if (logFile.exists()) {
            sb.append("=== EGRESS LOG ===\n").append(logFile.readText())
        }
        if (sb.isEmpty()) "no logs recorded yet." else sb.toString()
    }
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(C.Bg0, C.Bg1)))) {
        Column(Modifier.fillMaxSize().statusBarsPadding().padding(20.dp)) {
            Text("logs", style = MaterialTheme.typography.headlineLarge, color = C.TextHi)
            Spacer(Modifier.height(12.dp))
            Box(
                Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(16.dp))
                    .background(C.SurfaceHi)
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp)
            ) {
                Text(text, color = C.TextMid, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
            }
        }
    }
}
