package com.Upermarket.upermarket

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.benjamin.upermarket.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URL
import java.net.URLEncoder

data class Brand(val name: String, val logoRes: Int, val storeUrl: String)

suspend fun searchHomeAddresses(query: String): List<String> = withContext(Dispatchers.IO) {
    if (query.length < 3) return@withContext emptyList()
    try {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val response = URL("https://api-adresse.data.gouv.fr/search/?q=$encoded&limit=5").readText()
        val features = JSONObject(response).getJSONArray("features")
        val results = mutableListOf<String>()
        for (i in 0 until features.length()) {
            results.add(features.getJSONObject(i).getJSONObject("properties").getString("label"))
        }
        results
    } catch (e: Exception) { emptyList() }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    favoritesViewModel: FavoritesViewModel,
    cartViewModel: CartViewModel,
    navController: NavController
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var currentAddress by remember { mutableStateOf("Paris") }
    var showAddressSheet by remember { mutableStateOf(false) }
    var showStorePicker by remember { mutableStateOf(false) }

    val categories = listOf(
        Category("Fruits", R.drawable.ninos_what_makes_a_fruit_a_fruit, 0xFFFFE0E0L, "en:fruits"),
        Category("Légumes", R.drawable.ae8d5014_6d02_4751_b557_ba80cd867d56_adobestock1133614671_scaled, 0xFFE0FFE0L, "en:vegetables"),
        Category("Viandes", R.drawable.cote_de_boeuf_a_l_os, 0xFFFFE0B2L, "en:meats"),
        Category("Boissons", R.drawable._8000579_a_coca_cola_regular_pet_50cl24, 0xFFE1F5FEL, "en:beverages"),
        Category("Épicerie", R.drawable.sans_titre_3_0_62debca56f27d, 0xFFF3E5F5L, "en:groceries"),
        Category("Surgelés", R.drawable._57950043_flocon_de_neige_cristal_clair_hiver_scene_pour_vacances_arriere_plans_et_dessins_photo, 0xFFE0F7FAL, "en:frozen-foods"),
        Category("Glaces", R.drawable.mix_a_glace_italienne_arome_naturel_vanille_pur_prestige_468, 0xFFE1F5FEL, "en:ice-creams"),
        Category("Frais", R.drawable.go_plateforme_alimentaire, 0xFFFFF9C4L, "en:fresh-foods"),
        Category("Laiterie", R.drawable.lacteos, 0xFFF5F5F5L, "en:dairies"),
        Category("Charcut.", R.drawable._154504_w1024h1024c1cx600cy337cxt0cyt0cxb1200cyb675, 0xFFFBE9E7L, "en:charcuteries"),
        Category("Entretien", R.drawable.sdb, 0xFFE8EAF6L, "en:cleaning-products"),
        Category("P.Déjeuner", R.drawable.petit_d_jeuner_sain_et_gourmand_soignon_2, 0xFFFFF3E0L, "en:breakfast-cereals")
    )

    val allBrands = listOf(
        Brand("Lidl", R.drawable.lidl_logo_svg, "https://www.lidl.fr"),
        Brand("Carrefour", R.drawable._5a0c72729642de34b6b65ce7, "https://www.carrefour.fr"),
        Brand("E.Leclerc", R.drawable._5a1c2d93f65d84088faf13cd, "https://www.e.leclerc"),
        Brand("Auchan", R.drawable.nouveau_logo_auchan, "https://www.auchan.fr"),
        Brand("Intermarché", R.drawable.nouveau_logo_intermarche, "https://www.intermarche.com"),
        Brand("Casino", R.drawable.casino_supermarket_logo, "https://www.casinosupermarches.fr"),
        Brand("Netto", R.drawable.image2_1, "https://www.netto.fr"),
        Brand("Monoprix", R.drawable._5a1c2d20f65d84088faf13c4, "https://www.monoprix.fr"),
        Brand("Franprix", R.drawable.franprixxx, "https://www.franprix.fr"),
        Brand("Super U", R.drawable.images, "https://www.magasins-u.com/"),
        Brand("Grand Frais", R.drawable.logo_grand_frais, "https://www.grandfrais.com") ,
                Brand("Aldi", R.drawable.aldi, "https://www.aldi.fr/")

    )

    val brandListState = rememberLazyListState()
    LaunchedEffect(Unit) {
        while (true) {
            brandListState.animateScrollBy(
                value = 500f,
                animationSpec = tween(durationMillis = 5000, easing = LinearEasing)
            )
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color(0xFFF8F9FA),
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Upermarket", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black)
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(60.dp)
                            .shadow(12.dp, RoundedCornerShape(30.dp), ambientColor = Color(0xFF00C853).copy(alpha = 0.2f), spotColor = Color(0xFF00C853).copy(alpha = 0.2f)),
                        shape = RoundedCornerShape(30.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, Color(0xFFEEEEEE))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                onClick = { showStorePicker = true },
                                modifier = Modifier.size(44.dp),
                                shape = CircleShape,
                                color = Color(0xFFF5F5F5)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    AsyncImage(
                                        model = R.drawable.map,
                                        contentDescription = "Carte",
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                            
                            Spacer(Modifier.width(12.dp))
                            
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { showAddressSheet = true }
                            ) {
                                Text(
                                    "Livraison à",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.Gray,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    currentAddress,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.Black
                                )
                            }
                            
                            Surface(
                                modifier = Modifier.size(44.dp),
                                shape = CircleShape,
                                color = Color(0xFF00C853)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Search, null, tint = Color.White, modifier = Modifier.size(22.dp))
                                }
                            }
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(8.dp))
                SectionHeader("Nos Enseignes")
                
                LazyRow(
                    state = brandListState,
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(allBrands + allBrands + allBrands) { brand ->
                        BrandCard(brand) {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(brand.storeUrl))
                            context.startActivity(intent)
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(24.dp))
                SectionHeader("Rayons")
                Column(modifier = Modifier.padding(horizontal = 12.dp)) {
                    categories.chunked(3).forEach { rowItems ->
                        Row(modifier = Modifier.fillMaxWidth()) {
                            rowItems.forEach { cat ->
                                ModernCategoryItem(category = cat, modifier = Modifier.weight(1f), onClick = { 
                                    val encoded = android.net.Uri.encode(cat.name)
                                    navController.navigate("subcategory_picker/$encoded")
                                })
                            }
                            if (rowItems.size < 3) { repeat(3 - rowItems.size) { Spacer(Modifier.weight(1f)) } }
                        }
                    }
                }
            }
        }

        if (showAddressSheet) {
            ModalBottomSheet(onDismissRequest = { showAddressSheet = false }, containerColor = Color.White) {
                AddressSearchContent(onAddressSelected = { currentAddress = it; showAddressSheet = false })
            }
        }

        if (showStorePicker) {
            ModalBottomSheet(
                onDismissRequest = { showStorePicker = false },
                containerColor = Color.White,
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ) {
                StorePickerSheet(
                    cartViewModel = cartViewModel,
                    onDismiss = { showStorePicker = false }
                )
            }
        }
    }
}

