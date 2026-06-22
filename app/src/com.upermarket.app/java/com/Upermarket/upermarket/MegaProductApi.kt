package com.Upermarket.upermarket

import android.content.Context
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.ProducerScope
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.util.concurrent.ConcurrentHashMap

class MegaProductSearchManager(private val context: Context) {

    private val offApi = OpenFoodFactsApi.create()
    // Optimisation du débit pour éviter les blocages réseau
    private val networkSemaphore = Semaphore(50)

    companion object {
        // Cache statique pour que les données survivent au changement d'écran
        private val memoryCache = ConcurrentHashMap<String, List<Product>>()
        private val isPrefetchingStarted = java.util.concurrent.atomic.AtomicBoolean(false)
    }

    /**
     * Lance le téléchargement massif de toutes les catégories en arrière-plan.
     */
    fun startMassivePrefetch(categories: List<Category>) {
        if (isPrefetchingStarted.getAndSet(true)) return
        
        CoroutineScope(Dispatchers.IO).launch {
            categories.forEach { cat ->
                launch {
                    // On remplit le cache pour chaque catégorie principale
                    searchProductsFlow(null, cat.apiTag).collect { }
                }
            }
        }
    }

    /**
     * Retourne les produits instantanément depuis le cache, tout en continuant le scan en arrière-plan.
     */
    fun searchProductsFlow(query: String? = null, categoryTag: String? = null): Flow<List<Product>> = channelFlow {
        val cacheKey = if (!categoryTag.isNullOrBlank()) "TAG_$categoryTag" else "QUERY_$query"
        
        // 1. ÉMISSION INSTANTANÉE DU CACHE
        val cached = memoryCache[cacheKey] ?: emptyList()
        send(cached)

        val allProductsMap = ConcurrentHashMap<String, Product>()
        cached.forEach { p -> p.code?.let { allProductsMap[it] = p } }

        val tag = categoryTag ?: ""
        val term = query ?: ""

        coroutineScope {
            // 2. SCANNER INDUSTRIEL : On scanne jusqu'à ce que ce soit plein
            // On limite à 100 pages pour la stabilité, mais avec un débit constant
            (1..100).forEach { page ->
                launch {
                    networkSemaphore.withPermit {
                        try {
                            val response = if (tag.isNotEmpty()) {
                                offApi.searchProducts(categoryTag = tag, page = page, pageSize = 100, lang = "fr", country = "fr")
                            } else {
                                offApi.searchProducts(terms = term, page = page, pageSize = 100, lang = "fr", country = "fr")
                            }

                            val products = response.products ?: emptyList()
                            if (products.isEmpty()) return@withPermit

                            var hasUpdates = false
                            products.filter { p -> 
                                p.code != null && (!p.name.isNullOrBlank() || !p.nameFr.isNullOrBlank()) && p.imageUrl != null 
                            }.forEach { p ->
                                if (!allProductsMap.containsKey(p.code)) {
                                    allProductsMap[p.code!!] = p
                                    hasUpdates = true
                                }
                            }

                            // 3. Mise à jour immédiate du cache et de l'UI si on a trouvé du nouveau
                            if (hasUpdates) {
                                val currentList = allProductsMap.values.toList()
                                memoryCache[cacheKey] = currentList
                                send(currentList)
                            }
                        } catch (e: Exception) { }
                    }
                }
            }
        }
    }.flowOn(Dispatchers.IO)
}
