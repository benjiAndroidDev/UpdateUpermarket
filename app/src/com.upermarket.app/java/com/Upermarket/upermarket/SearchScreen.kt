package com.Upermarket.upermarket

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    favoritesViewModel: FavoritesViewModel, 
    cartViewModel: CartViewModel,
    initialQuery: String? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val searchManager = remember { MegaProductSearchManager(context) }
    
    var query by remember { mutableStateOf(initialQuery ?: "") }
    var results by remember { mutableStateOf<List<Product>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var selectedProduct by remember { mutableStateOf<Product?>(null) }
    
    // Filtres
    var selectedFilter by remember { mutableStateOf("Tous") }
    val filters = listOf("Tous", "Nutri-Score A", "Bio", "Sans Additifs")

    val filteredResults = remember(results, selectedFilter) {
        when (selectedFilter) {
            "Nutri-Score A" -> results.filter { it.nutriscore?.lowercase() == "a" }
            "Bio" -> results.filter { it.name?.contains("bio", ignoreCase = true) == true }
            "Sans Additifs" -> results.filter { (it.additivesCount ?: 0) == 0 }
            else -> results
        }
    }

    LaunchedEffect(initialQuery) {
        if (!initialQuery.isNullOrBlank()) {
            query = initialQuery
            isLoading = true
            searchManager.searchProductsFlow(query = query).collectLatest {
                results = it
                isLoading = false
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(Color.White)) {
        // 1. Barre de recherche
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            placeholder = { Text("Rechercher un produit...") },
            leadingIcon = { Icon(Icons.Rounded.Search, null, tint = Color.Gray) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = ""; results = emptyList() }) {
                        Icon(Icons.Rounded.Close, null)
                    }
                }
            },
            shape = RoundedCornerShape(16.dp),
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = {
                if (query.isNotBlank()) {
                    isLoading = true
                    scope.launch {
                        searchManager.searchProductsFlow(query = query).collectLatest {
                            results = it
                            isLoading = false
                        }
                    }
                }
            }),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color(0xFF00C853),
                unfocusedBorderColor = Color.LightGray.copy(alpha = 0.5f)
            )
        )

        // 2. Barre de filtres (Chips)
        LazyRow(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(filters) { filter ->
                FilterChip(
                    selected = selectedFilter == filter,
                    onClick = { selectedFilter = filter },
                    label = { Text(filter) },
                    shape = RoundedCornerShape(12.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color(0xFF00C853),
                        selectedLabelColor = Color.White
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        borderColor = Color.LightGray.copy(alpha = 0.5f),
                        enabled = true,
                        selected = selectedFilter == filter
                    )
                )
            }
        }

        if (isLoading && results.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Color(0xFF00C853))
            }
        } else if (filteredResults.isEmpty() && query.isNotEmpty() && !isLoading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Aucun résultat pour \"$selectedFilter\"", color = Color.Gray)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filteredResults, key = { it.code ?: it.name ?: "" }) { product ->
                    SearchProductRow(
                        product = product,
                        isFavorite = favoritesViewModel.isFavorite(product),
                        onToggleFavorite = { favoritesViewModel.toggleFavorite(product) },
                        onClick = { selectedProduct = product }
                    )
                }
            }
        }
    }

    if (selectedProduct != null) {
        ProductDetailSheet(
            product = selectedProduct!!,
            isFavorite = favoritesViewModel.isFavorite(selectedProduct!!),
            onToggleFavorite = { favoritesViewModel.toggleFavorite(selectedProduct!!) },
            onAddToCart = { price -> 
                cartViewModel.addToCart(selectedProduct!!, price)
                selectedProduct = null
            },
            onDismiss = { selectedProduct = null }
        )
    }
}

@Composable
fun SearchProductRow(
    product: Product, 
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .shadow(2.dp, RoundedCornerShape(24.dp)),
        shape = RoundedCornerShape(24.dp),
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFF5F5F5))
    ) {
        Row(
            modifier = Modifier.padding(12.dp), 
            verticalAlignment = Alignment.CenterVertically
        ) {
            // IMAGE "STUDIO"
            Surface(
                modifier = Modifier
                    .size(90.dp)
                    .clip(RoundedCornerShape(18.dp)),
                color = Color.White,
                border = BorderStroke(1.dp, Color(0xFFFAFAFA))
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(8.dp)) {
                    AsyncImage(
                        model = product.imageUrl,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = androidx.compose.ui.layout.ContentScale.Fit
                    )
                }
            }
            
            Spacer(Modifier.width(16.dp))
            
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = product.displayName, 
                    fontWeight = FontWeight.Black, 
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = 16.sp,
                    color = Color(0xFF1D1B20)
                )
                Text(
                    text = product.brands ?: "Marque inconnue", 
                    style = MaterialTheme.typography.labelMedium, 
                    color = Color.Gray,
                    fontWeight = FontWeight.Medium
                )
                
                if (product.nutriscore != null && product.nutriscore.lowercase() != "unknown") {
                    Spacer(Modifier.height(8.dp))
                    NutriScoreBadgeModern(product.nutriscore)
                }
            }
            
            IconButton(onClick = onToggleFavorite) {
                Icon(
                    imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = null,
                    tint = if (isFavorite) Color(0xFFFF2D55) else Color.LightGray
                )
            }
        }
    }
}

@Composable
fun NutriScoreBadgeModern(score: String?) {
    val cleanScore = score?.lowercase()?.trim() ?: ""
    if (cleanScore.isEmpty() || cleanScore == "unknown") return

    val (color, letter) = when (cleanScore) {
        "a" -> Color(0xFF038141) to "A"
        "b" -> Color(0xFF85BB2F) to "B"
        "c" -> Color(0xFFFECB02) to "C"
        "d" -> Color(0xFFEE8100) to "D"
        "e" -> Color(0xFFE63E11) to "E"
        else -> return
    }

    Surface(
        color = color.copy(alpha = 0.1f),
        shape = CircleShape,
        border = BorderStroke(1.dp, color.copy(alpha = 0.2f))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .background(color, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = letter,
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black
                )
            }
            Spacer(Modifier.width(6.dp))
            Text(
                text = "Nutri-Score",
                color = color,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}
