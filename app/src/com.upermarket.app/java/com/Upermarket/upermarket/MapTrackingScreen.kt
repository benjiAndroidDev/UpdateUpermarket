package com.Upermarket.upermarket

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import coil.compose.AsyncImage
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import coil.compose.rememberAsyncImagePainter
import com.benjamin.upermarket.R
import com.mapbox.api.directions.v5.models.RouteOptions
import com.mapbox.geojson.Point
import com.mapbox.maps.CameraOptions
import com.mapbox.maps.EdgeInsets
import com.mapbox.maps.MapInitOptions
import com.mapbox.maps.MapView
import com.mapbox.maps.plugin.LocationPuck3D
import com.mapbox.maps.plugin.animation.camera
import com.mapbox.maps.plugin.attribution.attribution
import com.mapbox.maps.plugin.compass.compass
import com.mapbox.maps.plugin.locationcomponent.location
import com.mapbox.maps.plugin.logo.logo
import com.mapbox.maps.plugin.scalebar.scalebar
import com.mapbox.navigation.base.ExperimentalPreviewMapboxNavigationAPI
import com.mapbox.navigation.base.extensions.applyDefaultNavigationOptions
import com.mapbox.navigation.base.options.NavigationOptions
import com.mapbox.navigation.base.route.NavigationRoute
import com.mapbox.navigation.base.route.NavigationRouterCallback
import com.mapbox.navigation.base.route.RouterFailure
import com.mapbox.navigation.core.MapboxNavigationProvider
import com.mapbox.navigation.core.replay.route.ReplayProgressObserver
import com.mapbox.navigation.core.replay.route.ReplayRouteMapper
import com.mapbox.navigation.core.trip.session.LocationMatcherResult
import com.mapbox.navigation.core.trip.session.LocationObserver
import com.mapbox.navigation.ui.maps.camera.NavigationCamera
import com.mapbox.navigation.ui.maps.camera.data.MapboxNavigationViewportDataSource
import com.mapbox.navigation.ui.maps.location.NavigationLocationProvider
import com.mapbox.navigation.ui.maps.route.line.api.MapboxRouteLineApi
import com.mapbox.navigation.ui.maps.route.line.api.MapboxRouteLineView
import com.mapbox.navigation.ui.maps.route.line.model.MapboxRouteLineApiOptions
import com.mapbox.navigation.ui.maps.route.line.model.MapboxRouteLineViewOptions
import kotlinx.coroutines.delay

