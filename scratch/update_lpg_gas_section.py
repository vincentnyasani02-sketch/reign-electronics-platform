import os
import re

file_path = r"c:\Users\HP\Desktop\EstateAgency\ReignAndroidApp\app\src\main\java\com\reign\electronics\ui\components\LpgGasSection.kt"

with open(file_path, "r", encoding="utf-8") as f:
    content = f.read()

# 1. Replace the brands & accessoriesList block
brands_start = content.find("    // Available Brands in Kenya with authentic brand styling")
accessories_end = content.find("    // Dynamic brand color animated transition")

if brands_start != -1 and accessories_end != -1:
    new_brands_block = '''    // Dynamic Gas Configs (Brands, Fittings, Sizes) synced live from Web Admin
    val lpgBrandsConfig by AppConfigRepository.lpgBrands.collectAsState()
    val lpgFittingsConfig by AppConfigRepository.lpgFittings.collectAsState()
    val lpgSizesConfig by AppConfigRepository.lpgSizes.collectAsState()

    // Dynamic Brands mapped with authentic colors and resolved images
    val brands = if (lpgBrandsConfig.isNotEmpty()) {
        lpgBrandsConfig.map { b ->
            val bColor = AppConfigRepository.parseComposeColor(b.brandColor, Color(0xFF00A859))
            GasBrand(
                name = b.name,
                brandColor = bColor,
                gradient = listOf(bColor, bColor.copy(alpha = 0.85f)),
                certificationTag = b.certificationTag,
                description = b.description,
                defaultImageUrl = AppConfigRepository.resolveImageUrl(b.imageUrl)
            )
        }
    } else {
        listOf(
            GasBrand(
                name = "ProGas",
                brandColor = Color(0xFF00A859),
                gradient = listOf(Color(0xFF00A859), Color(0xFF007A40)),
                certificationTag = "EPRA & KEBS Certified • 99.9% Clean Burn",
                description = "Kenya's trusted household gas with signature blue flame efficiency.",
                defaultImageUrl = "https://images.unsplash.com/photo-1585837575652-267c041d77d4?auto=format&fit=crop&w=800&q=80"
            )
        )
    }

    val currentBrandObj = brands.firstOrNull { it.name == selectedBrand } ?: brands[0]

    // Kenya Gas Safety Accessories mapped dynamically from Web Admin
    val accessoriesList = if (lpgFittingsConfig.isNotEmpty()) {
        lpgFittingsConfig.map { f ->
            val icon = when {
                f.id.contains("regulator", ignoreCase = true) || f.name.contains("regulator", ignoreCase = true) -> Icons.Default.Security
                f.id.contains("hose", ignoreCase = true) || f.name.contains("hose", ignoreCase = true) -> Icons.Default.Build
                f.id.contains("clamp", ignoreCase = true) || f.name.contains("clamp", ignoreCase = true) -> Icons.Default.Verified
                f.id.contains("burner", ignoreCase = true) || f.name.contains("burner", ignoreCase = true) -> Icons.Default.LocalFireDepartment
                else -> Icons.Default.Build
            }
            GasAccessory(
                id = f.id,
                name = f.name,
                price = f.price,
                description = f.description,
                icon = icon,
                imageUrl = AppConfigRepository.resolveImageUrl(f.imageUrl)
            )
        }
    } else {
        listOf(
            GasAccessory(
                id = "regulator",
                name = "EPRA Safety Low-Pressure Regulator",
                price = 850.0,
                description = "Certified 20mm click-on valve with auto safety shut-off",
                icon = Icons.Default.Security,
                imageUrl = lpgImages["regulator"] ?: "https://upload.wikimedia.org/wikipedia/commons/9/92/Regulator%2CLPG%2CTamil_Nadu467.jpg"
            ),
            GasAccessory(
                id = "hose",
                name = "1.5m Reinforced Safety Hose",
                price = 350.0,
                description = "3-layer flame retardant rubber tubing",
                icon = Icons.Default.Build,
                imageUrl = lpgImages["hose"] ?: "https://upload.wikimedia.org/wikipedia/commons/d/d8/Propane_torch_with_handle_and_hose_in_Tuntorp_1.jpg"
            ),
            GasAccessory(
                id = "clamps",
                name = "Steel Butterfly Clamps (2 Pcs)",
                price = 120.0,
                description = "Heavy gauge tight sealing leak-proof clamps",
                icon = Icons.Default.Verified,
                imageUrl = lpgImages["clamps"] ?: "https://upload.wikimedia.org/wikipedia/commons/5/5a/Two_spring_Hose_Clamps_-_small.jpg"
            ),
            GasAccessory(
                id = "burner",
                name = "6kg High-Heat Cast Burner Top",
                price = 650.0,
                description = "Heavy cast iron blue flame burner & pot stand",
                icon = Icons.Default.LocalFireDepartment,
                imageUrl = lpgImages["burner"] ?: "https://upload.wikimedia.org/wikipedia/commons/b/b6/Portable_propane_butane_burner-head-03.jpg"
            )
        )
    }

    // Active size card configuration
    val currentSizeConfig = lpgSizesConfig.firstOrNull { it.size == selectedSize }

    // Base cylinder price calculation from dynamic cards specs
    val baseCylinderPrice = if (currentSizeConfig != null) {
        if (isRefillOnly) currentSizeConfig.priceRefill else currentSizeConfig.priceNewSet
    } else {
        when (selectedSize) {
            "6kg" -> if (isRefillOnly) price6kg else (price6kg + 1800.0)
            "13kg" -> if (isRefillOnly) price13kg else (price13kg + 3500.0)
            else -> if (isRefillOnly) price50kg else (price50kg + 9500.0) // 50kg
        }
    }

    // Accessories cost
    val accessoriesTotal = accessoriesList
        .filter { it.id in selectedAccessories }
        .sumOf { it.price }

    val finalTotal = baseCylinderPrice + accessoriesTotal

'''
    content = content[:brands_start] + new_brands_block + content[accessories_end:]
    print("Block 1 (brands/accessories/pricing) replaced successfully.")
