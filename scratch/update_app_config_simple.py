import os
import json

# 1. Update AppConfigRepository.kt
repo_path = r"c:\Users\HP\Desktop\EstateAgency\ReignAndroidApp\app\src\main\java\com\reign\electronics\data\repository\AppConfigRepository.kt"
with open(repo_path, "r", encoding="utf-8") as f:
    text = f.read()

# Replace defaultLpgBrands
p_brands_start = text.find("    val defaultLpgBrands = listOf(")
p_brands_end = text.find("    private val _lpgBrands = MutableStateFlow", p_brands_start)

new_default_brands = '''    val defaultLpgBrands = listOf(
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

'''
if p_brands_start != -1 and p_brands_end != -1:
    text = text[:p_brands_start] + new_default_brands + text[p_brands_end:]

# Replace defaultLpgFittings
p_fittings_start = text.find("    val defaultLpgFittings = listOf(")
p_fittings_end = text.find("    private val _lpgFittings = MutableStateFlow", p_fittings_start)

new_default_fittings = '''    val defaultLpgFittings = listOf(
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

'''
if p_fittings_start != -1 and p_fittings_end != -1:
    text = text[:p_fittings_start] + new_default_fittings + text[p_fittings_end:]

# Replace defaultLpgSizes
p_sizes_start = text.find("    val defaultLpgSizes = listOf(")
p_sizes_end = text.find("    private val _lpgSizes = MutableStateFlow", p_sizes_start)

new_default_sizes = '''    val defaultLpgSizes = listOf(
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

'''
if p_sizes_start != -1 and p_sizes_end != -1:
    text = text[:p_sizes_start] + new_default_sizes + text[p_sizes_end:]

with open(repo_path, "w", encoding="utf-8") as f:
    f.write(text)
print("AppConfigRepository.kt defaults updated.")

# 2. Update backend app_config.py
backend_model_path = r"c:\Users\HP\Desktop\EstateAgency\backend\app\models\app_config.py"
with open(backend_model_path, "r", encoding="utf-8") as f:
    b_text = f.read()

b_brands_start = b_text.find("DEFAULT_LPG_BRANDS = [")
b_brands_end = b_text.find("DEFAULT_LPG_FITTINGS = [", b_brands_start)

new_b_brands = '''DEFAULT_LPG_BRANDS = [
    {
        "id": "progas",
        "name": "ProGas",
        "brandColor": "#00A859",
        "certificationTag": "EPRA Certified",
        "description": "Clean blue flame",
        "imageUrl": "assets/img/gas/progas.jpg"
    },
    {
        "id": "totalenergies",
        "name": "TotalEnergies",
        "brandColor": "#E52420",
        "certificationTag": "Total Shesha Cap",
        "description": "Anti-leak safety",
        "imageUrl": "assets/img/gas/totalenergies.jpg"
    },
    {
        "id": "kgas",
        "name": "K-Gas",
        "brandColor": "#FF9800",
        "certificationTag": "KenolKobil Original",
        "description": "High heat flame",
        "imageUrl": "assets/img/gas/kgas.jpg"
    },
    {
        "id": "afrigas",
        "name": "Afrigas",
        "brandColor": "#0082C8",
        "certificationTag": "Vivo Energy",
        "description": "Brass safety valve",
        "imageUrl": "assets/img/gas/afrigas.jpg"
    },
    {
        "id": "rubis",
        "name": "Rubis",
        "brandColor": "#D32F2F",
        "certificationTag": "Rubis Ultra-Safe",
        "description": "Pressure tested",
        "imageUrl": "assets/img/gas/13kg.jpg"
    },
    {
        "id": "lakegas",
        "name": "LakeGas",
        "brandColor": "#0288D1",
        "certificationTag": "Lake Oil Certified",
        "description": "Clean burn",
        "imageUrl": "assets/img/gas/6kg.jpg"
    }
]

'''
if b_brands_start != -1 and b_brands_end != -1:
    b_text = b_text[:b_brands_start] + new_b_brands + b_text[b_brands_end:]

b_fittings_start = b_text.find("DEFAULT_LPG_FITTINGS = [")
b_fittings_end = b_text.find("DEFAULT_LPG_SIZES = [", b_fittings_start)

new_b_fittings = '''DEFAULT_LPG_FITTINGS = [
    {
        "id": "regulator",
        "name": "EPRA Gas Regulator",
        "price": 850.0,
        "description": "Auto shut-off safety valve",
        "imageUrl": "assets/img/gas/regulator.jpg"
    },
    {
        "id": "hose",
        "name": "Safety Gas Hose (1.5m)",
        "price": 350.0,
        "description": "Flame-retardant tube",
        "imageUrl": "assets/img/gas/hose.jpg"
    },
    {
        "id": "clamps",
        "name": "Steel Clamps (2 Pcs)",
        "price": 120.0,
        "description": "Leak-proof seal",
        "imageUrl": "assets/img/gas/clamps.jpg"
    },
    {
        "id": "burner",
        "name": "High-Heat Burner Top",
        "price": 650.0,
        "description": "Heavy pot stand",
        "imageUrl": "assets/img/gas/burner.jpg"
    }
]

'''
if b_fittings_start != -1 and b_fittings_end != -1:
    b_text = b_text[:b_fittings_start] + new_b_fittings + b_text[b_fittings_end:]

b_sizes_start = b_text.find("DEFAULT_LPG_SIZES = [")
b_sizes_end = b_text.find("DEFAULT_STORE_INFO = {", b_sizes_start)

new_b_sizes = '''DEFAULT_LPG_SIZES = [
    {
        "size": "6kg",
        "title": "6kg Compact",
        "profile": "Small & Portable (1-2 People)",
        "burnTime": "",
        "tareSpec": "",
        "priceRefill": 1450.0,
        "priceNewSet": 3250.0,
        "badgeText": "PORTABLE",
        "badgeColor": "#2563EB",
        "isFeatured": False,
        "imageUrl": "assets/img/gas/6kg.jpg"
    },
    {
        "size": "13kg",
        "title": "13kg Standard",
        "profile": "Family Size (Most Popular)",
        "burnTime": "",
        "tareSpec": "",
        "priceRefill": 3200.0,
        "priceNewSet": 6700.0,
        "badgeText": "★ MOST POPULAR",
        "badgeColor": "#DC2626",
        "isFeatured": True,
        "imageUrl": "assets/img/gas/13kg.jpg"
    },
    {
        "size": "50kg",
        "title": "50kg Heavy",
        "profile": "Commercial Heavy Output",
        "burnTime": "",
        "tareSpec": "",
        "priceRefill": 11500.0,
        "priceNewSet": 21000.0,
        "badgeText": "COMMERCIAL",
        "badgeColor": "#1E3A8A",
        "isFeatured": False,
        "imageUrl": "assets/img/gas/50kg.jpg"
    }
]

'''
if b_sizes_start != -1 and b_sizes_end != -1:
    b_text = b_text[:b_sizes_start] + new_b_sizes + b_text[b_sizes_end:]

with open(backend_model_path, "w", encoding="utf-8") as f:
    f.write(b_text)
print("backend app_config.py defaults updated.")
