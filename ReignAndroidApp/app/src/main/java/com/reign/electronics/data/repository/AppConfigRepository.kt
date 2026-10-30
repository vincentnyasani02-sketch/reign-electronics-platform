package com.reign.electronics.data.repository

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.ui.graphics.Color
import com.reign.electronics.data.network.ApiClient
import com.reign.electronics.ui.screens.PromoBanner
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

object AppConfigRepository {

    private const val PREFS_NAME = "reign_app_config_prefs"
    private const val KEY_CONFIG_JSON = "cached_config_json"
    private var prefs: SharedPreferences? = null

    val defaultBanners = listOf(
        PromoBanner(
            tag = "FLASH SALES",
            title = "REIGN MEGA DEALS",
            subtitle = "Up to 60% OFF electronics, laptops & smart TVs",
            bgGradient = listOf(Color(0xFFE61601), Color(0xFFF68B1E)),
            actionText = "Shop Now"
        ),
        PromoBanner(
            tag = "REIGN EXPRESS",
            title = "30-MIN LPG GAS DISPATCH",
            subtitle = "Doorstep cylinder delivery & free leak valve safety check",
            bgGradient = listOf(Color(0xFFF68B1E), Color(0xFFD7700B)),
            actionText = "Order Gas"
        ),
        PromoBanner(
            tag = "OFFICIAL BRAND FESTIVAL",
            title = "GENUINE 2-YR WARRANTY",
            subtitle = "Official Apple, Samsung, Sony, Ramtons & HP store",
            bgGradient = listOf(Color(0xFF0077D6), Color(0xFF0F172A)),
            actionText = "Explore Brands"
        )
    )

    private val _banners = MutableStateFlow(defaultBanners)
    val banners: StateFlow<List<PromoBanner>> = _banners.asStateFlow()

    private val _flashSaleTitle = MutableStateFlow("FLASH SALES")
    val flashSaleTitle: StateFlow<String> = _flashSaleTitle.asStateFlow()

    private val _flashSaleHours = MutableStateFlow(4)
    val flashSaleHours: StateFlow<Int> = _flashSaleHours.asStateFlow()

    private val _flashSaleEnabled = MutableStateFlow(true)
    val flashSaleEnabled: StateFlow<Boolean> = _flashSaleEnabled.asStateFlow()

    private val _announcement = MutableStateFlow("⚡ Limited Stock Mega Flash Sales - Up to 60% OFF in Molo! Free delivery over KSh 2,000!")
    val announcement: StateFlow<String> = _announcement.asStateFlow()

    private val _lpgPrices = MutableStateFlow(
        mapOf(
            "6kg" to 1450.0,
            "13kg" to 3200.0,
            "50kg" to 11500.0,
            "deliveryFee" to 150.0
        )
    )
    val lpgPrices: StateFlow<Map<String, Double>> = _lpgPrices.asStateFlow()

    private val _storeName = MutableStateFlow("Reign Electronics & Mali Mali")
    val storeName: StateFlow<String> = _storeName.asStateFlow()

    private val _storeHotline = MutableStateFlow("+254 712 345 678")
    val storeHotline: StateFlow<String> = _storeHotline.asStateFlow()

    private val _storeEmail = MutableStateFlow("hello@reignshop.com")
    val storeEmail: StateFlow<String> = _storeEmail.asStateFlow()

    private val _storeAddress = MutableStateFlow("Posta Road, Next to Posta Molo, Molo Town")
    val storeAddress: StateFlow<String> = _storeAddress.asStateFlow()

    fun init(context: Context) {
        prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        loadCachedConfig()
        syncFromBackend()
    }

