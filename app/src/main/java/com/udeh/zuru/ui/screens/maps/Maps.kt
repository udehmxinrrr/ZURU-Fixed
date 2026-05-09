package com.udeh.zuru.ui.screens.maps

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import com.udeh.zuru.navigation.*
import com.udeh.zuru.ui.screens.home.ZuruDrawerContent
import com.udeh.zuru.ui.screens.hotels.hotelList
import com.udeh.zuru.ui.theme.zurublue
import com.udeh.zuru.utils.checkAndRequestLocationSettings
import kotlinx.coroutines.launch
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay

@OptIn(ExperimentalMaterial3Api::class, ExperimentalPermissionsApi::class)
@Composable
fun MapsScreen(navController: NavController, viewModel: MapsViewModel = viewModel()) {
    val context = LocalContext.current
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    val currentLocation by viewModel.currentLocation.collectAsState()
    val touristSites by viewModel.touristSites.collectAsState()
    val hotels by viewModel.hotels.collectAsState()
    val selectedPlace by viewModel.selectedPlace.collectAsState()
    var shouldAnimateToLocation by remember { mutableStateOf(true) }

    val locationPermissionState = rememberPermissionState(Manifest.permission.ACCESS_FINE_LOCATION)

    val settingResultRequest = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { activityResult ->
        if (activityResult.resultCode == Activity.RESULT_OK) viewModel.fetchCurrentLocation()
    }

    var mapViewInstance by remember { mutableStateOf<MapView?>(null) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapViewInstance?.onResume()
                Lifecycle.Event.ON_PAUSE  -> mapViewInstance?.onPause()
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        Configuration.getInstance().userAgentValue = context.packageName
        viewModel.initialize(context)
        if (!locationPermissionState.status.isGranted) {
            locationPermissionState.launchPermissionRequest()
        } else {
            checkAndRequestLocationSettings(
                context,
                onSuccess = { viewModel.fetchCurrentLocation() },
                launcher = settingResultRequest
            )
        }
    }

    LaunchedEffect(touristSites, hotels, mapViewInstance) {
        val mapView = mapViewInstance ?: return@LaunchedEffect
        val markersToRemove = mapView.overlays.filterIsInstance<Marker>()
        mapView.overlays.removeAll(markersToRemove)

        touristSites.forEach { place ->
            place.latLng?.let { latLng ->
                mapView.overlays.add(Marker(mapView).apply {
                    position = GeoPoint(latLng.latitude, latLng.longitude)
                    title = place.name
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    setOnMarkerClickListener { _, _ -> viewModel.selectPlace(place); true }
                })
            }
        }
        hotels.forEach { place ->
            place.latLng?.let { latLng ->
                mapView.overlays.add(Marker(mapView).apply {
                    position = GeoPoint(latLng.latitude, latLng.longitude)
                    title = place.name
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    setOnMarkerClickListener { _, _ -> viewModel.selectPlace(place); true }
                })
            }
        }
        mapView.invalidate()
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = false,            // keeps map touch unblocked
        drawerContent = {
            ZuruDrawerContent(
                navController = navController,
                drawerState = drawerState,
                currentRoute = ROUT_MAPS
            )
        }
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text("Maps", color = zurublue, fontSize = 30.sp,
                            fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 10.dp))
                    },
                    actions = {
                        IconButton(onClick = {
                            scope.launch {
                                if (drawerState.isOpen) drawerState.close() else drawerState.open()
                            }
                        }) {
                            Icon(
                                imageVector = if (drawerState.isOpen) Icons.Default.Close else Icons.Default.MoreVert,
                                contentDescription = if (drawerState.isOpen) "Close" else "Menu",
                                tint = zurublue
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors()
                )
            },
            floatingActionButton = {
                FloatingActionButton(
                    onClick = {
                        shouldAnimateToLocation = true
                        if (locationPermissionState.status.isGranted) {
                            checkAndRequestLocationSettings(
                                context,
                                onSuccess = { viewModel.fetchCurrentLocation() },
                                launcher = settingResultRequest
                            )
                        } else {
                            locationPermissionState.launchPermissionRequest()
                        }
                    },
                    containerColor = zurublue,
                    contentColor = Color.White
                ) {
                    Icon(Icons.Default.LocationOn, contentDescription = "My Location")
                }
            }
        ) { paddingValues ->
            Box(modifier = Modifier.padding(paddingValues).fillMaxSize()) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        MapView(ctx).apply {
                            setTileSource(TileSourceFactory.MAPNIK)
                            setMultiTouchControls(true)
                            controller.setZoom(14.0)
                            if (locationPermissionState.status.isGranted) {
                                val overlay = MyLocationNewOverlay(GpsMyLocationProvider(ctx), this)
                                overlay.enableMyLocation()
                                overlays.add(overlay)
                            }
                            mapViewInstance = this
                        }
                    },
                    update = { mapView ->
                        if (shouldAnimateToLocation) {
                            currentLocation?.let {
                                mapView.controller.animateTo(GeoPoint(it.latitude, it.longitude))
                                shouldAnimateToLocation = false
                            }
                        }
                    }
                )

                val place = selectedPlace
                if (place != null) {
                    PlaceDetailsBottomSheet(
                        place = place,
                        onDismiss = { viewModel.selectPlace(null) },
                        onGetDirections = {
                            val intent = Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse("google.navigation:q=${place.latLng?.latitude},${place.latLng?.longitude}")
                            ).apply { setPackage("com.google.android.apps.maps") }
                            try {
                                context.startActivity(intent)
                            } catch (e: ActivityNotFoundException) {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(
                                        "https://www.google.com/maps/dir/?api=1&destination=${place.latLng?.latitude},${place.latLng?.longitude}"
                                    ))
                                )
                            }
                        },
                        onFindHotels = { navController.navigate(ROUT_HOTELS) },
                        onBookHotel = { navController.navigate("reservations/${hotelList.indexOf(hotelList.find { it.name == place.name })}") }
                    )
                }

                }
            }
        }
    }


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaceDetailsBottomSheet(
    place: com.google.android.libraries.places.api.model.Place,
    onDismiss: () -> Unit,
    onGetDirections: () -> Unit,
    onFindHotels: () -> Unit,
    onBookHotel: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = Color.White) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Text(place.name ?: "Unknown Place", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color.Black)
            Spacer(Modifier.height(8.dp))
            place.rating?.let { rating ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Star, null, tint = Color(0xFFFFC107), modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("$rating", fontSize = 16.sp, color = Color.Gray)
                }
                Spacer(Modifier.height(8.dp))
            }
            Text(place.address ?: "No address available", fontSize = 14.sp, color = Color.DarkGray)
            Spacer(Modifier.height(16.dp))
            val isHotel = place.types?.contains(com.google.android.libraries.places.api.model.Place.Type.LODGING) ?: false
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                Button(onClick = onGetDirections, colors = ButtonDefaults.buttonColors(containerColor = zurublue), shape = RoundedCornerShape(12.dp)) {
                    Icon(Icons.Default.LocationOn, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Directions")
                }
                if (isHotel) {
                    Button(onClick = onBookHotel, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50)), shape = RoundedCornerShape(12.dp)) {
                        Text("Book Now")
                    }
                } else {
                    OutlinedButton(onClick = onFindHotels, shape = RoundedCornerShape(12.dp)) {
                        Icon(Icons.Default.Home, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Find Hotels")
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}