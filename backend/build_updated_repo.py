with open('kt_products.txt', 'r', encoding='utf-8') as f:
    kt_products_code = f.read()

part1 = """package com.reign.electronics.data.repository

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.reign.electronics.data.model.Category
import com.reign.electronics.data.model.Product
import com.reign.electronics.data.network.ApiClient
import com.reign.electronics.util.NetworkMonitor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

object ProductRepository {

    val categories = listOf(
        Category("all", "All Items", "grid_view", 22),
        Category("computing", "Computing", "laptop", 5),
        Category("mobile", "Phones & Mobile", "phone_android", 2),
        Category("audio", "Audio & Sound", "headphones", 3),
        Category("smart_home", "Smart Home", "home", 2),
        Category("appliances", "Appliances", "kitchen", 3),
        Category("gaming", "Gaming", "sports_esports", 1),
        Category("hardware_tools", "Hardware Tools", "build", 2),
        Category("mali_mali", "Mali Mali & Home", "style", 2),
        Category("lpg_gas", "LPG Gas Express", "local_fire_department", 2)
    )

"""

part2 = """
    private var prefs: SharedPreferences? = null
    private const val PREFS_KEY_CACHED_CATALOG = "reign_cached_backend_products"
    private const val PREFS_KEY_LPG_IMAGES = "reign_lpg_cylinder_images"

    // Network Connectivity State
    val isOnline: StateFlow<Boolean> = NetworkMonitor.isOnline

    // Dynamic Live Products Flow
    val liveProducts = MutableStateFlow<List<Product>>(initialProducts)

    // Admin-uploaded LPG Gas cylinder image mappings
    val lpgCylinderImages = MutableStateFlow<Map<String, String>>(
        mapOf(
            "6kg" to "https://images.unsplash.com/photo-1542013936693-884638332954?auto=format&fit=crop&w=800&q=80",
            "13kg" to "https://images.unsplash.com/photo-1585837575652-267c041d77d4?auto=format&fit=crop&w=800&q=80",
            "50kg" to "https://images.unsplash.com/photo-1585338107529-13afc5f02586?auto=format&fit=crop&w=800&q=80",
            "ProGas" to "https://images.unsplash.com/photo-1585837575652-267c041d77d4?auto=format&fit=crop&w=800&q=80",
            "K-Gas" to "https://images.unsplash.com/photo-1542013936693-884638332954?auto=format&fit=crop&w=800&q=80",
            "TotalEnergies" to "https://images.unsplash.com/photo-1585837575652-267c041d77d4?auto=format&fit=crop&w=800&q=80",
            "Afrigas" to "https://images.unsplash.com/photo-1585338107529-13afc5f02586?auto=format&fit=crop&w=800&q=80"
        )
    )

    fun init(context: Context) {
        prefs = context.getSharedPreferences("reign_product_store", Context.MODE_PRIVATE)
        ApiClient.init(context)
        loadPersistedCatalog()
        loadPersistedLpgImages()
        syncWithBackend()
    }

    private fun loadPersistedCatalog() {
        val json = prefs?.getString(PREFS_KEY_CACHED_CATALOG, null) ?: return
        try {
            val array = JSONArray(json)
            if (array.length() > 0) {
                val cached = parseProductsArray(array)
                if (cached.isNotEmpty()) {
                    liveProducts.value = cached
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun saveCachedBackendProducts(products: List<Product>) {
        try {
            val array = JSONArray()
            products.forEach { p ->
                val obj = JSONObject().apply {
                    put("id", p.id)
                    put("sku", p.id)
                    put("title", p.title)
                    put("category", p.category)
                    put("price", p.price)
                    if (p.originalPrice != null) put("originalPrice", p.originalPrice)
                    put("rating", p.rating)
                    put("reviewsCount", p.reviewsCount)
                    put("imageUrl", p.imageUrl)
                    put("image", p.imageUrl)
                    put("inStock", p.inStock)
                    put("stockCount", p.stockCount)
                    put("stock", p.stockCount)
                    if (p.badge != null) put("badge", p.badge)
                    put("isDealOfDay", p.isDealOfDay)
                    put("shortDescription", p.shortDescription)
                    put("fullDescription", p.fullDescription)
                    put("specs", JSONObject(p.specs))
                }
                array.put(obj)
            }
            prefs?.edit()?.putString(PREFS_KEY_CACHED_CATALOG, array.toString())?.apply()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun parseProductsArray(array: JSONArray): List<Product> {
        val list = mutableListOf<Product>()
        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            val specsMap = mutableMapOf<String, String>()
            val specsObj = obj.optJSONObject("specs")
            if (specsObj != null) {
                specsObj.keys().forEach { k ->
                    specsMap[k] = specsObj.optString(k, "")
                }
            }
            val rawCat = obj.optString("category", "all").lowercase()
            val normalizedCat = rawCat.replace(" ", "_").replace("&", "and")

            list.add(
                Product(
                    id = obj.optString("id", obj.optString("sku", "PROD-$i")),
                    title = obj.optString("title", "Product"),
                    category = normalizedCat,
                    price = obj.optDouble("price", 0.0),
                    originalPrice = if (obj.has("originalPrice") && !obj.isNull("originalPrice")) obj.optDouble("originalPrice") else null,
                    rating = obj.optDouble("rating", 4.8),
                    reviewsCount = obj.optInt("reviewsCount", 24),
                    imageUrl = obj.optString("imageUrl", obj.optString("image", "https://images.unsplash.com/photo-1550009158-9ebf69173e03?auto=format&fit=crop&w=400&q=80")),
                    inStock = obj.optBoolean("inStock", true),
                    stockCount = obj.optInt("stockCount", obj.optInt("stock", 10)),
                    badge = if (obj.has("badge") && !obj.isNull("badge")) obj.optString("badge") else null,
                    isDealOfDay = obj.optBoolean("isDealOfDay", obj.optBoolean("is_deal_of_day", false)),
                    shortDescription = obj.optString("shortDescription", ""),
                    fullDescription = obj.optString("fullDescription", ""),
                    specs = if (specsMap.isNotEmpty()) specsMap else mapOf("Warranty" to "12 Months Reign Guarantee")
                )
            )
        }
        return list
    }

    suspend fun syncWithBackendAsync(): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                val res = ApiClient.get("/products")
                if (res.isSuccess) {
                    val root = JSONObject(res.getOrThrow())
                    val array = root.optJSONArray("products") ?: JSONArray()
                    if (array.length() > 0) {
                        val remoteProducts = parseProductsArray(array)
                        liveProducts.value = remoteProducts
                        saveCachedBackendProducts(remoteProducts)
                        true
                    } else {
                        false
                    }
                } else {
                    false
                }
            } catch (e: Exception) {
                Log.w("ProductRepository", "Backend sync deferred: ${e.message}")
                false
            }
        }
    }

    fun syncWithBackend(onComplete: ((Boolean) -> Unit)? = null) {
        CoroutineScope(Dispatchers.IO).launch {
            val success = syncWithBackendAsync()
            onComplete?.invoke(success)
        }
    }

    private fun loadPersistedLpgImages() {
        val json = prefs?.getString(PREFS_KEY_LPG_IMAGES, null) ?: return
        try {
            val obj = JSONObject(json)
            val map = lpgCylinderImages.value.toMutableMap()
            obj.keys().forEach { key ->
                map[key] = obj.getString(key)
            }
            lpgCylinderImages.value = map
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun addProduct(product: Product) {
        val updated = liveProducts.value.toMutableList()
        val existingIndex = updated.indexOfFirst { it.id == product.id }
        if (existingIndex != -1) {
            updated[existingIndex] = product
        } else {
            updated.add(0, product)
        }
        liveProducts.value = updated
        saveCachedBackendProducts(updated)

        // Push asynchronously to Flask backend
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val json = JSONObject().apply {
                    put("id", product.id)
                    put("sku", product.id)
                    put("title", product.title)
                    put("category", product.category)
                    put("price", product.price)
                    if (product.originalPrice != null) put("originalPrice", product.originalPrice)
                    put("stock", product.stockCount)
                    put("stockCount", product.stockCount)
                    put("imageUrl", product.imageUrl)
                    put("image", product.imageUrl)
                    put("badge", product.badge ?: "")
                    put("shortDescription", product.shortDescription)
                    put("fullDescription", product.fullDescription)
                    put("specs", JSONObject(product.specs))
                }
                ApiClient.post("/products", json.toString())
            } catch (e: Exception) {
                Log.w("ProductRepository", "Backend push deferred: ${e.message}")
            }
        }
    }

    fun deleteProduct(id: String) {
        val updated = liveProducts.value.filter { it.id != id }
        liveProducts.value = updated
        saveCachedBackendProducts(updated)

        // Delete asynchronously on Flask backend
        CoroutineScope(Dispatchers.IO).launch {
            try {
                ApiClient.delete("/products/$id")
            } catch (e: Exception) {
                Log.w("ProductRepository", "Backend delete deferred: ${e.message}")
            }
        }
    }

    fun updateLpgCylinderImage(key: String, imageUrl: String) {
        val current = lpgCylinderImages.value.toMutableMap()
        current[key] = imageUrl
        lpgCylinderImages.value = current

        try {
            val obj = JSONObject()
            current.forEach { (k, v) -> obj.put(k, v) }
            prefs?.edit()?.putString(PREFS_KEY_LPG_IMAGES, obj.toString())?.apply()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun getAllProducts(): List<Product> = liveProducts.value

    fun getProductsByCategory(category: String): List<Product> {
        if (category == "all" || category.isBlank()) return liveProducts.value
        val normalized = category.lowercase().replace(" ", "_").replace("&", "and")
        return liveProducts.value.filter { it.category.equals(normalized, ignoreCase = true) }
    }

    fun getProductById(id: String): Product? {
        return liveProducts.value.find { it.id == id }
    }

    fun searchProducts(query: String): List<Product> {
        if (query.isBlank()) return liveProducts.value
        return liveProducts.value.filter {
            it.title.contains(query, ignoreCase = true) ||
                    it.category.contains(query, ignoreCase = true) ||
                    it.shortDescription.contains(query, ignoreCase = true)
        }
    }
}
"""

repo_content = part1 + kt_products_code + part2

target_path = r'C:\Users\HP\Desktop\EstateAgency\ReignAndroidApp\app\src\main\java\com\reign\electronics\data\repository\ProductRepository.kt'
with open(target_path, 'w', encoding='utf-8') as f:
    f.write(repo_content)

print(f"Successfully re-written ProductRepository.kt at {target_path}")
