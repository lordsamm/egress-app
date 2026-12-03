package com.he.egress.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.he.egress.ui.theme.C

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    borderGradient: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(24.dp)
    val borderBrush = if (borderGradient)
        Brush.linearGradient(listOf(C.Primary.copy(alpha = 0.6f), C.Cyan.copy(alpha = 0.4f), C.Pink.copy(alpha = 0.5f)))
    else
        Brush.linearGradient(listOf(C.Border, C.Border))

    Box(
        modifier
            .clip(shape)
            .background(Brush.verticalGradient(listOf(C.SurfaceHi.copy(alpha = 0.85f), C.Surface.copy(alpha = 0.7f))))
            .border(1.dp, borderBrush, shape)
            .padding(20.dp)
    ) { Column(content = content) }
}

@Composable
fun StatCard(label: String, value: String, modifier: Modifier = Modifier, accent: Color = C.Primary) {
    GlassCard(modifier) {
        Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = C.TextLo)
        Spacer(Modifier.height(8.dp))
        Text(value, style = MaterialTheme.typography.headlineMedium, color = accent, fontWeight = FontWeight.Black)
    }
}

@Composable
fun ActionPill(icon: ImageVector, label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Brush.horizontalGradient(listOf(C.SurfaceHi, C.Surface)))
            .border(1.dp, C.Border, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, null, tint = C.TextHi, modifier = Modifier.size(20.dp))
            Spacer(Modifier.height(6.dp))
            Text(label, color = C.TextMid, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}
