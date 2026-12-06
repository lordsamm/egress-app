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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.he.egress.ui.theme.C
import java.io.File

@Composable
fun LogScreen() {
    val ctx = LocalContext.current
    val text = remember {
        try {
            val f = File(ctx.filesDir, "last_crash.txt")
            if (f.exists()) f.readText() else "no crash recorded yet."
        } catch (e: Exception) { "cannot read log: ${e.message}" }
    }
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(C.Bg0, C.Bg1)))) {
        Column(Modifier.fillMaxSize().statusBarsPadding().padding(20.dp)) {
            Text("last crash", style = MaterialTheme.typography.headlineLarge, color = C.TextHi)
            Spacer(Modifier.height(12.dp))
            Box(
                Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(16.dp))
                    .background(C.SurfaceHi)
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp)
            ) {
                Text(text, color = C.TextMid, fontSize = 11.sp, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace)
            }
        }
    }
}