@OptIn(ExperimentalPreviewMapboxNavigationAPI::class)
@Composable
fun MapTrackingScreen(
    orderId: String,
    cartViewModel: CartViewModel,
    onBack: () -> Unit,
    onFinish: () -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current

    // Permission Handling
    val permissionsToRequest = mutableListOf(
        Manifest.permission.ACCESS_FINE_LOCATION,
        Manifest.permission.ACCESS_COARSE_LOCATION
    ).apply {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            add(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    var permissionsGranted by remember {
        mutableStateOf(
            permissionsToRequest.all {
                ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
            }
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        permissionsGranted = results.values.all { it }
    }

    LaunchedEffect(Unit) {
        if (!permissionsGranted) {
            permissionLauncher.launch(permissionsToRequest.toTypedArray())
        }
    }

    if (!permissionsGranted) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                Icon(Icons.Rounded.LocationOff, null, modifier = Modifier.size(64.dp), tint = Color.Gray)
                Spacer(Modifier.height(16.dp))
                Text("Permissions requises", fontWeight = FontWeight.Black, fontSize = 20.sp)
                Text(
                    "Le suivi 3D nécessite l'accès à votre position pour fonctionner correctement.",
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    color = Color.Gray,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
                Button(
                    onClick = { permissionLauncher.launch(permissionsToRequest.toTypedArray()) },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Black),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Autoriser")
                }
            }
        }
        return
    }

    // Navigation State
    val mapViewState = remember { mutableStateOf<MapView?>(null) }
    val navigationLocationProvider = remember { NavigationLocationProvider() }
    val replayRouteMapper = remember { ReplayRouteMapper() }
    
    var viewportDataSource by remember { mutableStateOf<MapboxNavigationViewportDataSource?>(null) }
    var navigationCamera by remember { mutableStateOf<NavigationCamera?>(null) }
    
    val routeLineApi by remember {
        mutableStateOf(MapboxRouteLineApi(MapboxRouteLineApiOptions.Builder().build()))
    }
    val routeLineView by remember {
        mutableStateOf(MapboxRouteLineView(MapboxRouteLineViewOptions.Builder(context).build()))
    }

    val mapboxNavigation = remember {
        MapboxNavigationProvider.create(NavigationOptions.Builder(context).build())
    }

    // Progress and UI State
    var animatedProgress by remember { mutableStateOf(0f) }
    var isDelivered by remember { mutableStateOf(false) }
    var biometricAuthenticated by remember { mutableStateOf(false) }
    var showQRScanner by remember { mutableStateOf(false) }

    // Observers
    val routesObserver = remember {
        com.mapbox.navigation.core.directions.session.RoutesObserver { routeUpdate ->
            val mv = mapViewState.value ?: return@RoutesObserver
            if (routeUpdate.navigationRoutes.isNotEmpty()) {
                routeLineApi.setNavigationRoutes(routeUpdate.navigationRoutes) { drawData ->
                    mv.mapboxMap.style?.let { style ->
                        routeLineView.renderRouteDrawData(style, drawData)
                    }
                }
                viewportDataSource?.onRouteChanged(routeUpdate.navigationRoutes.first())
                viewportDataSource?.evaluate()
                navigationCamera?.requestNavigationCameraToOverview()
            }
        }
    }

    val locationObserver = remember {
        object : LocationObserver {
            override fun onNewRawLocation(rawLocation: com.mapbox.common.location.Location) {}
            override fun onNewLocationMatcherResult(locationMatcherResult: LocationMatcherResult) {
                val enhanced = locationMatcherResult.enhancedLocation
                navigationLocationProvider.changePosition(enhanced, locationMatcherResult.keyPoints)
                viewportDataSource?.onLocationChanged(enhanced)
                viewportDataSource?.evaluate()
                navigationCamera?.requestNavigationCameraToFollowing()
            }
        }
    }

    val progressObserver = remember {
        com.mapbox.navigation.core.trip.session.RouteProgressObserver { progress ->
            animatedProgress = progress.fractionTraveled
            if (animatedProgress >= 0.98f) {
                isDelivered = true
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Real Mapbox Navigation View
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                MapView(ctx, mapInitOptions = MapInitOptions(
                    ctx,
                    cameraOptions = CameraOptions.Builder()
                        .zoom(15.0)
                        .build()
                )).apply {
                    scalebar.enabled = false
                    compass.enabled = false
                    logo.marginBottom = 140f
                    attribution.marginBottom = 140f

                    location.apply {
                        setLocationProvider(navigationLocationProvider)
                        puckBearingEnabled = true
                        locationPuck = LocationPuck3D(
                            modelUri = "https://docs.mapbox.com/mapbox-gl-js/assets/ego_car.glb",
                            modelScale = listOf(13f, 13f, 13f),
                            modelRotation = listOf(0f, 0f, 360f)
                        )
                        enabled = true
                    }
                    mapViewState.value = this

                    viewportDataSource = MapboxNavigationViewportDataSource(mapboxMap).also { vds ->
                        val top = with(density) { 150.dp.toPx().toDouble() }
                        val bottom = with(density) { 300.dp.toPx().toDouble() }
                        vds.followingPadding = EdgeInsets(top, 40.0, bottom, 40.0)
                    }
                    navigationCamera = NavigationCamera(mapboxMap, camera, viewportDataSource!!)
                }
            }
        )

        // Back Button
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .statusBarsPadding()
                .padding(16.dp)
                .size(44.dp)
                .background(Color.White.copy(alpha = 0.9f), CircleShape)
                .shadow(4.dp, CircleShape)
        ) {
            Icon(Icons.Rounded.ArrowBackIosNew, null, tint = Color.Black, modifier = Modifier.size(18.dp))
        }

        // Premium Floating "Pill" Menu (Your Design)
        AnimatedVisibility(
            visible = !isDelivered,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 32.dp)
                .fillMaxWidth(0.92f)
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(32.dp),
                color = Color.White.copy(alpha = 0.98f),
                shadowElevation = 15.dp,
                border = BorderStroke(1.dp, Color.Black.copy(alpha = 0.05f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        modifier = Modifier.size(48.dp),
                        shape = CircleShape,
                        color = Color(0xFFF2F2F7)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            AsyncImage(
                                model = R.drawable.car_black,
                                error = rememberVectorPainter(Icons.Rounded.LocalShipping),
                                fallback = rememberVectorPainter(Icons.Rounded.LocalShipping),
                                contentDescription = null,
                                modifier = Modifier.size(30.dp),
                                contentScale = ContentScale.Fit
                            )
                        }
                    }
                    
                    Spacer(Modifier.width(16.dp))
                    
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Arrivée prévue",
                            fontWeight = FontWeight.Black,
                            fontSize = 18.sp,
                            color = Color.Black,
                            letterSpacing = (-0.5).sp
                        )
                        Text(
                            if (animatedProgress < 0.5f) "Votre commande est en route" else "Le livreur est juste ici !",
                            fontSize = 13.sp,
                            color = Color.Gray.copy(alpha = 0.8f),
                            fontWeight = FontWeight.Medium
                        )
                    }

                    val remainingSeconds = (((1f - animatedProgress) * 45)).toInt()
                    Surface(
                        color = Color(0xFF007AFF).copy(alpha = 0.1f),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(
                            if (remainingSeconds > 0) "${remainingSeconds}s" else "ICI",
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            fontWeight = FontWeight.Black,
                            fontSize = 20.sp,
                            color = Color(0xFF007AFF)
                        )
                    }
                }
            }
        }

        // --- NOUVEAU : BOUTON VALIDER PAR QR CODE ---
        AnimatedVisibility(
            visible = isDelivered && !biometricAuthenticated,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 32.dp)
                .fillMaxWidth(0.92f)
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(32.dp),
                color = Color.Black,
                shadowElevation = 20.dp
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Rounded.CheckCircle, null, tint = Color(0xFF007AFF), modifier = Modifier.size(40.dp))
                    Spacer(Modifier.height(8.dp))
                    Text("Livreur arrivé !", color = Color.White, fontWeight = FontWeight.Black, fontSize = 22.sp)
                    Text("Scannez le code du livreur pour valider", color = Color.Gray, fontSize = 14.sp)
                    Spacer(Modifier.height(24.dp))
                    Button(
                        onClick = { showQRScanner = true },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007AFF), contentColor = Color.White),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                            .shadow(16.dp, RoundedCornerShape(20.dp), spotColor = Color(0xFF007AFF).copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Icon(Icons.Rounded.QrCodeScanner, null, tint = Color.White, modifier = Modifier.size(24.dp))
                        Spacer(Modifier.width(12.dp))
                        Text("VALIDER LA RÉCEPTION", color = Color.White, fontWeight = FontWeight.Black, fontSize = 16.sp, letterSpacing = 0.5.sp)
                    }
                }
            }
        }

        // --- NOUVEAU : SIMULATION SCANNER MODERNE ---
        AnimatedVisibility(visible = showQRScanner, enter = fadeIn() + slideInVertically { it }, exit = fadeOut() + slideOutVertically { it }) {
            Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
                // Header du scanner
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { showQRScanner = false },
                        modifier = Modifier.background(Color.White.copy(alpha = 0.1f), CircleShape)
                    ) {
                        Icon(Icons.Rounded.Close, null, tint = Color.White)
                    }
                    Spacer(Modifier.weight(1f))
                    Text("SCANNER LE CODE", color = Color.White, fontWeight = FontWeight.Black, fontSize = 16.sp, letterSpacing = 1.sp)
                    Spacer(Modifier.weight(1f))
                    Spacer(Modifier.size(48.dp)) // Pour l'équilibre
                }

                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    // Zone de scan stylisée
                    Box(
                        modifier = Modifier.size(280.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        // Coins du scanner
                        val cornerSize = 40.dp
                        val strokeWidth = 3.dp
                        val color = Color(0xFF007AFF)
                        
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            // Top Left
                            drawArc(color, 180f, 90f, false, topLeft = Offset.Zero, size = Size(cornerSize.toPx() * 2, cornerSize.toPx() * 2), style = Stroke(
                                strokeWidth.toPx(),
                                cap = StrokeCap.Round
                            )
                            )
                            // Top Right
                            drawArc(color, 270f, 90f, false, topLeft = Offset(size.width - cornerSize.toPx() * 2, 0f), size = Size(cornerSize.toPx() * 2, cornerSize.toPx() * 2), style = Stroke(strokeWidth.toPx(), cap = StrokeCap.Round))
                            // Bottom Left
                            drawArc(color, 90f, 90f, false, topLeft = Offset(0f, size.height - cornerSize.toPx() * 2), size = Size(cornerSize.toPx() * 2, cornerSize.toPx() * 2), style = Stroke(strokeWidth.toPx(), cap = StrokeCap.Round))
                            // Bottom Right
                            drawArc(color, 0f, 90f, false, topLeft = Offset(size.width - cornerSize.toPx() * 2, size.height - cornerSize.toPx() * 2), size = Size(cornerSize.toPx() * 2, cornerSize.toPx() * 2), style = Stroke(strokeWidth.toPx(), cap = StrokeCap.Round))
                        }

                        Icon(Icons.Rounded.QrCodeScanner, null, tint = Color.White.copy(alpha = 0.1f), modifier = Modifier.size(120.dp))
                        
                        // Laser de scan animé
                        val infiniteTransition = rememberInfiniteTransition(label = "")
                        val laserOffset by infiniteTransition.animateFloat(
                            initialValue = 20f,
                            targetValue = 260f,
                            animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing), RepeatMode.Reverse), label = ""
                        )
                        Box(
                            modifier = Modifier
                                .offset(y = (laserOffset - 140).dp)
                                .fillMaxWidth(0.85f)
                                .height(2.dp)
                                .background(Brush.horizontalGradient(listOf(Color.Transparent, Color(0xFF007AFF), Color.Transparent)))
                                .shadow(8.dp, spotColor = Color(0xFF007AFF))
                        )
                    }
                    
                    Spacer(Modifier.height(40.dp))
                    Text("Placez le QR code du livreur dans le cadre", color = Color.White.copy(alpha = 0.6f), fontSize = 14.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 40.dp))
                }

                // Bouton de simulation en bas
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Button(
                        onClick = { 
                            showQRScanner = false
                            biometricAuthenticated = true
                            cartViewModel.clearCart()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007AFF), contentColor = Color.White),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(60.dp)
                            .shadow(12.dp, RoundedCornerShape(20.dp), spotColor = Color(0xFF007AFF).copy(alpha = 0.4f)),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp)
                    ) {
                        Icon(Icons.Rounded.Check, null, tint = Color.White)
                        Spacer(Modifier.width(12.dp))
                        Text("SIMULER SCAN RÉUSSI", color = Color.White, fontWeight = FontWeight.Black)
                    }
                    Spacer(Modifier.height(16.dp))
                }
            }
        }

    // Success Overlay Logic
    LaunchedEffect(isDelivered) {
        if (isDelivered) {
            // On ne valide plus automatiquement, on attend le QR Code
        }
    }

        AnimatedVisibility(visible = biometricAuthenticated, enter = fadeIn(), exit = fadeOut()) {
            Box(modifier = Modifier.fillMaxSize().background(Color.White)) {
                SuccessOverlay(onFinish)
                ConfettiEffect()
            }
        }
    }

    // Lifecycle Management
    DisposableEffect(Unit) {
        val replayProgressObserver = ReplayProgressObserver(mapboxNavigation.mapboxReplayer)
        mapboxNavigation.registerRoutesObserver(routesObserver)
        mapboxNavigation.registerLocationObserver(locationObserver)
        mapboxNavigation.registerRouteProgressObserver(progressObserver)
        mapboxNavigation.registerRouteProgressObserver(replayProgressObserver)
        mapboxNavigation.startReplayTripSession()

        // San Francisco Demo Coordinates
        val origin = Point.fromLngLat(-122.43539772352648, 37.77440680146262)
        val destination = Point.fromLngLat(-122.42409811526268, 37.76556957793795)

        @SuppressLint("MissingPermission")
        fun requestRoute() {
            mapboxNavigation.requestRoutes(
                RouteOptions.builder()
                    .applyDefaultNavigationOptions()
                    .coordinatesList(listOf(origin, destination))
                    .build(),
                object : NavigationRouterCallback {
                    override fun onCanceled(routeOptions: RouteOptions, routerOrigin: String) {}
                    override fun onFailure(reasons: List<RouterFailure>, routeOptions: RouteOptions) {}
                    override fun onRoutesReady(routes: List<NavigationRoute>, routerOrigin: String) {
                        mapboxNavigation.setNavigationRoutes(routes)
                        val replayData = replayRouteMapper.mapDirectionsRouteGeometry(routes.first().directionsRoute)
                        mapboxNavigation.mapboxReplayer.pushEvents(replayData)
                        mapboxNavigation.mapboxReplayer.seekTo(replayData.first())
                        mapboxNavigation.mapboxReplayer.play()
                    }
                }
            )
        }

        requestRoute()

        onDispose {
            mapboxNavigation.unregisterRoutesObserver(routesObserver)
            mapboxNavigation.unregisterLocationObserver(locationObserver)
            mapboxNavigation.unregisterRouteProgressObserver(progressObserver)
            mapboxNavigation.stopTripSession()
            MapboxNavigationProvider.destroy()
            mapViewState.value = null
        }
    }
}

