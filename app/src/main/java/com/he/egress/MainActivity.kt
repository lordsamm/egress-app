package com.he.egress

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.he.egress.ui.screens.*
import com.he.egress.ui.theme.C
import com.he.egress.ui.theme.EgressTheme
import com.he.egress.vm.MainViewModel

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()

    private val perms = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { }

    private val vpnPermission = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        vm.onVpnPermissionResult(result.resultCode == Activity.RESULT_OK)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val toAsk = buildList {
            add(Manifest.permission.ACCESS_FINE_LOCATION)
            add(Manifest.permission.ACCESS_COARSE_LOCATION)
            if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
        }
        perms.launch(toAsk.toTypedArray())

        setContent {
            EgressTheme {
                val state by vm.ui.collectAsState()

                LaunchedEffect(state.vpnPrepareIntent) {
                    state.vpnPrepareIntent?.let { intent ->
                        vpnPermission.launch(intent)
                        vm.clearVpnIntent()
                    }
                }

                val nav = rememberNavController()
                val current = nav.currentBackStackEntryAsState().value?.destination?.route ?: "home"
                Column(Modifier.fillMaxSize().background(C.Bg0)) {
                    Box(Modifier.weight(1f)) {
                        NavHost(nav, startDestination = "home") {
                            composable("home") { HomeScreen(vm) { nav.navigate(it) } }
                            composable("profiles") { ProfilesScreen(vm) }
                            composable("location") { LocationScreen(vm) }
                            composable("apps") { AppPickerScreen(vm) }
                            composable("log") { LogScreen() }
                        }
                    }
                    BottomBar(current) { route ->
                        nav.navigate(route) {
                            popUpTo("home") { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                }
            }
        }
    }
}

private data class Nav(val route: String, val label: String, val icon: ImageVector)
private val items = listOf(
    Nav("home", "home", Icons.Rounded.Bolt),
    Nav("profiles", "identities", Icons.Rounded.Dns),
    Nav("location", "location", Icons.Rounded.Map),
    Nav("apps", "apps", Icons.Rounded.Apps)
)

@Composable
private fun BottomBar(current: String, onClick: (String) -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(C.Bg1).navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items.forEach { item ->
            val selected = current == item.route
            Box(
                Modifier.weight(1f).clip(RoundedCornerShape(16.dp))
                    .background(if (selected) C.Primary.copy(alpha = 0.18f) else Color.Transparent)
                    .clickable { onClick(item.route) }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(item.icon, null,
                        tint = if (selected) C.Primary else C.TextLo,
                        modifier = Modifier.size(22.dp))
                    Spacer(Modifier.height(4.dp))
                    Text(item.label,
                        color = if (selected) C.Primary else C.TextLo,
                        fontSize = 10.sp, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}