    private fun loadCachedConfig() {
        val cached = prefs?.getString(KEY_CONFIG_JSON, null) ?: return
        try {
            parseAndApplyConfig(JSONObject(cached))
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun syncFromBackendAsync(): Boolean {
        return kotlinx.coroutines.withContext(Dispatchers.IO) {
            try {
                val res = ApiClient.get("/app-config")
                if (res.isSuccess) {
                    val root = JSONObject(res.getOrThrow())
                    if (root.optBoolean("success", false)) {
                        val cfgObj = root.optJSONObject("config")
                        if (cfgObj != null) {
                            parseAndApplyConfig(cfgObj)
                            prefs?.edit()?.putString(KEY_CONFIG_JSON, cfgObj.toString())?.apply()
                            return@withContext true
                        }
                    }
                }
                false
            } catch (e: Exception) {
                android.util.Log.w("AppConfigRepository", "Sync deferred: ${e.message}")
                false
            }
        }
    }

    fun syncFromBackend(onComplete: ((Boolean) -> Unit)? = null) {
        CoroutineScope(Dispatchers.IO).launch {
            val success = syncFromBackendAsync()
            onComplete?.invoke(success)
        }
    }

    private fun parseAndApplyConfig(cfgObj: JSONObject) {
        try {
            // 1. Parse Banners
            val bannersArray = cfgObj.optJSONArray("banners")
            if (bannersArray != null && bannersArray.length() > 0) {
                val parsedBanners = mutableListOf<PromoBanner>()
                val allParsed = mutableListOf<PromoBanner>()
                for (i in 0 until bannersArray.length()) {
                    val bObj = bannersArray.getJSONObject(i)
                    val gradArray = bObj.optJSONArray("bgGradient")
                    val colors = if (gradArray != null && gradArray.length() >= 2) {
                        listOf(
                            parseColor(gradArray.getString(0), Color(0xFFE61601)),
                            parseColor(gradArray.getString(1), Color(0xFFF68B1E))
                        )
                    } else {
                        listOf(Color(0xFFE61601), Color(0xFFF68B1E))
                    }

                    val banner = PromoBanner(
                        tag = bObj.optString("tag", "HOT DEAL"),
                        title = bObj.optString("title", "REIGN DEALS"),
                        subtitle = bObj.optString("subtitle", "Special pricing"),
                        bgGradient = colors,
                        actionText = bObj.optString("actionText", "Shop Now")
                    )
                    allParsed.add(banner)
                    if (bObj.optBoolean("isActive", true)) {
                        parsedBanners.add(banner)
                    }
                }
                _banners.value = if (parsedBanners.isNotEmpty()) parsedBanners else allParsed
            }

            // 1.1 Parse Store Info
            val storeObj = cfgObj.optJSONObject("storeInfo")
            if (storeObj != null) {
                _storeName.value = storeObj.optString("name", "Reign Electronics & Mali Mali")
                _storeHotline.value = storeObj.optString("hotline", "+254 712 345 678")
                _storeEmail.value = storeObj.optString("email", "hello@reignshop.com")
                _storeAddress.value = storeObj.optString("address", "Posta Road, Next to Posta Molo, Molo Town")
            }

            // 2. Flash Sale
            val fsObj = cfgObj.optJSONObject("flashSale")
            if (fsObj != null) {
                _flashSaleTitle.value = fsObj.optString("title", "FLASH SALES")
                _flashSaleHours.value = fsObj.optInt("durationHours", 4)
                _flashSaleEnabled.value = fsObj.optBoolean("enabled", true)
            }

            // 3. Announcement
            val ann = cfgObj.optString("announcement", "")
            if (ann.isNotBlank()) {
                _announcement.value = ann
            }

            // 4. LPG Prices
            val lpgObj = cfgObj.optJSONObject("lpgPrices")
            if (lpgObj != null) {
                _lpgPrices.value = mapOf(
                    "6kg" to lpgObj.optDouble("price6kg", 1450.0),
                    "13kg" to lpgObj.optDouble("price13kg", 3200.0),
                    "50kg" to lpgObj.optDouble("price50kg", 11500.0),
                    "deliveryFee" to lpgObj.optDouble("deliveryFee", 150.0)
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun parseColor(hex: String, fallback: Color): Color {
        return try {
            val cleanHex = hex.replace("#", "")
            val colorLong = cleanHex.toLong(16)
            if (cleanHex.length == 6) {
                Color(colorLong or 0x00000000FF000000)
            } else {
                Color(colorLong)
            }
        } catch (e: Exception) {
            fallback
        }
    }
}