// Keep your beautiful UI components
@Composable
fun SuccessOverlay(onFinish: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            AsyncImage(
                model = R.drawable.coche,
                error = rememberVectorPainter(Icons.Rounded.CheckCircle),
                fallback = rememberVectorPainter(Icons.Rounded.CheckCircle),
                contentDescription = null,
                modifier = Modifier.size(110.dp),
                contentScale = ContentScale.Fit
            )
            Spacer(Modifier.height(24.dp))
            Text("LIVRÉ !", fontWeight = FontWeight.Black, fontSize = 30.sp, letterSpacing = 1.sp)
            Spacer(Modifier.height(50.dp))
            Button(
                onClick = onFinish,
                colors = ButtonDefaults.buttonColors(containerColor = Color.Black),
                shape = RoundedCornerShape(15.dp),
                modifier = Modifier.height(56.dp).fillMaxWidth(0.6f)
            ) {
                Text("TERMINER", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun ConfettiEffect() {
    val colors = listOf(Color(0xFF007AFF), Color(0xFF5AC8FA), Color(0xFF5856D6), Color(0xFFFF2D55), Color(0xFF4CD964))
    val particles = remember {
        List(100) {
            ConfettiParticle(
                x = (0..100).random().toFloat() / 100f,
                y = -(0..100).random().toFloat() / 100f,
                speed = (10..25).random().toFloat() / 1000f,
                size = (10..30).random().toFloat(),
                color = colors.random(),
                rotation = (0..360).random().toFloat(),
                rotationSpeed = (-15..15).random().toFloat()
            )
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "confetti")
    val progress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(5000, easing = LinearEasing)),
        label = "progress"
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        particles.forEach { p ->
            val currentY = ((p.y + progress * 2f) % 2f - 0.5f) * size.height
            val currentX = p.x * size.width + (Math.sin((progress * 8 + p.x * 15).toDouble()) * 30).toFloat()
            
            rotate(p.rotation + progress * 360 * p.rotationSpeed / 5f, pivot = Offset(currentX, currentY)) {
                drawRect(
                    color = p.color,
                    topLeft = Offset(currentX, currentY),
                    size = Size(p.size, p.size / 1.5f)
                )
            }
        }
    }
}

data class ConfettiParticle(
    val x: Float, val y: Float, val speed: Float, val size: Float, 
    val color: Color, val rotation: Float, val rotationSpeed: Float
)
