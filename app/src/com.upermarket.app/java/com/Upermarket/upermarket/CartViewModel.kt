package com.Upermarket.upermarket

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

data class CartItem(
    val product: Product,
    var quantity: Int,
    val price: Float
)

class CartManager(context: Context, private val uid: String) {
    private val prefs = context.getSharedPreferences("cart_$uid", Context.MODE_PRIVATE)
    private val gson = Gson()

    fun saveCart(items: List<CartItem>, budget: Float, drive: String, driveLogo: Int, store: Store?) {
        val itemsJson = gson.toJson(items)
        val storeJson = if (store != null) gson.toJson(store) else null
        prefs.edit().apply {
            putString("items", itemsJson)
            putFloat("budget", budget)
            putString("drive", drive)
            putInt("drive_logo", driveLogo)
            putString("selected_store", storeJson)
            apply()
        }
    }

    fun loadItems(): List<CartItem> {
        val json = prefs.getString("items", null) ?: return emptyList()
        return try {
            val type = object : TypeToken<List<CartItem>>() {}.type
            gson.fromJson(json, type)
        } catch (e: Exception) { emptyList() }
    }

    fun loadBudget(): Float = prefs.getFloat("budget", 100f)
    fun loadDrive(): String = prefs.getString("drive", "Drive") ?: "Drive"
    fun loadDriveLogo(): Int = prefs.getInt("drive_logo", 0)
    
    fun loadSelectedStore(): Store? {
        val json = prefs.getString("selected_store", null) ?: return null
        return try {
            gson.fromJson(json, Store::class.java)
        } catch (e: Exception) { null }
    }
}

class CartViewModel(private val manager: CartManager) : ViewModel() {
    var cartItems by mutableStateOf(manager.loadItems())
    var userMaxBudget by mutableStateOf(manager.loadBudget())
    var selectedDrive by mutableStateOf(manager.loadDrive())
    var selectedDriveLogo by mutableStateOf(manager.loadDriveLogo())
    var selectedStore by mutableStateOf<Store?>(manager.loadSelectedStore()) // Chargement du magasin persisté

    val itemCount: Int get() = cartItems.sumOf { it.quantity }
    val totalPrice: Float get() = cartItems.fold(0f) { acc, item -> acc + (item.price * item.quantity) }

    fun addToCart(product: Product, price: Float) {
        val existing = cartItems.find { it.product.code == product.code }
        if (existing != null) {
            updateQuantity(product, existing.quantity + 1)
        } else {
            cartItems = cartItems + CartItem(product, 1, price)
            save()
        }
    }

    fun updateQuantity(product: Product, newQty: Int) {
        cartItems = if (newQty <= 0) {
            cartItems.filter { it.product.code != product.code }
        } else {
            cartItems.map { if (it.product.code == product.code) it.copy(quantity = newQty) else it }
        }
        save()
    }

    fun updateBudget(amount: Float) {
        userMaxBudget = amount
        save()
    }

    fun selectStore(store: Store) {
        selectedStore = store
        selectedDrive = store.name
        selectedDriveLogo = store.logoRes ?: 0
        save()
    }

    fun clearCart() {
        cartItems = emptyList()
        save()
    }

    private fun save() {
        manager.saveCart(cartItems, userMaxBudget, selectedDrive, selectedDriveLogo, selectedStore)
    }
}
