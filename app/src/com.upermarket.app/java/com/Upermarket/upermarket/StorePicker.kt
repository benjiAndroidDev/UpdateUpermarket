package com.Upermarket.upermarket

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.location.Location
import com.google.android.gms.location.LocationServices
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.benjamin.upermarket.R
import com.mapbox.geojson.Point
import com.mapbox.maps.CameraOptions
import com.mapbox.maps.MapInitOptions
import com.mapbox.maps.Style
import com.mapbox.maps.extension.compose.MapboxMap
import com.mapbox.maps.extension.compose.animation.viewport.rememberMapViewportState
import com.mapbox.maps.extension.compose.annotation.ViewAnnotation
import com.mapbox.maps.viewannotation.geometry
import com.mapbox.maps.viewannotation.viewAnnotationOptions
import com.mapbox.search.*
import com.mapbox.search.result.SearchResult
import com.mapbox.search.result.SearchSuggestion

@Immutable
data class Store(
    val name: String,
    val description: String,
    val address: String,
    val city: String,
    val distance: String,
    val openingHours: String,
    val isOpen: Boolean,
    val logoRes: Int?,
    val lng: Double,
    val lat: Double,
    val rating: Float = 4.9f
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StorePickerSheet(
    cartViewModel: CartViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var selectedStore by remember { mutableStateOf<Store?>(null) }
    var isMapMode by remember { mutableStateOf(true) }

    val searchEngine = remember { SearchEngine.createSearchEngine(SearchEngineSettings()) }
    var searchResults by remember { mutableStateOf<List<SearchSuggestion>>(emptyList()) }
    var addressQuery by remember { mutableStateOf("") }
    var nearbyStores by remember { mutableStateOf<List<Store>>(emptyList()) }

    val hasLocationPermission = remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED)
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
        hasLocationPermission.value = isGranted
    }

    val fusedLocationClient = remember { LocationServices.getFusedLocationProviderClient(context) }
    val mapViewportState = rememberMapViewportState {
        setCameraOptions {
            center(Point.fromLngLat(2.3522, 48.8566)) 
            zoom(13.0)
            pitch(45.0)
        }
    }

    @SuppressLint("MissingPermission")
    fun moveToCurrentLocation() {
        if (hasLocationPermission.value) {
            fusedLocationClient.lastLocation.addOnSuccessListener { location: Location? ->
                location?.let {
                    mapViewportState.flyTo(CameraOptions.Builder().center(Point.fromLngLat(it.longitude, it.latitude)).zoom(14.5).build())
                }
            }
        } else {
            permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }

    // Centrage initial
    LaunchedEffect(hasLocationPermission.value) {
        if (hasLocationPermission.value) moveToCurrentLocation()
    }

    // --- SCAN AUTOMATIQUE DES ENSEIGNES RÉELLES ---
    LaunchedEffect(mapViewportState.cameraState) {
        val center = mapViewportState.cameraState?.center ?: return@LaunchedEffect
        val userLoc = if (hasLocationPermission.value) {
            val loc = mutableStateOf<Location?>(null)
            fusedLocationClient.lastLocation.addOnSuccessListener { loc.value = it }
            loc.value
        } else null

        // On cherche explicitement les grandes enseignes pour forcer Mapbox à les trouver
        val globalQuery = "Carrefour, Lidl, Leclerc, Auchan, Intermarché, Aldi, Monoprix, Franprix, Grand Frais, Super U, Casino"
        val options = SearchOptions(proximity = center, limit = 30, types = listOf(QueryType.POI))

        searchEngine.search(globalQuery, options, object : SearchSuggestionsCallback {
            override fun onSuggestions(suggestions: List<SearchSuggestion>, responseInfo: ResponseInfo) {
                suggestions.forEach { suggestion ->
                    searchEngine.select(suggestion, object : SearchSelectionCallback {
                        override fun onResult(suggestion: SearchSuggestion, result: SearchResult, responseInfo: ResponseInfo) {
                            mapSearchResultToStore(result, userLoc)?.let { store ->
                                if (nearbyStores.none { it.name == store.name && it.lng == store.lng }) {
                                    nearbyStores = (nearbyStores + store).distinctBy { it.name + it.lng }
                                }
                            }
                        }
                        override fun onResults(suggestion: SearchSuggestion, results: List<SearchResult>, responseInfo: ResponseInfo) {
                           results.forEach { res ->
                               mapSearchResultToStore(res, userLoc)?.let { store ->
                                   nearbyStores = (nearbyStores + store).distinctBy { it.name + it.lng }
                               }
                           }
                        }
                        override fun onError(e: Exception) {}
                        override fun onSuggestions(suggestions: List<SearchSuggestion>, responseInfo: ResponseInfo) {}
                    })
                }
            }
            override fun onError(e: Exception) {}
        })
    }

    val brands = listOf(
        "Carrefour" to R.drawable.carrefour_logo_1982,
        "Lidl" to R.drawable.lidl_logo_svg,
        "Leclerc" to R.drawable.e_leclerc_logo_svg,
        "Auchan" to R.drawable.logo_auchan__2015__svg,
        "Intermarché" to R.drawable.nouveau_logo_intermarche,
        "Monoprix" to null,
        "Franprix" to null,
        "Grand Frais" to null,
        "Aldi" to null,
        "Casino" to null,
        "Super U" to null
    )
    var selectedBrandFilter by remember { mutableStateOf<String?>(null) }

    // Fonction de recherche par enseigne
    fun searchByBrand(brandName: String) {
        val center = mapViewportState.cameraState?.center ?: return
        val options = SearchOptions(proximity = center, limit = 20, types = listOf(QueryType.POI))
        
        val userLoc = if (hasLocationPermission.value) {
            val loc = mutableStateOf<Location?>(null)
            fusedLocationClient.lastLocation.addOnSuccessListener { loc.value = it }
            loc.value
        } else null

        searchEngine.search(brandName, options, object : SearchSuggestionsCallback {
            override fun onSuggestions(suggestions: List<SearchSuggestion>, responseInfo: ResponseInfo) {
                nearbyStores = emptyList() 
                suggestions.forEach { suggestion ->
                    searchEngine.select(suggestion, object : SearchSelectionCallback {
                        override fun onResult(suggestion: SearchSuggestion, result: SearchResult, responseInfo: ResponseInfo) {
                            mapSearchResultToStore(result, userLoc)?.let { store ->
                                nearbyStores = (nearbyStores + store).distinctBy { it.name + it.lng }
                            }
                        }
                        override fun onResults(suggestion: SearchSuggestion, results: List<SearchResult>, responseInfo: ResponseInfo) {
                            results.forEach { res ->
                                mapSearchResultToStore(res, userLoc)?.let { store ->
                                    nearbyStores = (nearbyStores + store).distinctBy { it.name + it.lng }
                                }
                            }
                        }
                        override fun onError(e: Exception) {}
                        override fun onSuggestions(suggestions: List<SearchSuggestion>, responseInfo: ResponseInfo) {}
                    })
                }
            }
            override fun onError(e: Exception) {}
        })
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Trouver mon magasin", fontWeight = FontWeight.Black, fontSize = 18.sp) },
                navigationIcon = { IconButton(onClick = onDismiss) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, null) } },
                actions = {
                    IconButton(onClick = { isMapMode = !isMapMode }) {
                        Icon(if (isMapMode) Icons.AutoMirrored.Rounded.FormatListBulleted else Icons.Rounded.Map, null)
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color.White)
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).background(Color.White)) {
            // --- HEADER FIXE (HORS CARTE) ---
            Column(modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                // Search Bar Style Apple
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).height(50.dp),
                    shape = RoundedCornerShape(25.dp),
                    color = Color(0xFFF5F5F7),
                    border = BorderStroke(1.dp, Color.Black.copy(alpha = 0.05f))
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 16.dp)) {
                        Icon(Icons.Rounded.Search, null, tint = Color.Gray, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        BasicTextField(
                            value = addressQuery,
                            onValueChange = {
                                addressQuery = it
                                if (it.length > 1) {
                                    val options = SearchOptions(proximity = mapViewportState.cameraState?.center, limit = 8, types = listOf(QueryType.POI, QueryType.ADDRESS))
                                    searchEngine.search(it, options, object : SearchSuggestionsCallback {
                                        override fun onSuggestions(suggestions: List<SearchSuggestion>, responseInfo: ResponseInfo) {
                                            searchResults = suggestions
                                        }
                                        override fun onError(e: Exception) {}
                                    })
                                } else { searchResults = emptyList() }
                            },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            decorationBox = { if (addressQuery.isEmpty()) Text("Rechercher ", color = Color.Gray, fontSize = 15.sp); it() }
                        )
                        if (addressQuery.isNotEmpty()) {
                            IconButton(onClick = { addressQuery = ""; searchResults = emptyList() }, modifier = Modifier.size(24.dp)) {
                                Icon(Icons.Rounded.Close, null, tint = Color.Gray, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                // Filter Chips
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(brands) { (brand, logo) ->
                        val isSelected = selectedBrandFilter == brand
                        Surface(
                            onClick = { 
                                selectedBrandFilter = if (isSelected) null else brand
                                if (selectedBrandFilter != null) searchByBrand(brand)
                            },
                            modifier = Modifier.height(36.dp),
                            shape = RoundedCornerShape(18.dp),
                            color = if (isSelected) Color.Black else Color(0xFFF5F5F7),
                            border = BorderStroke(1.dp, if (isSelected) Color.Black else Color.Transparent),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (logo != null) {
                                    AsyncImage(
                                        model = logo,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        error = rememberVectorPainter(Icons.Rounded.Storefront),
                                        fallback = rememberVectorPainter(Icons.Rounded.Storefront)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                }
                                Text(brand, fontWeight = FontWeight.Medium, color = if (isSelected) Color.White else Color.Black, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }

            // --- MAIN CONTENT (MAP OR LIST) ---
            Box(modifier = Modifier.weight(1f)) {
                if (isMapMode) {
                    MapboxMap(
                        modifier = Modifier.fillMaxSize(),
                        mapViewportState = mapViewportState
                    ) {
                        nearbyStores.forEach { store ->
                            key(store.name + store.lng) {
                                ViewAnnotation(options = viewAnnotationOptions { geometry(Point.fromLngLat(store.lng, store.lat)); allowOverlap(true) }) {
                                    StoreMarker(store = store, isSelected = selectedStore?.name == store.name) {
                                        selectedStore = store
                                        mapViewportState.flyTo(
                                            CameraOptions.Builder()
                                                .center(Point.fromLngLat(store.lng, store.lat))
                                                .zoom(16.5)
                                                .pitch(60.0) // Effet 3D Uber Eats
                                                .build()
                                        )
                                    }
                                }
                            }
                        }
                    }

                    FloatingActionButton(
                        onClick = { moveToCurrentLocation() },
                        modifier = Modifier.align(Alignment.BottomEnd).padding(bottom = 20.dp, end = 20.dp),
                        containerColor = Color.White,
                        contentColor = Color.Black,
                        shape = CircleShape,
                        elevation = FloatingActionButtonDefaults.elevation(4.dp)
                    ) { Icon(Icons.Rounded.MyLocation, null) }
                } else {
                    LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(nearbyStores) { store -> ModernStoreRow(store) { cartViewModel.selectStore(store); onDismiss() } }
                    }
                }

                // Suggestions Overlay
                if (searchResults.isNotEmpty()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).align(Alignment.TopCenter),
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White,
                        shadowElevation = 8.dp,
                        border = BorderStroke(1.dp, Color(0xFFF0F0F0))
                    ) {
                        LazyColumn(modifier = Modifier.heightIn(max = 280.dp)) {
                            items(searchResults) { suggestion ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().clickable {
                                        addressQuery = suggestion.name
                                        searchResults = emptyList()
                                        searchEngine.select(suggestion, object : SearchSelectionCallback {
                                            override fun onResult(suggestion: SearchSuggestion, result: SearchResult, responseInfo: ResponseInfo) {
                                                val userLoc = if (hasLocationPermission.value) {
                                                    val loc = mutableStateOf<Location?>(null)
                                                    fusedLocationClient.lastLocation.addOnSuccessListener { loc.value = it }
                                                    loc.value
                                                } else null
                                                
                                                result.coordinate?.let { mapViewportState.flyTo(CameraOptions.Builder().center(it).zoom(16.0).pitch(45.0).build()) }
                                                mapSearchResultToStore(result, userLoc)?.let { selectedStore = it }
                                            }
                                            override fun onResults(suggestion: SearchSuggestion, results: List<SearchResult>, responseInfo: ResponseInfo) {}
                                            override fun onError(e: Exception) {}
                                            override fun onSuggestions(suggestions: List<SearchSuggestion>, responseInfo: ResponseInfo) {}
                                        })
                                    }.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.LocationOn, null, tint = Color.LightGray, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(12.dp))
                                    Column {
                                        Text(suggestion.name, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        suggestion.fullAddress?.let { Text(it, fontSize = 12.sp, color = Color.Gray) }
                                    }
                                }
                            }
                        }
                    }
                }

                // Selected Store Card
                androidx.compose.animation.AnimatedVisibility(
                    visible = selectedStore != null,
                    modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp),
                    enter = slideInVertically { it } + fadeIn(),
                    exit = slideOutVertically { it } + fadeOut()
                ) {
                    selectedStore?.let { store -> FloatingStoreActionCard(store, onSelect = { cartViewModel.selectStore(it); onDismiss() }) }
                }
            }
        }
    }
}

