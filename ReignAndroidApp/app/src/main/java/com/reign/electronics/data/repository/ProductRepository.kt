package com.reign.electronics.data.repository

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

    private val initialProducts = listOf(
        Product(
            id = "3a81b574-6f92-54cd-ba26-cc32c776df35",
            title = "ProTab Elite 11\" 2K Tablet with Active Stylus",
            category = "computing",
            price = 52000.0,
            originalPrice = 58000.0,
            rating = 4.7,
            reviewsCount = 73,
            imageUrl = "https://images.unsplash.com/photo-1544244015-0df4b3ffc6b0?auto=format&fit=crop&w=600&q=80",
            inStock = true,
            stockCount = 27,
            badge = "Student Special",
            isDealOfDay = false,
            shortDescription = "11\" 2.5K 120Hz, 8GB RAM, 256GB Storage, 4G LTE SIM slot, Magnetic Stylus included",
            fullDescription = "Ideal digital companion for sketching, university note-taking, and mobile spreadsheets.",
            specs = mapOf("RAM" to "8GB", "Screen" to "11-inch 2560x1600", "Storage" to "256GB")
        ),
        Product(
            id = "aaaaaaaa-0000-4000-8000-000000000003",
            title = "LG Refrigerator 320L",
            category = "appliances",
            price = 68000.0,
            originalPrice = null,
            rating = 4.8,
            reviewsCount = 50,
            imageUrl = "https://images.unsplash.com/photo-1584992236310-6edddc08acff?auto=format&fit=crop&w=600&q=80",
            inStock = true,
            stockCount = 9,
            badge = "Kitchen Premium",
            isDealOfDay = false,
            shortDescription = "LG Refrigerator 320L",
            fullDescription = "LG Refrigerator 320L",
            specs = mapOf("Category" to "Appliances", "Warranty" to "12 Months Reign Guarantee")
        ),
        Product(
            id = "aaaaaaaa-0000-4000-8000-000000000001",
            title = "Samsung S23",
            category = "mobile",
            price = 45999.0,
            originalPrice = null,
            rating = 4.8,
            reviewsCount = 50,
            imageUrl = "https://images.unsplash.com/photo-1511707171634-5f897ff02aa9?auto=format&fit=crop&w=600&q=80",
            inStock = true,
            stockCount = 9,
            badge = "Flagship",
            isDealOfDay = false,
            shortDescription = "Samsung S23",
            fullDescription = "Samsung S23",
            specs = mapOf("Category" to "Mobile", "Warranty" to "12 Months Reign Guarantee")
        ),
        Product(
            id = "87c6a3c0-53db-5b68-836f-2775d986b141",
            title = "Precision Digital Soldering Station & Tech Repair Toolkit",
            category = "hardware_tools",
            price = 7800.0,
            originalPrice = 9200.0,
            rating = 4.91,
            reviewsCount = 62,
            imageUrl = "https://images.unsplash.com/photo-1581092160607-ee22621dd758?auto=format&fit=crop&w=600&q=80",
            inStock = true,
            stockCount = 20,
            badge = "Technician Choice",
            isDealOfDay = false,
            shortDescription = "ESD Safe, Digital LED Temp Control (200-480°C), Ceramic Heater, 5 Replaceable Tips, Anti-Static Tweezers",
            fullDescription = "Professional repair station designed for smartphone motherboard soldering, micro-soldering, and DIY audio electronics.",
            specs = mapOf("Power" to "60W Rapid Heat", "Temperature" to "200-480 deg C")
        ),
        Product(
            id = "c57e1b36-ea7e-5840-810a-3ddf8e80b6af",
            title = "UltraCharge 30000mAh 65W PD Laptop Power Bank",
            category = "hardware_tools",
            price = 6200.0,
            originalPrice = 7500.0,
            rating = 4.89,
            reviewsCount = 154,
            imageUrl = "https://images.unsplash.com/photo-1609592426867-0c7f1a92e1b1?auto=format&fit=crop&w=600&q=80",
            inStock = true,
            stockCount = 38,
            badge = "Charges Laptops",
            isDealOfDay = false,
            shortDescription = "65W Power Delivery Fast Output, Charges MacBooks & HP/Dell Laptops, 30,000mAh, Digital Display",
            fullDescription = "Heavy duty portable powerhouse capable of running laptops, routers, and phones during blackouts.",
            specs = mapOf("Capacity" to "30,000mAh", "Output" to "65W USB-C PD")
        ),
        Product(
            id = "5baf72f9-9c20-5531-8c14-9a465b49497c",
            title = "Double-Wall Stainless Thermal Vacuum Airpot 2.5L",
            category = "mali_mali",
            price = 3200.0,
            originalPrice = 3900.0,
            rating = 4.82,
            reviewsCount = 87,
            imageUrl = "https://images.unsplash.com/photo-1517256064527-09c73fc73e38?auto=format&fit=crop&w=600&q=80",
            inStock = true,
            stockCount = 50,
            badge = "24h Hot/Cold",
            isDealOfDay = false,
            shortDescription = "24-Hour Heat Retention, Food-Grade 304 Stainless Steel, Easy Lever Pump, 360° Swivel Base",
            fullDescription = "Essential family and hospitality flask keeping tea, coffee, and water piping hot throughout the day.",
            specs = mapOf("Capacity" to "2.5 Liters", "Retention" to "24h Hot / 36h Cold")
        ),
        Product(
            id = "1743fd54-2659-5cfa-b9d9-a27ec9111d3b",
            title = "Granite Non-Stick Induction Cookware 12-Piece Set",
            category = "mali_mali",
            price = 11500.0,
            originalPrice = 13500.0,
            rating = 4.93,
            reviewsCount = 112,
            imageUrl = "https://images.unsplash.com/photo-1584269600464-37b1b58a9fe7?auto=format&fit=crop&w=600&q=80",
            inStock = true,
            stockCount = 25,
            badge = "Mali Mali Favorite",
            isDealOfDay = false,
            shortDescription = "Die-Cast Granite Stone Non-Stick, Induction & Gas Compatible, Tempered Glass Lids",
            fullDescription = "Premium scratch-resistant cookware set consisting of 3 casserole pots, 1 saucepan, 1 deep frypan and cooking utensils.",
            specs = mapOf("Coating" to "5-Layer German Granite Stone", "Pieces" to "12-Piece Set")
        ),
        Product(
            id = "395f9628-1669-50ba-85bd-5b10e02eaec9",
            title = "K-Gas 6kg Clean Cooking Gas (Refill Exchange)",
            category = "lpg_gas",
            price = 1500.0,
            originalPrice = 1650.0,
            rating = 4.9,
            reviewsCount = 510,
            imageUrl = "https://images.unsplash.com/photo-1585338107529-13afc5f02586?auto=format&fit=crop&w=600&q=80",
            inStock = true,
            stockCount = 95,
            badge = "Most Popular",
            isDealOfDay = false,
            shortDescription = "6kg Gas Refill Exchange for K-Gas cylinders. Direct express delivery across Molo & Nakuru.",
            fullDescription = "High-heat blue flame cooking gas refill with verified tamper-proof hologram security seal.",
            specs = mapOf("Flame" to "Clean Smokeless Blue", "Net Weight" to "6.0 kg")
        ),
        Product(
            id = "a2e17a5a-bf3c-5d08-af30-a78e9b2379b6",
            title = "TotalEnergies 13kg LPG Gas (Refill Exchange)",
            category = "lpg_gas",
            price = 3200.0,
            originalPrice = 3400.0,
            rating = 4.95,
            reviewsCount = 420,
            imageUrl = "https://images.unsplash.com/photo-1585338107529-13afc5f02586?auto=format&fit=crop&w=600&q=80",
            inStock = true,
            stockCount = 85,
            badge = "15-Min Express",
            isDealOfDay = false,
            shortDescription = "Standard 13kg Empty Cylinder Exchange, Safety Valve Inspected, Express Doorstep Dispatch",
            fullDescription = "Genuine Total gas refill with safety shrink seal. Includes free hose leak check by certified delivery rider.",
            specs = mapOf("Gas Type" to "LPG (Propane/Butane)", "Net Weight" to "13.0 kg", "Valve" to "Standard 20mm Quick-On")
        ),
        Product(
            id = "358d7369-0627-5bdf-9e61-e574c3c6f593",
            title = "Reign Phantom X Next-Gen Gaming Console 1TB",
            category = "gaming",
            price = 68000.0,
            originalPrice = 75000.0,
            rating = 4.96,
            reviewsCount = 178,
            imageUrl = "https://images.unsplash.com/photo-1606813907291-d86efa9b94db?auto=format&fit=crop&w=600&q=80",
            inStock = true,
            stockCount = 12,
            badge = "Ultra HD 4K",
            isDealOfDay = false,
            shortDescription = "4K 120FPS Gaming, 1TB Custom Gen4 SSD, Dual Haptic Controller included, Ray Tracing",
            fullDescription = "Experience unprecedented load speeds and photorealistic graphics with customized AMD RDNA3 computing architecture.",
            specs = mapOf("Controllers" to "2x Haptic Wireless", "Resolution" to "True 4K 120Hz", "Storage" to "1TB Custom NVMe")
        ),
        Product(
            id = "ca26184a-9868-5790-abfb-66a200b7db49",
            title = "PowerBlend Nutri-Extractor 1200W Commercial",
            category = "appliances",
            price = 8500.0,
            originalPrice = 10500.0,
            rating = 4.78,
            reviewsCount = 98,
            imageUrl = "https://images.unsplash.com/photo-1570222094114-d054a817e56b?auto=format&fit=crop&w=600&q=80",
            inStock = true,
            stockCount = 45,
            badge = "Kitchen Pro",
            isDealOfDay = false,
            shortDescription = "1200W Pure Copper Motor, 6-Wing Stainless Blades, 2L BPA-Free Pitcher, Ice Crusher",
            fullDescription = "High-velocity heavy duty blender capable of crushing whole grains, ice blocks, and leafy greens in 30 seconds.",
            specs = mapOf("Motor" to "1200W High Torque", "Pitcher" to "2.0L Unbreakable Tritan")
        ),
        Product(
            id = "b2a37ed5-f241-5615-b0fd-b1d3dc54be3f",
            title = "Vortex Dual-Zone Digital Air Fryer 8.5L",
            category = "appliances",
            price = 15800.0,
            originalPrice = 18500.0,
            rating = 4.86,
            reviewsCount = 132,
            imageUrl = "https://images.unsplash.com/photo-1556911220-e15b29be8c8f?auto=format&fit=crop&w=600&q=80",
            inStock = true,
            stockCount = 28,
            badge = "Energy Saver",
            isDealOfDay = false,
            shortDescription = "8.5 Liters Dual Independent Baskets, 2400W Rapid Crisp, 10 Smart Presets, Sync Cook Technology",
            fullDescription = "Cook two different dishes at two different temperatures simultaneously with 85% less oil.",
            specs = mapOf("Capacity" to "8.5L Dual Baskets", "Power" to "2400W Rapid Crisp")
        ),
        Product(
            id = "3b7112ea-22e5-57b5-9611-10bfd276be02",
            title = "SecureLock Biometric Smart Deadbolt with Camera",
            category = "smart_home",
            price = 16500.0,
            originalPrice = 19500.0,
            rating = 4.92,
            reviewsCount = 53,
            imageUrl = "https://images.unsplash.com/photo-1558002038-1055907df827?auto=format&fit=crop&w=600&q=80",
            inStock = true,
            stockCount = 15,
            badge = "Top Security",
            isDealOfDay = false,
            shortDescription = "Fingerprint, PIN, RFID Card, App Remote Unlock, Built-in Video Doorbell & Anti-Peeping Keypad",
            fullDescription = "Commercial-grade zinc alloy smart door lock with instant phone notification and guest temporary passcodes.",
            specs = mapOf("Unlock Methods" to "Biometric, PIN, NFC, App, Physical Key")
        ),
        Product(
            id = "677414ab-7635-55f8-88f5-1b263f9eb24e",
            title = "Sentinel 360° AI Solar 4K Security Camera",
            category = "smart_home",
            price = 18900.0,
            originalPrice = 22000.0,
            rating = 4.88,
            reviewsCount = 67,
            imageUrl = "https://images.unsplash.com/photo-1557597774-9d273605dfa9?auto=format&fit=crop&w=600&q=80",
            inStock = true,
            stockCount = 22,
            badge = "Solar Powered",
            isDealOfDay = false,
            shortDescription = "4K Ultra-HD, 360° Pan-Tilt Auto Human Tracking, Color Night Vision, 4G SIM & Solar Continuous Power",
            fullDescription = "Autonomous perimeter security with smart PIR human and vehicle detection, two-way audio siren.",
            specs = mapOf("Connectivity" to "4G LTE + WiFi", "Power" to "12W Solar + 18000mAh Battery", "Resolution" to "4K 8MP")
        ),
        Product(
            id = "30abeb88-2157-5461-97cb-92d761c4d4ff",
            title = "SoundStream Rugged Party Boombox IP67",
            category = "audio",
            price = 14500.0,
            originalPrice = 17000.0,
            rating = 4.75,
            reviewsCount = 145,
            imageUrl = "https://images.unsplash.com/photo-1546435770-a3e426bf472b?auto=format&fit=crop&w=600&q=80",
            inStock = true,
            stockCount = 40,
            badge = "Waterproof",
            isDealOfDay = false,
            shortDescription = "80W Bass Boost, Floating Waterproof IP67, RGB Beat-Sync Lighting, 24h Power Bank Function",
            fullDescription = "Outdoor party speaker built to handle dust, rain, pool immersion, with dual passive radiators.",
            specs = mapOf("Battery" to "10400mAh", "Power" to "80W Dual Tweeter + Woofer", "Waterproof" to "IP67 Floating")
        ),
        Product(
            id = "e26d9266-41f0-528c-901b-b5166fe98a1d",
            title = "BassForge Cinema 5.1 Wireless Soundbar System",
            category = "audio",
            price = 42000.0,
            originalPrice = 48000.0,
            rating = 4.9,
            reviewsCount = 88,
            imageUrl = "https://images.unsplash.com/photo-1545454675-3531b543be5d?auto=format&fit=crop&w=600&q=80",
            inStock = true,
            stockCount = 14,
            badge = "Home Theater",
            isDealOfDay = false,
            shortDescription = "450W RMS Output, 8\" Wireless Down-Firing Subwoofer, Dolby Atmos, HDMI eARC, Bluetooth 5.3",
            fullDescription = "Transforms your living room into an IMAX theater with room-shaking low frequencies and dedicated center dialogue channel.",
            specs = mapOf("Inputs" to "HDMI eARC, Optical, BT 5.3", "Subwoofer" to "8-inch Wireless 200W", "Total Power" to "450W RMS")
        ),
        Product(
            id = "e111fac3-48f2-5419-a2cb-9151b8999e1c",
            title = "EchoPulse Ultra Wireless ANC Headset",
            category = "audio",
            price = 28500.0,
            originalPrice = 32000.0,
            rating = 4.8,
            reviewsCount = 210,
            imageUrl = "https://images.unsplash.com/photo-1505740420928-5e560c06d30e?auto=format&fit=crop&w=600&q=80",
            inStock = true,
            stockCount = 35,
            badge = "Hot Deal",
            isDealOfDay = false,
            shortDescription = "Hybrid Active Noise Cancellation, 40mm Beryllium Drivers, 50-hour Playtime, Spatial Audio",
            fullDescription = "Audiophile-grade studio acoustic profiling engineered for pure acoustic clarity and immersive bass.",
            specs = mapOf("Battery" to "50 Hours", "Driver" to "40mm Beryllium", "Noise Cancellation" to "Hybrid ANC up to -42dB")
        ),
        Product(
            id = "1ecbd3c4-0502-556f-90b8-856624d3c983",
            title = "Reign Titan Studio Workstation Desktop",
            category = "computing",
            price = 185000.0,
            originalPrice = 205000.0,
            rating = 4.95,
            reviewsCount = 41,
            imageUrl = "https://images.unsplash.com/photo-1587831990711-23ca6441447b?auto=format&fit=crop&w=600&q=80",
            inStock = true,
            stockCount = 8,
            badge = "Creator Pro",
            isDealOfDay = false,
            shortDescription = "AMD Ryzen 9 7900X, 64GB DDR5, 2TB Gen4 SSD, RTX 4080 Super 16GB, Liquid Cooled",
            fullDescription = "Architectural CAD, 3D render, and AI model workstation with custom silent loop liquid cooling.",
            specs = mapOf("CPU" to "AMD Ryzen 9 7900X", "GPU" to "RTX 4080 Super 16GB", "RAM" to "64GB DDR5")
        ),
        Product(
            id = "7fe22498-8f0d-5f4f-977e-c4ed038cf12b",
            title = "Quantum Core Ultra 14\" Slimbook",
            category = "computing",
            price = 98000.0,
            originalPrice = 112000.0,
            rating = 4.8,
            reviewsCount = 92,
            imageUrl = "https://images.unsplash.com/photo-1496181133206-80ce9b88a853?auto=format&fit=crop&w=600&q=80",
            inStock = true,
            stockCount = 18,
            badge = "Popular",
            isDealOfDay = false,
            shortDescription = "14\" 2.8K IPS, Intel Core i7 13th Gen, 16GB DDR5, 512GB NVMe, All-day Battery",
            fullDescription = "Ultralight magnesium alloy body offering 14 hours battery life for executives, engineers, and developers.",
            specs = mapOf("Battery" to "70Wh (14 hrs)", "Display" to "14-inch 2.8K 90Hz", "Processor" to "Intel Core i7-1360P", "RAM" to "16GB LPDDR5", "Storage" to "512GB NVMe")
        ),
        Product(
            id = "d7c9fe45-398b-5439-9072-90be9b2f9272",
            title = "Apex Blade Pro 16\" OLED Laptop",
            category = "computing",
            price = 145000.0,
            originalPrice = 165000.0,
            rating = 4.9,
            reviewsCount = 184,
            imageUrl = "https://images.unsplash.com/photo-1517336714731-489689fd1ca8?auto=format&fit=crop&w=600&q=80",
            inStock = true,
            stockCount = 24,
            badge = "Best Seller",
            isDealOfDay = false,
            shortDescription = "16\" 3.2K OLED 120Hz, Intel Core Ultra 9, 32GB RAM, 1TB NVMe, RTX 4070",
            fullDescription = "Flagship creator and gaming laptop engineered for precision, uncompromising speed, and thermal mastery.",
            specs = mapOf("Display" to "16-inch 3.2K OLED 120Hz", "GPU" to "RTX 4070 8GB GDDR6", "Processor" to "Intel Core Ultra 9 185H", "RAM" to "32GB LPDDR5X", "Storage" to "1TB Gen4 NVMe")
        ),
        Product(
            id = "aaaaaaaa-0000-4000-8000-000000000002",
            title = "Xiaomi Redmi 12",
            category = "mobile",
            price = 24500.0,
            originalPrice = 30000.0,
            rating = 4.8,
            reviewsCount = 50,
            imageUrl = "https://images.unsplash.com/photo-1598327105666-5b89351aff97?auto=format&fit=crop&w=600&q=80",
            inStock = true,
            stockCount = 15,
            badge = "Best Budget",
            isDealOfDay = true,
            shortDescription = "Xiaomi Redmi 12",
            fullDescription = "Xiaomi Redmi 12",
            specs = mapOf("Category" to "Mobile", "Warranty" to "12 Months Reign Guarantee")
        ),
        Product(
            id = "aaaaaaaa-0000-4000-8000-000000000004",
            title = "Oryx Gas Cylinder 13kg",
            category = "mali_mali",
            price = 4200.0,
            originalPrice = null,
            rating = 4.8,
            reviewsCount = 50,
            imageUrl = "https://images.unsplash.com/photo-1517336714731-489689fd1ca8?auto=format&fit=crop&w=600&q=80",
            inStock = true,
            stockCount = 10,
            badge = null,
            isDealOfDay = false,
            shortDescription = "Oryx Gas Cylinder 13kg",
            fullDescription = "Oryx Gas Cylinder 13kg",
            specs = mapOf("Category" to "Mali Mali", "Warranty" to "12 Months Reign Guarantee")
        )
    )

    private var prefs: SharedPreferences? = null
    private const val PREFS_KEY_CACHED_CATALOG = "reign_cached_backend_products"
    private const val PREFS_KEY_LPG_IMAGES = "reign_lpg_cylinder_images"

    // Network Connectivity State
    val isOnline: StateFlow<Boolean> = NetworkMonitor.isOnline

    // Server Live Connection State
    val isServerConnected = MutableStateFlow<Boolean>(false)

    // Dynamic Live Products Flow - empty by default so no products appear when server is off
    val liveProducts = MutableStateFlow<List<Product>>(emptyList())

    // Admin-uploaded LPG Gas cylinder image mappings
    val lpgCylinderImages = MutableStateFlow<Map<String, String>>(
        mapOf(
            "6kg" to "https://images.unsplash.com/photo-1542013936693-884638332954?auto=format&fit=crop&w=800&q=80",
            "13kg" to "https://images.unsplash.com/photo-1585837575652-267c041d77d4?auto=format&fit=crop&w=800&q=80",
            "50kg" to "https://images.unsplash.com/photo-1585338107529-13afc5f02586?auto=format&fit=crop&w=800&q=80",
            "ProGas" to "https://images.unsplash.com/photo-1585837575652-267c041d77d4?auto=format&fit=crop&w=800&q=80",
            "K-Gas" to "https://images.unsplash.com/photo-1542013936693-884638332954?auto=format&fit=crop&w=800&q=80",
            "TotalEnergies" to "https://images.unsplash.com/photo-1585837575652-267c041d77d4?auto=format&fit=crop&w=800&q=80",
            "Afrigas" to "https://images.unsplash.com/photo-1585338107529-13afc5f02586?auto=format&fit=crop&w=800&q=80",
            "Rubis" to "https://images.unsplash.com/photo-1585837575652-267c041d77d4?auto=format&fit=crop&w=800&q=80",
            "LakeGas" to "https://images.unsplash.com/photo-1542013936693-884638332954?auto=format&fit=crop&w=800&q=80",
            "regulator" to "https://upload.wikimedia.org/wikipedia/commons/9/92/Regulator%2CLPG%2CTamil_Nadu467.jpg",
            "hose" to "https://upload.wikimedia.org/wikipedia/commons/d/d8/Propane_torch_with_handle_and_hose_in_Tuntorp_1.jpg",
            "clamps" to "https://upload.wikimedia.org/wikipedia/commons/5/5a/Two_spring_Hose_Clamps_-_small.jpg",
            "burner" to "https://upload.wikimedia.org/wikipedia/commons/b/b6/Portable_propane_butane_burner-head-03.jpg"
        )
    )

    fun init(context: Context) {
        prefs = context.getSharedPreferences("reign_product_store", Context.MODE_PRIVATE)
        ApiClient.init(context)
        loadPersistedLpgImages()
        syncWithBackend()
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
                        isServerConnected.value = true
                        saveCachedBackendProducts(remoteProducts)
                        true
                    } else {
                        liveProducts.value = emptyList()
                        isServerConnected.value = true
                        false
                    }
                } else {
                    // Server returned error or is unreachable - clear products
                    liveProducts.value = emptyList()
                    isServerConnected.value = false
                    false
                }
            } catch (e: Exception) {
                // Server is completely off, connection refused or timeout - clear products
                Log.w("ProductRepository", "Backend server offline or unreachable: ${e.message}")
                liveProducts.value = emptyList()
                isServerConnected.value = false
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