@Composable
fun AddressSearchContent(onAddressSelected: (String) -> Unit) {
    var query by remember { mutableStateOf("") }
    var suggestions by remember { mutableStateOf(listOf<String>()) }
    val scope = rememberCoroutineScope()

    Column(modifier = Modifier.fillMaxWidth().padding(24.dp).navigationBarsPadding()) {
        Text("Où souhaitez-vous être livré ?", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black)
        Spacer(Modifier.height(20.dp))
        OutlinedTextField(
            value = query,
            onValueChange = { query = it; scope.launch { suggestions = searchHomeAddresses(it) } },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Tapez une ville ou une adresse...") },
            leadingIcon = { Icon(Icons.Rounded.Search, null, tint = Color(0xFF00C853)) },
            shape = RoundedCornerShape(16.dp)
        )
        Spacer(Modifier.height(20.dp))
        suggestions.forEach { suggestion ->
            Row(modifier = Modifier.fillMaxWidth().clickable { onAddressSelected(suggestion) }.padding(16.dp)) {
                Icon(Icons.Rounded.LocationOn, null, tint = Color(0xFF00C853))
                Spacer(Modifier.width(16.dp))
                Text(suggestion)
            }
        }
    }
}

@Composable
fun BrandCard(brand: Brand, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .size(90.dp)
            .padding(4.dp)
            .shadow(12.dp, CircleShape, spotColor = Color.Black.copy(alpha = 0.3f))
            .clickable(onClick = onClick),
        shape = CircleShape,
        color = Color.White
    ) {
        Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
            AsyncImage(
                model = brand.logoRes,
                contentDescription = brand.name,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit
            )
        }
    }
}

@Composable
fun ModernCategoryItem(category: Category, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(
        modifier = modifier
            .padding(4.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            modifier = Modifier.size(75.dp),
            shape = CircleShape,
            color = category.composeColor
        ) {
            AsyncImage(
                model = category.imageRes,
                contentDescription = category.name,
                modifier = Modifier.fillMaxSize().padding(15.dp).clip(CircleShape),
                contentScale = ContentScale.Crop
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = category.name,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            ),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun SectionHeader(title: String) {
    Text(text = title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold, fontSize = 18.sp), modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
}
