package com.Upermarket.upermarket

import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import coil.compose.rememberAsyncImagePainter
import com.benjamin.upermarket.R

data class SubCategory(
    val name: String,
    val tag: String,
    val imageRes: Int
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubCategoryPickerScreen(
    parentName: String,
    navController: NavController
) {
    val subCategories = when (parentName) {
        "Petit déjeuner", "P.Déjeuner" -> listOf(
            SubCategory("Céréales enfants", "en:children-s-breakfast-cereals", R.drawable.istockphoto_1203972726_612x612),
            SubCategory("Céréales adultes", "en:breakfast-cereals", R.drawable.pngtree_cereal_grains_in_circle_png_image_15404302),
            SubCategory("Mueslis et Avoines", "en:mueslis,en:oat-flakes", R.drawable.flocon_bio_avoine_sans_gluten_grillon_d_or_500g),
            SubCategory("Biscottes et Pains grillés", "en:rusks,en:toasts", R.drawable._01_bp_biscottes_tranches_sans_sel),
            SubCategory("Pâtes à tartiner et Miels", "en:spreads,en:honeys", R.drawable.pate_a_tartiner_ouf_noisette_funky_veggie),
            SubCategory("Confitures", "en:jams", R.drawable.packshots__025_bonnemaman_abrikozen),
            SubCategory("Viennoiseries", "en:viennoiseries", R.drawable.viennoiseriesss)
        )
        "Fruits" -> listOf(
            SubCategory("Pommes", "en:apples", R.drawable.pomme_fuji_felpi_2),
            SubCategory("Bananes", "en:bananas", R.drawable.bananes),
            SubCategory("Oranges", "en:oranges", R.drawable.pngtree_fresh_single_orange_fruit_isolated_on_transparent_background_png_image_11750432),
            SubCategory("Fraises", "en:strawberries", R.drawable.fraises),
            SubCategory("Kiwis", "en:kiwis", R.drawable.kiwii),
            SubCategory("Mangues", "en:mangoes", R.drawable.mangues),
            SubCategory("Ananas", "en:pineapples", R.drawable.pineaple)
        )
        "Légumes" -> listOf(
            SubCategory("Salades", "en:salads", R.drawable.pngtree_salad_png_image_12807016),
            SubCategory("Tomates", "en:tomatoes", R.drawable._457e42a2cd13d8dcdd1f836e1f040ab9),
            SubCategory("Pommes de terre", "en:potatoes", R.drawable.pomme_de_terre),
            SubCategory("Carottes", "en:carrots", R.drawable._1_2_700x700),
            SubCategory("Oignons", "en:onions", R.drawable.pngtree_fresh_onion_on_transparent_background_png_image_21018589),
            SubCategory("Poivrons", "en:peppers", R.drawable.pngtree_sweet_pepper_colorful_png_image_6343582),
            SubCategory("Courgettes", "en:zucchinis", R.drawable.courgettess)
        )
        "Viandes" -> listOf(
            SubCategory("Poulet", "en:poultry", R.drawable.pngtree_roasted_chicken_design_vector_png_image_15898144),
            SubCategory("Boeuf", "en:beef", R.drawable.pngtree_beef_milled_meat_png_image_13530719),
            SubCategory("Steaks hachés", "en:ground-meat-steaks", R.drawable.pngtree_fresh_raw_minced_beef_steak_isolated_png_image_14636661),
            SubCategory("Porc", "en:pork", R.drawable.closeup_of_several_slices_of_raw_pork_loin_meat_garnished_with_fresh_parsley_isolated_on_transparent_background_png),
            SubCategory("Saucisses", "en:sausages", R.drawable.savory_grilled_sausages_with_potatoes_and_cabbage_in_a_ceramic_dish_on_a_white_background_png)
        )
        "Entretien" -> listOf(
            SubCategory("Lessives", "en:laundry-detergents", R.drawable._03346020026512_d1c1_s06),
            SubCategory("Adoucissants", "en:fabric-softeners", R.drawable.adoucissant_dettol_frais_actif_basses_temp_ratures_1_5_199920),
            SubCategory("Nettoyants vaisselle", "en:dishwashing-detergents", R.drawable.liquide_vaisselle_paic_pdt01424),
            SubCategory("Produits nettoyants", "en:cleaning-products", R.drawable.sdb),
            SubCategory("Essui-tout", "en:paper-towels", R.drawable.papier_essuie_tout),
            SubCategory("Papier toilette", "en:toilet-papers", R.drawable._1816_large_default)
        )
        "Charcut.", "Charcuterie" -> listOf(
            SubCategory("Jambons", "en:hams", R.drawable.jambon_a_poeler),
            SubCategory("Lardons et Bacon", "en:lardons,en:bacons", R.drawable.mount_grace_bacon_lardons),
            SubCategory("Saucissons", "en:saucissons", R.drawable.saucissons),
            SubCategory("Charcuteries de volaille", "en:poultry-charcuteries", R.drawable.volaille)
        )
        "Frais" -> listOf(
            SubCategory("Traiteur", "en:meals", R.drawable.traiteurrr),
            SubCategory("Plats préparés", "en:prepared-meals", R.drawable._162838_poulet_sauce_citron_et_boulgour),
            SubCategory("Sandwichs", "en:sandwiches", R.drawable.country_ham_sandwiches_exps_ft23_25769_st_1219_8),
            SubCategory("Pâtes fraîches", "en:fresh-pastas", R.drawable._2305083_pan_les_creatives_fusilli_500g_833982_2d_face_hd)
        )
        "Surgelés" -> listOf(
            SubCategory("Pizzas surgelées", "en:frozen-pizzas", R.drawable.images__1_),
            SubCategory("Bac de Glaces", "en:ice-cream-tubs,en:dairy-ice-cream,en:ice-creams,en:frozen-desserts", R.drawable.screenshot_2026_05_18_162443),
            SubCategory("Bâtonnets et Cônes", "en:ice-cream-bars,en:ice-cream-cones", R.drawable.big_1_21120179),
            SubCategory("Sorbets", "en:sorbets", R.drawable.sorbet),
            SubCategory("Légumes surgelés", "en:frozen-vegetables", R.drawable.vpayesyg2027),
            SubCategory("Plats cuisinés surgelés", "en:frozen-ready-meals", R.drawable._3083681117042_3)
        )
        "Glaces" -> listOf(
            SubCategory("Bacs de Glaces", "en:ice-cream-tubs,en:dairy-ice-cream,en:ice-creams,en:frozen-desserts", R.drawable._5df37d4ff92d6213c47671009e3c8799),
            SubCategory("Bâtonnets & Magnums", "en:ice-cream-bars,en:magnums", R.drawable.big_1_21120179),
            SubCategory("Cônes glacés", "en:ice-cream-cones", R.drawable.conesss),
            SubCategory("Sorbets aux fruits", "en:sorbets", R.drawable.sorbet),
            SubCategory("Mochi glacés", "en:mochis,en:frozen-mochi", R.drawable.mochi_glaces__amediathhh),
            SubCategory("Desserts glacés", "en:frozen-desserts,en:frozen-cakes", R.drawable._10387_w1024h1024c1cx1598cy2321)
        )
        "Boissons" -> listOf(
            SubCategory("Eaux", "en:waters", R.drawable.bouteille),
            SubCategory("Sodas", "en:sodas", R.drawable.soda),
            SubCategory("Jus de fruits", "en:fruit-juices", R.drawable.jusdefruitss),
            SubCategory("Thés et Infusions", "en:teas,en:herbal-teas", R.drawable.pngtree_green_tea_with_fresh_leaves_png_image_14744620),
            SubCategory("Café", "en:coffees", R.drawable.noisette),
            SubCategory("Bières", "en:beers", R.drawable.untitled_design_48),
            SubCategory("Vins", "en:wines", R.drawable.vin_bordeaux_rouge_chateau_haut_philippon_2023__1_)
        )
        "Laiterie" -> listOf(
            SubCategory("Yaourts", "en:yogurts", R.drawable.yaourt_nature_2gr_yoplait),
            SubCategory("Fromages", "en:cheeses", R.drawable.pngtree_cheese_dairy_product_png_image_14659914),
            SubCategory("Lait", "en:milks", R.drawable.lt_1_2_gdl_fs_bp_50x4_1),
            SubCategory("Oeufs", "en:eggs", R.drawable.pngtree_two_beautiful_egg_png_image_7261940),
            SubCategory("Beurre et Crème", "en:butters,en:creams", R.drawable.beurre_micropain_8g_doux_1kg_280x280)
        )
        "Épicerie" -> listOf(
            SubCategory("Pâtes", "en:pastas", R.drawable.design_sans_titre_11),
            SubCategory("Riz", "en:rices", R.drawable._2402074_ebr_ta_riz_basmati_complet_500g_870086_2d_face_hd__1_),
            SubCategory("Sauces", "en:sauces", R.drawable.pngtree_spicy_sauces_png_image_17060847000),
            SubCategory("Huiles", "en:oils", R.drawable.yuftyfoyulgpuguy),
            SubCategory("Biscuits", "en:biscuits", R.drawable.cookies_and_biscuits_transparent_png_image_6),
            SubCategory("Sel et Sucre", "en:salts,en:sugars", R.drawable.labaleine_bv_350_essentiel_bd)
        )
        else -> listOf(
            SubCategory("Tous les produits", parentName, R.drawable.upermarket__7_)
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = parentName,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        color = Color(0xFF1D1B20)
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Retour",
                            tint = Color(0xFF1976D2)
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { /* Recherche */ }) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Rechercher",
                            tint = Color(0xFF1976D2)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(Color.White)
        ) {
            items(subCategories) { subCat ->
                SubCategoryItem(subCat) {
                    val encodedName = Uri.encode(subCat.name)
                    val encodedTag = Uri.encode(subCat.tag)
                    navController.navigate("category_products/$encodedName/$encodedTag")
                }
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    thickness = 0.5.dp,
                    color = Color.LightGray.copy(alpha = 0.5f)
                )
            }
        }
    }
}

@Composable
fun SubCategoryItem(
    subCategory: SubCategory,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier.size(64.dp),
            shape = CircleShape,
            color = Color(0xFFF5F5F7),
            shadowElevation = 2.dp
        ) {
            Image(
                painter = rememberAsyncImagePainter(subCategory.imageRes),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().clip(CircleShape)
            )
        }

        Spacer(Modifier.width(20.dp))

        Text(
            text = subCategory.name,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontWeight = FontWeight.SemiBold,
                fontSize = 18.sp,
                color = Color(0xFF1D1B20)
            ),
            modifier = Modifier.weight(1f)
        )

        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = Color.LightGray,
            modifier = Modifier.size(24.dp)
        )
    }
}
