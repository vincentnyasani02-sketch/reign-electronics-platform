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

    private val _flashSaleMinutes = MutableStateFlow(0)
    val flashSaleMinutes: StateFlow<Int> = _flashSaleMinutes.asStateFlow()

    private val _flashSaleEndTimeMillis = MutableStateFlow<Long>(0L)
    val flashSaleEndTimeMillis: StateFlow<Long> = _flashSaleEndTimeMillis.asStateFlow()

    private val _dealProductIds = MutableStateFlow<List<String>>(emptyList())
    val dealProductIds: StateFlow<List<String>> = _dealProductIds.asStateFlow()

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

    val defaultLpgBrands = listOf(
        LpgBrandConfig(
            id = "progas",
            name = "ProGas",
            brandColor = "#00A859",
            certificationTag = "EPRA Certified",
            description = "Clean blue flame",
            imageUrl = "assets/img/gas/progas.jpg"
        ),
        LpgBrandConfig(
            id = "totalenergies",
            name = "TotalEnergies",
            brandColor = "#E52420",
            certificationTag = "Total Shesha Cap",
            description = "Anti-leak safety",
            imageUrl = "assets/img/gas/totalenergies.jpg"
        ),
        LpgBrandConfig(
            id = "kgas",
            name = "K-Gas",
            brandColor = "#FF9800",
            certificationTag = "KenolKobil Original",
            description = "High heat flame",
            imageUrl = "assets/img/gas/kgas.jpg"
        ),
        LpgBrandConfig(
            id = "afrigas",
            name = "Afrigas",
            brandColor = "#0082C8",
            certificationTag = "Vivo Energy",
            description = "Brass safety valve",
            imageUrl = "assets/img/gas/afrigas.jpg"
        ),
        LpgBrandConfig(
            id = "rubis",
            name = "Rubis",
            brandColor = "#D32F2F",
            certificationTag = "Rubis Ultra-Safe",
            description = "Pressure tested",
            imageUrl = "assets/img/gas/13kg.jpg"
        ),
        LpgBrandConfig(
            id = "lakegas",
            name = "LakeGas",
            brandColor = "#0288D1",
            certificationTag = "Lake Oil Certified",
            description = "Clean burn",
            imageUrl = "assets/img/gas/6kg.jpg"
        )
    )

    private val _lpgBrands = MutableStateFlow<List<LpgBrandConfig>>(defaultLpgBrands)
    val lpgBrands: StateFlow<List<LpgBrandConfig>> = _lpgBrands.asStateFlow()

    val defaultLpgFittings = listOf(
        LpgFittingConfig(
            id = "regulator",
            name = "EPRA Gas Regulator",
            price = 850.0,
            description = "Auto shut-off safety valve",
            imageUrl = "assets/img/gas/regulator.jpg"
        ),
        LpgFittingConfig(
            id = "hose",
            name = "Safety Gas Hose (1.5m)",
            price = 350.0,
            description = "Flame-retardant tube",
            imageUrl = "assets/img/gas/hose.jpg"
        ),
        LpgFittingConfig(
            id = "clamps",
            name = "Steel Clamps (2 Pcs)",
            price = 120.0,
            description = "Leak-proof seal",
            imageUrl = "assets/img/gas/clamps.jpg"
        ),
        LpgFittingConfig(
            id = "burner",
            name = "High-Heat Burner Top",
            price = 650.0,
            description = "Heavy pot stand",
            imageUrl = "assets/img/gas/burner.jpg"
        )
    )

    private val _lpgFittings = MutableStateFlow<List<LpgFittingConfig>>(defaultLpgFittings)
    val lpgFittings: StateFlow<List<LpgFittingConfig>> = _lpgFittings.asStateFlow()

    val defaultLpgSizes = listOf(
        LpgSizeConfig(
            size = "6kg",
            title = "6kg Compact",
            profile = "Small & Portable (1-2 People)",
            burnTime = "",
            tareSpec = "",
            priceRefill = 1450.0,
            priceNewSet = 3250.0,
            badgeText = "PORTABLE",
            badgeColor = "#2563EB",
            isFeatured = false,
            imageUrl = "assets/img/gas/6kg.jpg"
        ),
        LpgSizeConfig(
            size = "13kg",
            title = "13kg Standard",
            profile = "Family Size (Most Popular)",
            burnTime = "",
            tareSpec = "",
            priceRefill = 3200.0,
            priceNewSet = 6700.0,
            badgeText = "★ MOST POPULAR",
            badgeColor = "#DC2626",
            isFeatured = true,
            imageUrl = "assets/img/gas/13kg.jpg"
        ),
        LpgSizeConfig(
            size = "50kg",
            title = "50kg Heavy",
            profile = "Commercial Heavy Output",
            burnTime = "",
            tareSpec = "",
            priceRefill = 11500.0,
            priceNewSet = 21000.0,
            badgeText = "COMMERCIAL",
            badgeColor = "#1E3A8A",
            isFeatured = false,
            imageUrl = "assets/img/gas/50kg.jpg"
        )
    )

    private val _lpgSizes = MutableStateFlow<List<LpgSizeConfig>>(defaultLpgSizes)
    val lpgSizes: StateFlow<List<LpgSizeConfig>> = _lpgSizes.asStateFlow()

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
                _flashSaleMinutes.value = fsObj.optInt("durationMinutes", 0)
                _flashSaleEnabled.value = fsObj.optBoolean("enabled", true)
                _flashSaleEndTimeMillis.value = fsObj.optLong("endTimeMillis", 0L)

                val dealIdsArray = fsObj.optJSONArray("dealProductIds")
                if (dealIdsArray != null) {
                    val ids = mutableListOf<String>()
                    for (i in 0 until dealIdsArray.length()) {
                        val id = dealIdsArray.optString(i, "")
                        if (id.isNotBlank()) ids.add(id)
                    }
                    _dealProductIds.value = ids
                }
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

            // 5. LPG Brands
            val brandsArray = cfgObj.optJSONArray("lpgBrands")
            if (brandsArray != null && brandsArray.length() > 0) {
                val parsedBrands = mutableListOf<LpgBrandConfig>()
                for (i in 0 until brandsArray.length()) {
                    val b = brandsArray.getJSONObject(i)
                    parsedBrands.add(
                        LpgBrandConfig(
                            id = b.optString("id", "brand-$i"),
                            name = b.optString("name", "Gas Brand"),
                            brandColor = b.optString("brandColor", "#00A859"),
                            certificationTag = b.optString("certificationTag", "EPRA & KEBS Certified"),
                            description = b.optString("description", ""),
                            imageUrl = b.optString("imageUrl", "assets/img/gas/progas.jpg")
                        )
                    )
                }
                if (parsedBrands.isNotEmpty()) {
                    _lpgBrands.value = parsedBrands
                }
            }

            // 6. LPG Fittings
            val fittingsArray = cfgObj.optJSONArray("lpgFittings")
            if (fittingsArray != null && fittingsArray.length() > 0) {
                val parsedFittings = mutableListOf<LpgFittingConfig>()
                for (i in 0 until fittingsArray.length()) {
                    val f = fittingsArray.getJSONObject(i)
                    parsedFittings.add(
                        LpgFittingConfig(
                            id = f.optString("id", "fitting-$i"),
                            name = f.optString("name", "Safety Fitting"),
                            price = f.optDouble("price", 0.0),
                            description = f.optString("description", ""),
                            imageUrl = f.optString("imageUrl", "assets/img/gas/regulator.jpg")
                        )
                    )
                }
                if (parsedFittings.isNotEmpty()) {
                    _lpgFittings.value = parsedFittings
                }
            }

            // 7. LPG Displayed Size Cards
            val sizesArray = cfgObj.optJSONArray("lpgSizes")
            if (sizesArray != null && sizesArray.length() > 0) {
                val parsedSizes = mutableListOf<LpgSizeConfig>()
                for (i in 0 until sizesArray.length()) {
                    val s = sizesArray.getJSONObject(i)
                    parsedSizes.add(
                        LpgSizeConfig(
                            size = s.optString("size", "13kg"),
                            title = s.optString("title", "13kg Home Standard"),
                            profile = s.optString("profile", ""),
                            burnTime = s.optString("burnTime", ""),
                            tareSpec = s.optString("tareSpec", ""),
                            priceRefill = s.optDouble("priceRefill", 3200.0),
                            priceNewSet = s.optDouble("priceNewSet", 6700.0),
                            badgeText = s.optString("badgeText", ""),
                            badgeColor = s.optString("badgeColor", "#2563EB"),
                            isFeatured = s.optBoolean("isFeatured", false),
                            imageUrl = s.optString("imageUrl", "assets/img/gas/13kg.jpg")
                        )
                    )
                }
                if (parsedSizes.isNotEmpty()) {
                    _lpgSizes.value = parsedSizes
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun resolveImageUrl(rawUrl: String?): String {
        if (rawUrl.isNullOrBlank()) return ""
        if (rawUrl.startsWith("http://") || rawUrl.startsWith("https://")) return rawUrl
        val base = ApiClient.activeBaseUrlFlow.value.removeSuffix("/api").removeSuffix("/")
        val clean = rawUrl.removePrefix("/")
        return "$base/$clean"
    }

    fun parseComposeColor(hex: String?, fallback: Color = Color(0xFF00A859)): Color {
        if (hex.isNullOrBlank()) return fallback
        return parseColor(hex, fallback)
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

data class LpgBrandConfig(
    val id: String,
    val name: String,
    val brandColor: String,
    val certificationTag: String,
    val description: String,
    val imageUrl: String
)

data class LpgFittingConfig(
    val id: String,
    val name: String,
    val price: Double,
    val description: String,
    val imageUrl: String
)

data class LpgSizeConfig(
    val size: String,
    val title: String,
    val profile: String,
    val burnTime: String,
    val tareSpec: String,
    val priceRefill: Double,
    val priceNewSet: Double,
    val badgeText: String,
    val badgeColor: String,
    val isFeatured: Boolean,
    val imageUrl: String
)
