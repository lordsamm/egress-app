package com.he.egress.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.he.egress.core.CityPreset
import com.he.egress.core.CountryPreset
import com.he.egress.core.RegionCatalog
import com.he.egress.ui.theme.C
import com.he.egress.vm.LocationState
import com.he.egress.vm.MainViewModel
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker

@Composable
fun LocationScreen(vm: MainViewModel) {
    val state by vm.ui.collectAsState()
    val profile = state.activeProfile
    var mapView by remember { mutableStateOf<MapView?>(null) }
    var pickedLat by remember { mutableStateOf(profile?.location?.latitude ?: 40.7128) }
    var pickedLon by remember { mutableStateOf(profile?.location?.longitude ?: -74.0060) }
    var marker by remember { mutableStateOf<Marker?>(null) }
    val countries = remember { RegionCatalog.all() }
    var selectedCountry by remember { mutableStateOf(countries.firstOrNull { it.code == "US" } ?: countries.firstOrNull()) }
    var showCountryMenu by remember { mutableStateOf(false) }

    fun setPoint(lat: Double, lon: Double, city: CityPreset?) {
        pickedLat = lat
        pickedLon = lon
        val mv = mapView ?: return
        marker?.let { mv.overlays.remove(it) }
        val m = Marker(mv).apply {
            position = GeoPoint(lat, lon)
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
        }
        mv.overlays.add(m)
        marker = m
        mv.controller.animateTo(GeoPoint(lat, lon))
        if (city != null && profile != null) {
            vm.updateActiveLocation(lat, lon, city.name, selectedCountry?.code ?: "US", city.tz)
        }
    }

    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(C.Bg0, C.Bg1)))) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Column(Modifier.padding(horizontal = 20.dp)) {
                Spacer(Modifier.height(8.dp))
                Text("location", style = MaterialTheme.typography.headlineLarge, color = C.TextHi)
                Text("pick a country, then tap the map or a city", color = C.TextLo, fontSize = 12.sp)
                Spacer(Modifier.height(8.dp))

                if (profile == null) {
                    Text("select an identity first", color = C.Error, fontSize = 12.sp)
                } else {
                    // Country picker
                    Box {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(C.SurfaceHi)
                                .clickable { showCountryMenu = true }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("country", color = C.TextLo, fontSize = 10.sp)
                                Text(selectedCountry?.name ?: "—", color = C.TextHi, fontSize = 14.sp)
                            }
                            Icon(Icons.Rounded.ArrowDropDown, null, tint = C.TextMid)
                        }
                        DropdownMenu(
                            expanded = showCountryMenu,
                            onDismissRequest = { showCountryMenu = false }
                        ) {
                            countries.forEach { c ->
                                DropdownMenuItem(
                                    text = { Text(c.name) },
                                    onClick = {
                                        selectedCountry = c
                                        showCountryMenu = false
                                    }
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
                                .background(C.SurfaceHi).padding(10.dp)
                        ) {
                            Column {
                                Text("lat", color = C.TextLo, fontSize = 10.sp)
                                Text("%.5f".format(pickedLat), color = C.TextHi, fontSize = 14.sp)
                            }
                        }
                        Box(
                            Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
                                .background(C.SurfaceHi).padding(10.dp)
                        ) {
                            Column {
                                Text("lon", color = C.TextLo, fontSize = 10.sp)
                                Text("%.5f".format(pickedLon), color = C.TextHi, fontSize = 14.sp)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }

            // City chips for the selected country
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(selectedCountry?.cities.orEmpty()) { c ->
                    Box(
                        Modifier.clip(RoundedCornerShape(20.dp))
                            .background(C.SurfaceHi)
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                            .clickable { setPoint(c.lat, c.lon, c) }
                    ) {
                        Text(c.name, color = C.TextHi, fontSize = 12.sp)
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            AndroidView(
                modifier = Modifier.fillMaxWidth().weight(1f).padding(horizontal = 12.dp)
                    .clip(RoundedCornerShape(20.dp)),
                factory = { ctx ->
                    MapView(ctx).apply {
                        setTileSource(TileSourceFactory.MAPNIK)
                        setMultiTouchControls(true)
                        controller.setZoom(4.0)
                        controller.setCenter(GeoPoint(pickedLat, pickedLon))
                        setOnTouchListener { _, _ -> false }
                        val recv = object : MapEventsReceiver {
                            override fun singleTapConfirmedHelper(p: GeoPoint?): Boolean {
                                p?.let { setPoint(it.latitude, it.longitude, null) }
                                return true
                            }
                            override fun longPressHelper(p: GeoPoint?): Boolean = false
                        }
                        overlays.add(MapEventsOverlay(recv))
                        mapView = this
                    }
                }
            )

            Spacer(Modifier.height(12.dp))

            Column(Modifier.padding(horizontal = 20.dp)) {
                if (!state.mockAppGranted) {
                    Box(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                            .background(C.Error.copy(alpha = 0.15f)).padding(12.dp)
                    ) {
                        Text(
                            "egress is not your mock location app. Settings > Developer Options > Select mock location app > egress",
                            color = C.Error, fontSize = 12.sp
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { vm.toggleLocation() },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (state.location == LocationState.ARMED) C.Error else C.Primary
                        )
                    ) {
                        Text(
                            if (state.location == LocationState.ARMED) "disarm" else "arm location",
                            color = androidx.compose.ui.graphics.Color.White
                        )
                    }
                    Button(
                        onClick = { vm.refreshMockGrant() },
                        colors = ButtonDefaults.buttonColors(containerColor = C.SurfaceHi)
                    ) {
                        Icon(Icons.Rounded.Refresh, null, tint = C.TextMid)
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}
