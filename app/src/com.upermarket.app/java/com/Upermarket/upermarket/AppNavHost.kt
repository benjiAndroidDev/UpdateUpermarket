package com.Upermarket.upermarket

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.*
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument

@Composable
fun AppNavHost(
    navController: NavHostController,
    startDestination: String,
    authManager: AuthManager,
    cartViewModel: CartViewModel,
    favoritesViewModel: FavoritesViewModel,
    scanHistoryManager: ScanHistoryManager,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier
    ) {
        composable(Destination.HOME.route) {
            HomeScreen(favoritesViewModel, cartViewModel, navController)
        }
        composable(Destination.SEARCH.route) {
            SearchScreen(favoritesViewModel, cartViewModel)
        }
        composable(Destination.SCAN.route) {
            ScanScreen(cartViewModel, favoritesViewModel, scanHistoryManager)
        }
        composable(Destination.CHEF.route) {
            ChefScreen()
        }
        composable(Destination.SETTINGS.route) {
            SettingsScreen(authManager, false, {})
        }
        
        // Sélecteur de sous-catégories
        composable(
            route = "subcategory_picker/{parentName}",
            arguments = listOf(navArgument("parentName") { type = NavType.StringType })
        ) { backStackEntry ->
            val parentName = backStackEntry.arguments?.getString("parentName") ?: ""
            SubCategoryPickerScreen(parentName = parentName, navController = navController)
        }
        
        // Route pour les produits (CORRECTION DU CRASH ICI)
        composable(
            route = "category_products/{categoryName}/{categoryTag}",
            arguments = listOf(
                navArgument("categoryName") { type = NavType.StringType },
                navArgument("categoryTag") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            // On récupère bien categoryName et non parentName
            val categoryName = backStackEntry.arguments?.getString("categoryName") ?: ""
            val categoryTag = backStackEntry.arguments?.getString("categoryTag") ?: ""
            CategoryProductsScreen(
                categoryName = categoryName,
                categoryTag = categoryTag,
                favoritesViewModel = favoritesViewModel,
                cartViewModel = cartViewModel,
                navController = navController
            )
        }

        // Route pour le suivi de commande 3D
        composable(
            route = Destination.TRACKING.route + "/{orderId}",
            arguments = listOf(navArgument("orderId") { type = NavType.StringType })
        ) { backStackEntry ->
            val orderId = backStackEntry.arguments?.getString("orderId") ?: ""
            MapTrackingScreen(
                orderId = orderId,
                cartViewModel = cartViewModel,
                onBack = { navController.popBackStack() },
                onFinish = {
                    navController.navigate(Destination.HOME.route) {
                        popUpTo(Destination.HOME.route) { inclusive = true }
                    }
                }
            )
        }

        // Fallback pour le bouton Tracking du Bottom Bar (évite le crash IllegalArgumentException)
        composable(Destination.TRACKING.route) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.Map, null, modifier = Modifier.size(64.dp), tint = androidx.compose.ui.graphics.Color.Gray)
                    Spacer(Modifier.height(16.dp))
                    Text("Aucun suivi de commande actif", fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                    TextButton(onClick = { navController.navigate(Destination.HOME.route) }) {
                        Text("Retour à l'accueil")
                    }
                }
            }
        }
    }
}
