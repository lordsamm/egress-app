package com.he.egress.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.he.egress.core.CityPreset
import com.he.egress.core.GeoResult
import com.he.egress.core.GeocoderClient
import com.he.egress.core.RegionCatalog
import com.he.egress.ui.theme.C
import com.he.egress.vm.LocationState
import com.he.egress.vm.MainViewModel
import kotlinx.coroutines.delay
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

    // search state
    var searchQuery by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<GeoResult>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }
    val keyboard = LocalSoftwareKeyboardController.current

    LaunchedEffect(searchQuery) {
        if (searchQuery.isBlank()) {
            results = emptyList()
            return@LaunchedEffect
        }
        delay(450)
        searching = true
        try {
            results = GeocoderClient.search(searchQuery)
        } finally {
            searching = false
        }
    }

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

    fun setFromSearch(r: GeoResult) {
        pickedLat = r.lat
        pickedLon = r.lon
        val mv = mapView ?: return
        marker?.let { mv.overlays.remove(it) }
        val m = Marker(mv).apply {
            position = GeoPoint(r.lat, r.lon)
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
        }
        mv.overlays.add(m)
        marker = m
        mv.controller.animateTo(GeoPoint(r.lat, r.lon))
        profile?.let { p ->
            vm.updateActiveLocation(r.lat, r.lon, r.shortName, r.countryCode, "")
        }
        // sync country picker if we recognize the country code
        countries.firstOrNull { it.code.equals(r.countryCode, true) }?.let {
            selectedCountry = it
        }
        searchQuery = ""
        results = emptyList()
        keyboard?.hide()
    }

    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(C.Bg0, C.Bg1)))) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Column(Modifier.padding(horizontal = 20.dp)) {
                Spacer(Modifier.height(8.dp))
                Text("location", style = MaterialTheme.typography.headlineLarge, color = C.TextHi)
                Text("search any city or place, tap a result to spoof there",
                    color = C.TextLo, fontSize = 12.sp)
                Spacer(Modifier.height(10.dp))

                if (profile == null) {
                    Text("select an identity first", color = C.Error, fontSize = 12.sp)
                    Spacer(Modifier.height(10.dp))
                } else {
                    // SEARCH BAR
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("search city, landmark, or address", color = C.TextLo, fontSize = 13.sp) },
                        leadingIcon = {
                            Icon(Icons.Rounded.Search, null, tint = C.TextMid)
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = {
                                    searchQuery = ""
                                    results = emptyList()
                                }) {
                                    Icon(Icons.Rounded.Clear, null, tint = C.TextMid)
                                }
                            }
                        },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = C.Primary,
                            unfocusedBorderColor = C.Border,
                            focusedTextColor = C.TextHi,
                            unfocusedTextColor = C.TextHi,
                            cursorColor = C.Primary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    // RESULTS
                    if (searching) {
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth().height(2.dp),
                            color = C.Primary,
                            trackColor = C.Surface
                        )
                    } else if (results.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(C.SurfaceHi)
                        ) {
                            results.take(5).forEachIndexed { idx, r ->
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .clickable { setFromSearch(r) }
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            r.shortName,
                                            color = C.TextHi,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            r.displayName,
                                            color = C.TextLo,
                                            fontSize = 10.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        r.countryCode,
                                        color = C.Primary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                if (idx < results.take(5).lastIndex) {
                                    Divider(color = C.Border, thickness = 0.5.dp)
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    // COUNTRY PICKER + coords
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
                                Text("browse preset cities", color = C.TextLo, fontSize = 10.sp)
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