@Composable
fun StoreMarker(store: Store, isSelected: Boolean, onClick: () -> Unit) {
    val size by animateDpAsState(if (isSelected) 64.dp else 46.dp, label = "")
    val elevation by animateDpAsState(if (isSelected) 12.dp else 4.dp, label = "")
    
    Surface(
        onClick = onClick,
        modifier = Modifier.size(size).shadow(elevation, CircleShape),
        shape = CircleShape,
        color = Color.White,
        border = BorderStroke(if (isSelected) 3.dp else 1.dp, if (isSelected) Color(0xFF00C853) else Color.Black.copy(alpha = 0.1f))
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(if(isSelected) 6.dp else 8.dp)) {
            AsyncImage(
                model = store.logoRes,
                contentDescription = null,
                modifier = Modifier.fillMaxSize().clip(CircleShape),
                error = rememberVectorPainter(Icons.Rounded.Store),
                fallback = rememberVectorPainter(Icons.Rounded.Store)
            )
        }
    }
}

fun mapSearchResultToStore(result: SearchResult, userLocation: Location?): Store? {
    val name = result.name
    val categories = result.categories?.map { it.lowercase() } ?: emptyList()
    
    val isGrocery = categories.any { 
        it.contains("grocery") || it.contains("market") || it.contains("supermarket") || 
        it.contains("shop") || it.contains("food") || it.contains("convenience")
    }
    
    val knownBrands = listOf(
        "carrefour", "lidl", "leclerc", "intermarché", "auchan", "casino", 
        "u express", "netto", "aldi", "monoprix", "super u", "hyper u", "match", "cora", "franprix"
    )
    val isKnownBrand = knownBrands.any { name.lowercase().contains(it) }

    if (!isGrocery && !isKnownBrand) return null

    val coord = result.coordinate ?: return null
    
    // --- CALCUL DE LA DISTANCE RÉELLE ---
    var distanceStr = "À proximité"
    userLocation?.let {
        val storeLoc = Location("").apply {
            latitude = coord.latitude()
            longitude = coord.longitude()
        }
        val distanceInMeters = it.distanceTo(storeLoc)
        distanceStr = if (distanceInMeters < 1000) {
            "${distanceInMeters.toInt()} m"
        } else {
            String.format("%.1f km", distanceInMeters / 1000f)
        }
    }

    val address = result.address?.street ?: result.address?.houseNumber?.let { "$it ${result.address?.street}" } ?: "Adresse non répertoriée"
    val city = result.address?.place ?: ""

    val logo = when {
        name.lowercase().contains("carrefour") -> R.drawable.carrefour_logo_1982
        name.lowercase().contains("lidl") -> R.drawable.lidl_logo_svg
        name.lowercase().contains("leclerc") -> R.drawable.e_leclerc_logo_svg
        name.lowercase().contains("intermarché") -> R.drawable.nouveau_logo_intermarche
        name.lowercase().contains("auchan") -> R.drawable.logo_auchan__2015__svg
        else -> null
    }

    return Store(
        name = name,
        description = "Magasin à proximité",
        address = address,
        city = city,
        distance = distanceStr,
        openingHours = "08:30 - 20:30",
        isOpen = true,
        logoRes = logo,
        lng = coord.longitude(),
        lat = coord.latitude()
    )
}