else:
    print(f"Error: Block 1 bounds not found: brands_start={brands_start}, accessories_end={accessories_end}")

# 2. Replace Step 1 Size Cards with dynamic iteration over lpgSizesConfig
step1_cards_marker = '                    Column(\n                        modifier = Modifier.fillMaxWidth(),\n                        verticalArrangement = Arrangement.spacedBy(10.dp)\n                    ) {'
# Find first occurrence after PROMPT STEP 1
step1_pos = content.find("PROMPT STEP 1: SIZE OF THE GAS")
if step1_pos != -1:
    col_pos = content.find(step1_cards_marker, step1_pos)
    col_end = content.find("                    }\n\n                    if (maxStepReached >= 6) {", col_pos)
    if col_pos != -1 and col_end != -1:
        new_step1_cards = '''                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        lpgSizesConfig.forEach { sizeCfg ->
                            val resolvedImg = AppConfigRepository.resolveImageUrl(sizeCfg.imageUrl)
                            val badgeClr = AppConfigRepository.parseComposeColor(sizeCfg.badgeColor, ThemeBlueVibrant)
                            GasSizePromptCard(
                                size = sizeCfg.size,
                                title = sizeCfg.title,
                                profile = sizeCfg.profile,
                                burnTime = sizeCfg.burnTime,
                                tareSpec = sizeCfg.tareSpec,
                                price = sizeCfg.priceRefill,
                                badgeText = sizeCfg.badgeText,
                                badgeColor = badgeClr,
                                imageUrl = resolvedImg,
                                isFeatured = sizeCfg.isFeatured,
                                onClick = {
                                    selectedSize = sizeCfg.size
                                    advanceToStep(2) // Card prompt disappears -> proceeds to brand!
                                }
                            )
                        }'''
        content = content[:col_pos] + new_step1_cards + content[col_end:]
        print("Block 2 (Step 1 dynamic size cards) replaced successfully.")
    else:
        print(f"Error: Step 1 column bounds not found: col_pos={col_pos}, col_end={col_end}")

# 3. In Step 3: Replace prices calculation with currentRefillPrice & currentNewSetPrice
step3_pos = content.find("PROMPT STEP 3: ORDER TYPE")
if step3_pos != -1:
    # Replace priceLabel in Option A
    old_opt_a = '''                            priceLabel = "KSh %,d".format(
                                when (selectedSize) {
                                    "6kg" -> price6kg
                                    "13kg" -> price13kg
                                    else -> price50kg
                                }.toInt()
                            ),'''
    new_opt_a = '''                            priceLabel = "KSh %,d".format(
                                (currentSizeConfig?.priceRefill ?: when (selectedSize) {
                                    "6kg" -> price6kg
                                    "13kg" -> price13kg
                                    else -> price50kg
                                }).toInt()
                            ),'''
    if old_opt_a in content:
        content = content.replace(old_opt_a, new_opt_a, 1)
        print("Block 3A (Step 3 Option A refill price) replaced successfully.")

    # Replace Option B complete kit price calculation
    old_opt_b = '''                        val kitExtra = when (selectedSize) {
                            "6kg" -> 1800.0
                            "13kg" -> 3500.0
                            else -> 9500.0
                        }
                        val kitTotal = when (selectedSize) {
                            "6kg" -> price6kg + kitExtra
                            "13kg" -> price13kg + kitExtra
                            else -> price50kg + kitExtra
                        }'''
    new_opt_b = '''                        val kitTotal = currentSizeConfig?.priceNewSet ?: (
                            (currentSizeConfig?.priceRefill ?: when (selectedSize) {
                                "6kg" -> price6kg
                                "13kg" -> price13kg
                                else -> price50kg
                            }) + when (selectedSize) {
                                "6kg" -> 1800.0
                                "13kg" -> 3500.0
                                else -> 9500.0
                            }
                        )'''
    if old_opt_b in content:
        content = content.replace(old_opt_b, new_opt_b, 1)
        print("Block 3B (Step 3 Option B new set price) replaced successfully.")

# 4. In Step 6: Ensure active cylinder url resolves properly
old_active_cylinder = '''                    val activeCylinderUrl = lpgImages[selectedBrand]
                        ?: lpgImages[selectedSize]
                        ?: currentBrandObj.defaultImageUrl'''
new_active_cylinder = '''                    val activeCylinderUrl = currentBrandObj.defaultImageUrl.ifBlank {
                        currentSizeConfig?.let { AppConfigRepository.resolveImageUrl(it.imageUrl) }
                            ?: lpgImages[selectedBrand]
                            ?: lpgImages[selectedSize]
                            ?: ""
                    }'''
if old_active_cylinder in content:
    content = content.replace(old_active_cylinder, new_active_cylinder, 1)
    print("Block 4 (Step 6 active cylinder url) replaced successfully.")

with open(file_path, "w", encoding="utf-8") as f:
    f.write(content)

print("LpgGasSection.kt updated and saved successfully.")
