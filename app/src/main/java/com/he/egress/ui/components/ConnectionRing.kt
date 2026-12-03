package com.he.egress.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.he.egress.ui.theme.C
import com.he.egress.vm.LocationState
import com.he.egress.vm.ProxyState

private enum class Combined { OFFLINE, PARTIAL, CONNECTING, READY, ERROR }

private fun combine(proxy: ProxyState, loc: LocationState): Combined {
    if (proxy == ProxyState.ERROR || loc == LocationState.ERROR) return Combined.ERROR
    if (proxy == ProxyState.CONNECTING || loc == LocationState.ARMING) return Combined.CONNECTING
    val p = proxy == ProxyState.CONNECTED
    val l = loc == LocationState.ARMED
    return when {
        p && l -> Combined.READY
        p || l -> Combined.PARTIAL
        else -> Combined.OFFLINE
    }
}

private fun Combined.color(): Color = when (this) {
    Combined.READY -> C.Success
    Combined.PARTIAL -> C.Cyan
    Combined.CONNECTING -> C.Warn
    Combined.ERROR -> C.Error
    Combined.OFFLINE -> C.TextLo
}

private fun Combined.label(): String = when (this) {
    Combined.READY -> "armored"
    Combined.PARTIAL -> "partial"
    Combined.CONNECTING -> "linking"
    Combined.ERROR -> "broken"
    Combined.OFFLINE -> "offline"
}

@Composable
fun ConnectionRing(proxy: ProxyState, loc: LocationState, onTap: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    val inf = rememberInfiniteTransition()
    val pulse by inf.animateFloat(
        0.85f, 1f,
        infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing), RepeatMode.Reverse)
    )
    val sweep by inf.animateFloat(
        0f, 360f,
        infiniteRepeatable(tween(6000, easing = LinearEasing))
    )
    val spin by inf.animateFloat(
        0f, 360f,
        infiniteRepeatable(tween(1400, easing = LinearEasing))
    )
    val combined = combine(proxy, loc)
    val color = combined.color()

    Box(
        Modifier
            .size(280.dp)
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onTap()
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val r = size.minDimension / 2 - 24.dp.toPx()
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(color.copy(alpha = 0.35f * pulse), Color.Transparent),
                    center = center, radius = r + 40.dp.toPx()
                ),
                radius = r + 40.dp.toPx()
            )
            drawCircle(color = color.copy(alpha = 0.12f), radius = r, style = Stroke(width = 12.dp.toPx()))
            val startAngle = if (combined == Combined.CONNECTING) spin else sweep
            val sweepAngle = if (combined == Combined.READY) 360f else 180f
            drawArc(
                brush = Brush.sweepGradient(listOf(color, color.copy(alpha = 0.25f), color)),
                startAngle = startAngle,
                sweepAngle = sweepAngle,
                useCenter = false,
                topLeft = Offset(center.x - r, center.y - r),
                size = Size(r * 2, r * 2),
                style = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                combined.label().uppercase(),
                style = MaterialTheme.typography.headlineMedium,
                color = color, fontWeight = FontWeight.Black
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                DotChip("proxy", proxy == ProxyState.CONNECTED, proxy == ProxyState.CONNECTING)
                DotChip("location", loc == LocationState.ARMED, loc == LocationState.ARMING)
            }
        }
    }
}

@Composable
private fun DotChip(label: String, on: Boolean, busy: Boolean) {
    val c = when {
        busy -> C.Warn
        on -> C.Success
        else -> C.TextLo
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Canvas(Modifier.size(7.dp)) {
            drawCircle(c, radius = size.minDimension / 2)
        }
        Spacer(Modifier.width(6.dp))
        Text(label, color = c, style = MaterialTheme.typography.labelSmall)
    }
}