@Composable
fun ModernStoreRow(store: Store, onClick: () -> Unit) {
    Surface(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick), shape = RoundedCornerShape(20.dp), color = Color.White, shadowElevation = 2.dp) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(modifier = Modifier.size(54.dp), shape = RoundedCornerShape(12.dp), color = Color(0xFFF9F9F9)) {
                AsyncImage(
                    model = store.logoRes,
                    contentDescription = null,
                    modifier = Modifier.padding(8.dp),
                    error = rememberVectorPainter(Icons.Rounded.Storefront),
                    fallback = rememberVectorPainter(Icons.Rounded.Storefront)
                )
            }
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(store.name, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Text(store.address, color = Color.Gray, fontSize = 13.sp)
            }
            Icon(Icons.Rounded.AddCircle, null, tint = Color(0xFF00B0FF))
        }
    }
}

@Composable
fun FloatingStoreActionCard(store: Store, onSelect: (Store) -> Unit) {
    Card(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp), shape = RoundedCornerShape(32.dp), colors = CardDefaults.cardColors(containerColor = Color.White), elevation = CardDefaults.cardElevation(20.dp)) {
        Column(modifier = Modifier.padding(24.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(store.name, fontWeight = FontWeight.Black, fontSize = 24.sp)
                        Spacer(Modifier.width(8.dp))
                        Surface(color = Color(0xFF00C853).copy(alpha = 0.1f), shape = RoundedCornerShape(4.dp)) {
                            Text(store.distance, color = Color(0xFF00C853), fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                        }
                    }
                    Text(store.address, color = Color.Gray, fontSize = 14.sp)
                }
                if (store.logoRes != null) {
                    Surface(modifier = Modifier.size(56.dp), shape = CircleShape, shadowElevation = 4.dp) {
                        AsyncImage(
                            model = store.logoRes,
                            contentDescription = null,
                            modifier = Modifier.padding(4.dp),
                            error = rememberVectorPainter(Icons.Rounded.Store),
                            fallback = rememberVectorPainter(Icons.Rounded.Store)
                        )
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
            Button(onClick = { onSelect(store) }, modifier = Modifier.fillMaxWidth().height(56.dp), shape = RoundedCornerShape(20.dp), colors = ButtonDefaults.buttonColors(containerColor = Color.Black)) {
                Text("Choisir ce magasin", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
            }
        }
    }
}
