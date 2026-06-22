package com.Upermarket.upermarket

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import coil.compose.rememberAsyncImagePainter
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.benjamin.upermarket.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalAnimationApi::class)
@Composable
fun CartSheet(
    cartViewModel: CartViewModel,
    favoritesViewModel: FavoritesViewModel,
    navController: NavController,
    onTrackClick: (String) -> Unit = {}
) {
    var selectedProduct by remember { mutableStateOf<Product?>(null) }
    var showCheckoutOptions by remember { mutableStateOf(false) }
    var showDrivePicker by remember { mutableStateOf(false) }
    var isOrderConfirming by remember { mutableStateOf(false) }
    var isOrderSuccess by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    Column(
        modifier = Modifier
            .fillMaxHeight(0.95f)
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 20.dp)) {
            Column {
                Text("Mon Panier", style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Black, letterSpacing = (-1).sp), color = Color.Black)
                Text("${cartViewModel.itemCount} articles sélectionnés", style = MaterialTheme.typography.bodyMedium, color = Color.Gray)
            }
        }

        if (cartViewModel.cartItems.isEmpty()) {
            EmptyCartView()
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(cartViewModel.cartItems) { item ->
                    ModernCartProductCard(item = item, cartViewModel = cartViewModel, onProductClick = { selectedProduct = item.product })
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
                color = Color.White,
                shadowElevation = 32.dp
            ) {
                Column(modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp).navigationBarsPadding()) {
                    Surface(
                        onClick = { showCheckoutOptions = true },
                        modifier = Modifier.fillMaxWidth().height(64.dp),
                        shape = RoundedCornerShape(18.dp),
                        color = Color(0xFFF2F2F7),
                        border = BorderStroke(1.dp, Color.Black.copy(0.03f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val logoToDisplay = when {
                                (cartViewModel.selectedStore?.logoRes ?: 0) != 0 -> cartViewModel.selectedStore?.logoRes!!
                                cartViewModel.selectedDriveLogo != 0 -> cartViewModel.selectedDriveLogo
                                else -> R.drawable.truck
                            }
                            
                            Image(
                                painter = rememberAsyncImagePainter(logoToDisplay),
                                contentDescription = null,
                                modifier = Modifier.size(28.dp),
                                contentScale = ContentScale.Fit
                            )
                            
                            Spacer(Modifier.width(16.dp))
                            
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    if(cartViewModel.selectedDrive == "Drive") "Mode de retrait" else cartViewModel.selectedDrive,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = Color.Black,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if(cartViewModel.selectedDrive != "Drive") {
                                    Text("Magasin sélectionné", color = Color.Gray, fontSize = 11.sp)
                                }
                            }
                            
                            Icon(Icons.Rounded.ChevronRight, null, modifier = Modifier.size(20.dp), tint = Color.Gray)
                        }
                    }

                    Spacer(Modifier.height(20.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Total TTC", color = Color.Gray, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            Text(
                                "${String.format(Locale.FRANCE, "%.2f", cartViewModel.totalPrice)} €", 
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black, letterSpacing = (-0.5).sp), 
                                color = Color(0xFF007AFF)
                            )
                        }
                        
                        Button(
                            onClick = { 
                                if (!isOrderConfirming && !isOrderSuccess) {
                                    scope.launch {
                                        try {
                                            val toneG = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 100)
                                            toneG.startTone(ToneGenerator.TONE_PROP_ACK, 200)
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        } catch (e: Exception) { }
                                        isOrderConfirming = true
                                        delay(1500)
                                        isOrderConfirming = false
                                        isOrderSuccess = true
                                    }
                                }
                            },
                            modifier = Modifier.height(60.dp).widthIn(min = 170.dp).shadow(if(!isOrderSuccess) 20.dp else 0.dp, RoundedCornerShape(20.dp), spotColor = Color.Black.copy(alpha = 0.4f)),
                            shape = RoundedCornerShape(20.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = if(isOrderSuccess) Color(0xFF00C853) else Color.Black, contentColor = Color.White)
                        ) {
                            AnimatedContent(targetState = isOrderConfirming || isOrderSuccess, label = "") { state ->
                                if (isOrderConfirming) {
                                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(22.dp), strokeWidth = 3.dp)
                                } else if (isOrderSuccess) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.CheckCircle, null, modifier = Modifier.size(24.dp), tint = Color.White)
                                        Spacer(Modifier.width(8.dp))
                                        Text("Payé", fontWeight = FontWeight.Black, fontSize = 17.sp)
                                    }
                                } else {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text("Commander", fontSize = 17.sp, fontWeight = FontWeight.Black)
                                        Spacer(Modifier.width(8.dp))
                                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCheckoutOptions) {
        ModalBottomSheet(onDismissRequest = { showCheckoutOptions = false }) {
            CheckoutOptionsSheet(onDriveClick = { showCheckoutOptions = false; showDrivePicker = true }, onConfirm = { showCheckoutOptions = false })
        }
    }

    if (showDrivePicker) {
        ModalBottomSheet(onDismissRequest = { showDrivePicker = false }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
            StorePickerSheet(cartViewModel = cartViewModel, onDismiss = { showDrivePicker = false })
        }
    }

    if (selectedProduct != null) {
        ProductDetailSheet(product = selectedProduct!!, isFavorite = favoritesViewModel.isFavorite(selectedProduct!!), onToggleFavorite = { favoritesViewModel.toggleFavorite(selectedProduct!!) }, onAddToCart = { price -> cartViewModel.addToCart(selectedProduct!!, price); selectedProduct = null }, onDismiss = { selectedProduct = null })
    }

    if (isOrderSuccess) {
        androidx.compose.ui.window.Dialog(onDismissRequest = { isOrderSuccess = false }, properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)) {
            OrderSuccessSummary(
                storeName = cartViewModel.selectedStore?.name ?: cartViewModel.selectedDrive,
                storeAddress = cartViewModel.selectedStore?.address ?: "Retrait en magasin",
                logo = cartViewModel.selectedStore?.logoRes ?: cartViewModel.selectedDriveLogo,
                total = cartViewModel.totalPrice,
                items = cartViewModel.cartItems,
                onTrackClick = { orderId -> isOrderSuccess = false; navController.navigate(Destination.TRACKING.route + "/$orderId") },
                onClose = { isOrderSuccess = false }
            )
        }
    }
}

