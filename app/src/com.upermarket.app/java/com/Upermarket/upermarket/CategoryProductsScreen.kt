package com.Upermarket.upermarket

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.benjamin.upermarket.R
import coil.compose.AsyncImage
import kotlinx.coroutines.flow.collectLatest

// Définition de la classe pour les filtres
data class VisualFilter(val name: String, val imageRes: Int)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryProductsScreen(
    categoryName: String,
    categoryTag: String,
    favoritesViewModel: FavoritesViewModel,
    cartViewModel: CartViewModel,
    navController: NavController
) {
    val context = LocalContext.current
    val searchManager = remember { MegaProductSearchManager(context) }
    var products by remember { mutableStateOf<List<Product>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var selectedProduct by remember { mutableStateOf<Product?>(null) }
    var selectedFilter by remember { mutableStateOf("Tous") }

    // --- MOTEUR DE RECONNAISSANCE D'IMAGES AMÉLIORÉ ---
    fun getBestImageFor(name: String): Int {
        val n = name.lowercase().trim()
        return when {
            (n.contains("pomme") && n.contains("terre")) || n.contains("patate") -> R.drawable.pomme_de_terre
            n.contains("entretien") || n.contains("nettoy") || n.contains("cleaning") -> R.drawable._49a910a4fe69a5b50b0a6c8_produits_dentretien_450
            n.contains("lessive") -> R.drawable._21
            n.contains("vaisselle") -> R.drawable.bio_100_logo_png_seeklogo_307686
            n.contains("papier") || n.contains("toilette") || n.contains("essui") -> R.drawable.pngtree_realistic_paper_roll_vector_template_blank_white_toilet_paper_roll_mock_png_image_1886147
            n.contains("fraise") -> R.drawable.screenshot_2026_06_19_100614
            n.contains("kiwi") -> R.drawable.pngtree_kiwi_fruit_png_kiwi_png_image_14591943
            n.contains("mangue") -> R.drawable.pngtree_sweet_mango_fruit_png_png_image_14554102
            n.contains("ananas") -> R.drawable.savefood___food_ninja___ninja_hacks____ananas
            n.contains("pomme") -> R.drawable.green_apple_with_half_slice_and_leaf_on_transparent_background_free_png
            n.contains("banane") -> R.drawable.pngtree_banana_yellow_fruit_banana_skewers_png_image_5944324
            n.contains("orange") -> R.drawable.pngtree_fresh_single_orange_fruit_isolated_on_transparent_background_png_image_11750432
            n.contains("salade") -> R.drawable.pngtree_salad_png_image_128070166
            n.contains("tomate") -> R.drawable._457e42a2cd13d8dcdd1f836e1f040ab9
            n.contains("carotte") -> R.drawable._1_2_700x700
            n.contains("oignon") -> R.drawable.pngtree_fresh_onion_on_transparent_background_png_image_21018589
            n.contains("poivron") -> R.drawable.pngtree_sweet_pepper_colorful_png_image_6343582
            n.contains("courgette") -> R.drawable.courgettess
            n.contains("hach") -> R.drawable.recette_du_steak_hache_au_airfryer
            n.contains("steak") -> R.drawable.pngtree_fresh_raw_minced_beef_steak_isolated_png_image_14636661
            n.contains("boeuf") -> R.drawable.pngtree_beef_milled_meat_png_image_13530719
            n.contains("poulet") -> R.drawable.pngtree_roasted_chicken_design_vector_png_image_15898144
            n.contains("porc") -> R.drawable.closeup_of_several_slices_of_raw_pork_loin_meat_garnished_with_fresh_parsley_isolated_on_transparent_background_png
            n.contains("saucisse") -> R.drawable.savory_grilled_sausages_with_potatoes_and_cabbage_in_a_ceramic_dish_on_a_white_background_png
            n.contains("jambon") -> R.drawable.pngtree_baked_ham_slices_thin_top_png_image_11064586
            n.contains("lardon") -> R.drawable.pngtree_pile_of_raw_diced_bacon_isolated_png_image_9937311
            n.contains("soda") || n.contains("coca") -> R.drawable._8000579_a_coca_cola_regular_pet_50cl24
            n.contains("jus") -> R.drawable.jusdefruitss
            n.contains("café") -> R.drawable.noisette
            n.contains("bière") -> R.drawable.untitled_design_48
            n.contains("vin") -> R.drawable.vin_bordeaux_rouge_chateau_haut_philippon_2023__1_
            n.contains("eau") -> R.drawable.pngtree_mineral_water_png_image_17281003
            n.contains("boisson") || n.contains("beverage") -> R.drawable._8000579_a_coca_cola_regular_pet_50cl24
            n.contains("pâte") -> R.drawable.design_sans_titre_11
            n.contains("riz") -> R.drawable._2402074_ebr_ta_riz_basmati_complet_500g_870086_2d_face_hd__1_
            n.contains("sauce") -> R.drawable.pngtree_spicy_sauces_png_image_17060847000
            n.contains("huile") -> R.drawable.yuftyfoyulgpuguy
            n.contains("biscuit") -> R.drawable.cookies_and_biscuits_transparent_png_image_6
            n.contains("lait") -> R.drawable.lt_1_2_gdl_fs_bp_50x4_1
            n.contains("fromage") -> R.drawable.pngtree_cheese_dairy_product_png_image_14659914
            n.contains("yaourt") -> R.drawable.yaourt_nature_2gr_yoplait
            n.contains("oeuf") -> R.drawable.pngtree_egg_tray_egg_box_ai_element_three_dimensional_buckle_free_pattern_png_image_11335876
            n.contains("beurre") -> R.drawable.pngtree_butters_isolated_on_white_transparent_background_png_image_17954159
            n.contains("pizza") -> R.drawable._360_f_574684775_vw9d3vkxofqdoewdpki6ortafqa6zhqg
            n.contains("glace") || n.contains("sorbet") || n.contains("magnum") || n.contains("cône") -> R.drawable.pngtree_pink_strawberry_flavour_cone_ice_cream_with_png_image_12961275
            else -> R.drawable.upermarket__7_
        }
    }

    val visualFilters = remember(categoryName, categoryTag) {
        val name = categoryName.lowercase().trim()
        val tag = categoryTag.lowercase()
        val baseImg = getBestImageFor(categoryName)
        
        when {
            tag.contains("clean") || name.contains("entretien") -> listOf(
                VisualFilter("Tous", baseImg),
                VisualFilter("Lessives", R.drawable._21),
                VisualFilter("Vaisselle", R.drawable.pv26000501_1),
                VisualFilter("Papier", R.drawable.lotus_papier_toilette_confort_sans_tube_x4_rouleaux)
            )
            tag.contains("fruit") || name.contains("fruit") -> listOf(
                VisualFilter("Tous", baseImg),
                VisualFilter("Pommes", R.drawable.pomme_fuji_felpi_2),
                VisualFilter("Bananes", R.drawable.bananes),
                VisualFilter("Fraises", R.drawable.screenshot_2026_06_19_100614),
                VisualFilter("Kiwis", R.drawable.kiwi)
            )
            tag.contains("vegetable") || name.contains("légume") -> listOf(
                VisualFilter("Tous", baseImg),
                VisualFilter("Salades", R.drawable.salade),
                VisualFilter("Tomates", R.drawable.tomate),
                VisualFilter("Patates", R.drawable.pomme_de_terre),
                VisualFilter("Carottes", R.drawable.carottes)
            )
            tag.contains("meat") || name.contains("viande") -> listOf(
                VisualFilter("Tous", baseImg),
                VisualFilter("Poulet", R.drawable.pngtree_perfectly_grilled_whole_chicken_displayed_on_a_cooling_rack_against_plain_png_image_14365188),
                VisualFilter("Boeuf", R.drawable.cote_de_boeuf),
                VisualFilter("Saucisses", R.drawable.pngtree_fresh_sausages_butchery_products_png_image_11542442)
            )
            tag.contains("ice-cream") || name.contains("glace") -> listOf(
                VisualFilter("Tous", baseImg),
                VisualFilter("Bacs", R.drawable._3274664225674_a1l1_s19),
                VisualFilter("Bâtonnets", R.drawable.magnum_blanc),
                VisualFilter("Sorbets", R.drawable.capture_d__cran_2026_04_03_152107)
            )
            tag.contains("dairy") || name.contains("laiterie") -> listOf(
                VisualFilter("Tous", baseImg),
                VisualFilter("Lait", R.drawable.lait),
                VisualFilter("Yaourts", R.drawable._4373_yaourts),
                VisualFilter("Fromages", R.drawable.fromage),
                VisualFilter("Beurre", R.drawable.beurre)
            )
            tag.contains("beverage") || name.contains("boisson") -> listOf(
                VisualFilter("Tous", baseImg),
                VisualFilter("Eaux", R.drawable.volvic),
                VisualFilter("Sodas", R.drawable.coca),
                VisualFilter("Jus", R.drawable.article_7575_article_1_tropicana_fait_peau_neuve_et_se_rapproche_des_consommateurs_20190228_141048),
                VisualFilter("Bières", R.drawable.bierre)
            )
            else -> listOf(VisualFilter("Tous", baseImg), VisualFilter("Bio", R.drawable.bio_100_logo_png_seeklogo_307686))
        }
    }

    val filteredProducts = remember(products, selectedFilter) {
        if (selectedFilter == "Tous") products
        else {
            val term = selectedFilter.lowercase().removeSuffix("s")
            products.filter { 
                it.displayName.lowercase().contains(term) || it.brands?.lowercase()?.contains(term) == true
            }
        }
    }

    LaunchedEffect(categoryTag, categoryName) {
        isLoading = true
        searchManager.searchProductsFlow(query = categoryName, categoryTag = categoryTag)
            .collectLatest { updatedList: List<Product> ->
                if (updatedList.isNotEmpty()) {
                    products = updatedList
                    isLoading = false
                }
            }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Column {
                        Text(categoryName, fontWeight = FontWeight.Black, fontSize = 20.sp)
                        Text(
                            text = if (isLoading && products.isEmpty()) "Préparation du rayon..." else "${filteredProducts.size} pépites trouvées",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF4CC768),
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Retour")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).background(Color(0xFFF8F9FA))) {
            
            // --- FILTRES GÉANTS EN AVANT ---
            LazyRow(
                modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(visualFilters) { filter ->
                    VisualFilterItem(
                        filter = filter,
                        isSelected = selectedFilter == filter.name,
                        onClick = { selectedFilter = filter.name }
                    )
                }
            }

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                if (isLoading && products.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = Color(0xFF555555))
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        items(filteredProducts) { product ->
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
        }
    }

    if (selectedProduct != null) {
        ProductDetailSheet(
            product = selectedProduct!!,
            isFavorite = favoritesViewModel.isFavorite(selectedProduct!!),
            onToggleFavorite = { favoritesViewModel.toggleFavorite(selectedProduct!!) },
            onAddToCart = { price -> cartViewModel.addToCart(selectedProduct!!, price); selectedProduct = null },
            onDismiss = { selectedProduct = null }
        )
    }
}

@Composable
fun VisualFilterItem(filter: VisualFilter, isSelected: Boolean, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clickable(onClick = onClick)
            .width(100.dp)
    ) {
        Surface(
            modifier = Modifier
                .size(100.dp)
                .shadow(
                    elevation = if (isSelected) 20.dp else 4.dp, 
                    shape = RoundedCornerShape(28.dp), 
                    spotColor = if (isSelected) Color(0xFF5A5A5A) else Color.Black.copy(alpha = 0.2f)
                ),
            shape = RoundedCornerShape(28.dp),
            color = Color.White
        ) {
            Box(contentAlignment = Alignment.Center) {
                AsyncImage(
                    model = filter.imageRes,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(28.dp)),
                    contentScale = ContentScale.Crop,
                    error = rememberVectorPainter(Icons.Rounded.Category),
                    fallback = rememberVectorPainter(Icons.Rounded.Category)
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = filter.name,
            color = if (isSelected) Color(0xFF555555) else Color.Black,
            fontWeight = if (isSelected) FontWeight.Black else FontWeight.ExtraBold,
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