@Composable
fun CheckoutOptionsSheet(onDriveClick: () -> Unit, onConfirm: () -> Unit) {
    Column(modifier = Modifier.padding(horizontal = 24.dp, vertical = 32.dp).navigationBarsPadding()) {
        Text("Réception de commande", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Black), letterSpacing = (-0.5).sp)
        Spacer(Modifier.height(24.dp))
        CheckoutOptionItem(title = "Dans 25 minutes", subtitle = "Livraison à domicile • 2,99 €", imageRes = R.drawable.car_black, isHighlight = true, onClick = onConfirm)
        Spacer(Modifier.height(16.dp))
        CheckoutOptionItem(title = "Prêt en 5 minutes", subtitle = "Retrait Drive • Gratuit", imageRes = R.drawable.car_black, isHighlight = false, onClick = onDriveClick)
        Spacer(Modifier.height(40.dp))
        Button(onClick = onConfirm, modifier = Modifier.fillMaxWidth().height(60.dp), shape = RoundedCornerShape(18.dp), colors = ButtonDefaults.buttonColors(containerColor = Color.Black)) {
            Text("Confirmer le choix", fontSize = 16.sp, fontWeight = FontWeight.Black)
        }
    }
}

@Composable
fun CheckoutOptionItem(title: String, subtitle: String, imageRes: Int, isHighlight: Boolean, onClick: () -> Unit) {
    Surface(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick), shape = RoundedCornerShape(24.dp), color = if (isHighlight) Color.Black else Color(0xFFF2F2F7), border = BorderStroke(1.dp, Color.Black.copy(alpha = 0.05f))) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(modifier = Modifier.size(56.dp), shape = RoundedCornerShape(16.dp), color = if (isHighlight) Color.White.copy(alpha = 0.15f) else Color.White) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(10.dp)) {
                    Image(painter = rememberAsyncImagePainter(imageRes), contentDescription = null, modifier = Modifier.size(36.dp), contentScale = ContentScale.Fit)
                }
            }
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Black, fontSize = 18.sp, color = if (isHighlight) Color.White else Color.Black)
                Text(subtitle, color = if (isHighlight) Color.White.copy(alpha = 0.6f) else Color.Gray, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            }
            if (isHighlight) Icon(Icons.Rounded.Timer, null, tint = Color.White, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
fun ModernCartProductCard(item: CartItem, cartViewModel: CartViewModel, onProductClick: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    Surface(modifier = Modifier.fillMaxWidth().clickable(onClick = onProductClick), shape = RoundedCornerShape(18.dp), color = Color.White, border = BorderStroke(1.dp, Color.Black.copy(alpha = 0.03f))) {
        Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(70.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xFFF9F9F9)), contentAlignment = Alignment.Center) {
                Image(painter = rememberAsyncImagePainter(item.product.imageUrl), contentDescription = null, modifier = Modifier.size(50.dp), contentScale = ContentScale.Fit)
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = item.product.name ?: "Produit", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 13.sp, letterSpacing = (-0.2).sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(text = item.product.brands ?: "Upermarket", style = MaterialTheme.typography.bodySmall, color = Color.Gray.copy(alpha = 0.7f), fontSize = 11.sp)
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(text = "${String.format(Locale.FRANCE, "%.2f", item.price)} €", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black, fontSize = 15.sp), color = Color.Black)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(onClick = { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); cartViewModel.updateQuantity(item.product, item.quantity - 1) }, modifier = Modifier.size(24.dp), shape = CircleShape, color = Color.Transparent, border = BorderStroke(1.dp, Color.Black.copy(alpha = 0.6f))) {
                            Box(contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Remove, null, modifier = Modifier.size(12.dp), tint = Color.Black) }
                        }
                        Text(text = "${item.quantity}", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Black, fontSize = 14.sp), color = Color.Black, modifier = Modifier.widthIn(min = 12.dp), textAlign = TextAlign.Center)
                        Surface(onClick = { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); cartViewModel.updateQuantity(item.product, item.quantity + 1) }, modifier = Modifier.size(24.dp), shape = CircleShape, color = Color.Black) {
                            Box(contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Add, null, modifier = Modifier.size(12.dp), tint = Color.White) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun OrderSuccessSummary(storeName: String, storeAddress: String, logo: Int, total: Float, items: List<CartItem>, onTrackClick: (String) -> Unit, onClose: () -> Unit) {
    val orderId = remember { "UP-${(10000..99999).random()}" }
    val timestamp = remember { java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", java.util.Locale.FRANCE).format(java.util.Date()) }
    Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFFF4F7FA)) {
        Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(colors = listOf(Color(0xFFF4F7FA), Color.White), startY = 0f, endY = 1000f))) {
            Column(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.End) {
                    IconButton(onClick = onClose, modifier = Modifier.background(Color.White, CircleShape).size(40.dp)) { Icon(Icons.Rounded.Close, null, tint = Color.Black, modifier = Modifier.size(20.dp)) }
                }
                Column(modifier = Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Surface(shape = CircleShape, color = Color(0xFF00C853).copy(alpha = 0.1f), modifier = Modifier.size(90.dp)) {
                        Box(contentAlignment = Alignment.Center) { Icon(Icons.Rounded.CheckCircle, null, tint = Color(0xFF00C853), modifier = Modifier.size(50.dp)) }
                    }
                    Spacer(Modifier.height(20.dp))
                    Text("Commande Confirmée !", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Black), color = Color.Black)
                    Text("Votre reçu digital est prêt.", style = MaterialTheme.typography.bodyMedium, color = Color.Gray, modifier = Modifier.padding(top = 4.dp))
                    Spacer(Modifier.height(32.dp))
                    Surface(modifier = Modifier.fillMaxWidth(), color = Color.White, shape = RoundedCornerShape(28.dp), shadowElevation = 4.dp, border = BorderStroke(1.dp, Color(0xFFEEEEEE))) {
                        Column(modifier = Modifier.padding(24.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Surface(shape = RoundedCornerShape(12.dp), color = Color(0xFFF9F9F9), modifier = Modifier.size(50.dp)) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(8.dp)) {
                                        Image(painter = rememberAsyncImagePainter(if (logo != 0) logo else R.drawable.truck), contentDescription = null, contentScale = ContentScale.Fit)
                                    }
                                }
                                Spacer(Modifier.width(16.dp))
                                Column {
                                    Text(storeName, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                                    Text(storeAddress, color = Color.Gray, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            Spacer(Modifier.height(20.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column { Text("COMMANDE", style = MaterialTheme.typography.labelSmall, color = Color.LightGray); Text("#$orderId", fontWeight = FontWeight.Bold, fontSize = 14.sp) }
                                Column(horizontalAlignment = Alignment.End) { Text("DATE", style = MaterialTheme.typography.labelSmall, color = Color.LightGray); Text(timestamp, fontWeight = FontWeight.Bold, fontSize = 14.sp) }
                            }
                            Spacer(Modifier.height(24.dp))
                            HorizontalDivider(color = Color(0xFFF5F5F5), thickness = 1.dp)
                            Spacer(Modifier.height(20.dp))
                            Text("DÉTAILS DES ARTICLES", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Color.LightGray, letterSpacing = 1.2.sp)
                            Spacer(Modifier.height(16.dp))
                            items.forEach { item ->
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                                    Surface(shape = RoundedCornerShape(8.dp), color = Color(0xFFF9F9F9), modifier = Modifier.size(45.dp)) {
                                        Image(painter = rememberAsyncImagePainter(item.product.imageUrl), contentDescription = null, modifier = Modifier.padding(6.dp), contentScale = ContentScale.Fit)
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.product.name ?: "Produit", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${item.quantity} x ${String.format("%.2f", item.price)} €", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                                    }
                                    Text("${String.format("%.2f", item.price * item.quantity)} €", fontWeight = FontWeight.Bold, color = Color.Black)
                                }
                            }
                            Spacer(Modifier.height(24.dp))
                            HorizontalDivider(color = Color(0xFFF5F5F5), thickness = 1.dp, modifier = Modifier.padding(horizontal = 8.dp))
                            Spacer(Modifier.height(20.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Total payé", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("${String.format(Locale.FRANCE, "%.2f", total)} €", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Black), color = Color(0xFF007AFF))
                            }
                            Spacer(Modifier.height(32.dp))
                            Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                                Surface(modifier = Modifier.size(160.dp).shadow(24.dp, RoundedCornerShape(24.dp), spotColor = Color.Black.copy(alpha = 0.15f)), shape = RoundedCornerShape(24.dp), color = Color.White, border = BorderStroke(1.dp, Color(0xFFF0F0F0))) {
                                    Box(contentAlignment = Alignment.Center) { Icon(Icons.Rounded.QrCode2, null, modifier = Modifier.size(110.dp), tint = Color.Black) }
                                }
                                Spacer(Modifier.height(16.dp))
                                Text("QR CODE DE RETRAIT", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black, letterSpacing = 1.5.sp), color = Color.Black)
                            }
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                    Text("Présentez ce QR Code au comptoir du $storeName pour retirer votre commande.", textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall, color = Color.Gray, modifier = Modifier.padding(horizontal = 24.dp))
                    Spacer(Modifier.height(120.dp))
                }
            }
            Surface(modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter), color = Color.White, shadowElevation = 32.dp, shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)) {
                Column(modifier = Modifier.padding(24.dp).navigationBarsPadding()) {
                    Surface(onClick = { onTrackClick(orderId) }, modifier = Modifier.fillMaxWidth().height(90.dp).shadow(elevation = 16.dp, shape = RoundedCornerShape(28.dp), spotColor = Color.Black.copy(alpha = 0.2f)), shape = RoundedCornerShape(28.dp), color = Color.White, border = BorderStroke(1.dp, Color(0xFFEEEEEE))) {
                        Row(modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                            Box(modifier = Modifier.size(50.dp).clip(RoundedCornerShape(16.dp)).background(Color.Black.copy(alpha = 0.05f)), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Map, contentDescription = null, modifier = Modifier.size(28.dp), tint = Color.Black) }
                            Spacer(Modifier.width(20.dp))
                            Text("SUIVRE MA LIVRAISON 3D", style = MaterialTheme.typography.titleMedium.copy(color = Color.Black, fontWeight = FontWeight.Black, letterSpacing = 1.2.sp))
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Row(modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { }, modifier = Modifier.weight(1f).height(56.dp), shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, Color(0xFFEEEEEE))) { Icon(Icons.Rounded.Share, null, modifier = Modifier.size(18.dp), tint = Color.Gray); Spacer(Modifier.width(8.dp)); Text("Share", color = Color.Gray, fontWeight = FontWeight.Bold) }
                        Spacer(Modifier.width(12.dp))
                        TextButton(onClick = onClose, modifier = Modifier.weight(1f).height(56.dp), shape = RoundedCornerShape(16.dp)) { Text("ACCUEIL", color = Color.Gray, fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }
    }
}

@Composable
fun EmptyCartView() {
    Column(modifier = Modifier.fillMaxSize().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Surface(modifier = Modifier.size(120.dp), shape = CircleShape, color = Color(0xFFF5F5F5)) {
            Box(contentAlignment = Alignment.Center) { Icon(Icons.Rounded.ShoppingCart, null, modifier = Modifier.size(64.dp), tint = Color.LightGray) }
        }
        Spacer(Modifier.height(24.dp))
        Text("Votre panier est vide", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Black))
        Spacer(Modifier.height(8.dp))
        Text("Ajoutez des produits pour commencer vos courses.", textAlign = TextAlign.Center, color = Color.Gray)
    }
}
