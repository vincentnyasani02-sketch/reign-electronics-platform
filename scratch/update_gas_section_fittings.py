path = r"C:\Users\HP\Desktop\EstateAgency\ReignAndroidApp\app\src\main\java\com\reign\electronics\ui\components\LpgGasSection.kt"

with open(path, "r", encoding="utf-8") as f:
    text = f.read()

# 1. Add fillMaxSize import if missing
if "import androidx.compose.foundation.layout.fillMaxSize" not in text:
    text = text.replace(
        "import androidx.compose.foundation.layout.fillMaxWidth",
        "import androidx.compose.foundation.layout.fillMaxSize\nimport androidx.compose.foundation.layout.fillMaxWidth"
    )

# 2. Update GasAccessory data class
target_data_class = """data class GasAccessory(
    val id: String,
    val name: String,
    val price: Double,
    val description: String,
    val icon: ImageVector
)"""

repl_data_class = """data class GasAccessory(
    val id: String,
    val name: String,
    val price: Double,
    val description: String,
    val icon: ImageVector,
    val imageUrl: String
)"""

text = text.replace(target_data_class, repl_data_class)

# 3. Update accessoriesList with real imageUrls
target_accessories_list = """    val accessoriesList = listOf(
        GasAccessory(
            id = "regulator",
            name = "EPRA Safety Low-Pressure Regulator",
            price = 850.0,
            description = "Certified 20mm click-on valve with auto safety shut-off",
            icon = Icons.Default.Security
        ),
        GasAccessory(
            id = "hose",
            name = "1.5m Reinforced Safety Hose",
            price = 350.0,
            description = "3-layer flame retardant rubber tubing",
            icon = Icons.Default.Build
        ),
        GasAccessory(
            id = "clamps",
            name = "Steel Butterfly Clamps (2 Pcs)",
            price = 120.0,
            description = "Heavy gauge tight sealing leak-proof clamps",
            icon = Icons.Default.Verified
        ),
        GasAccessory(
            id = "burner",
            name = "6kg High-Heat Cast Burner Top",
            price = 650.0,
            description = "Heavy cast iron blue flame burner & pot stand",
            icon = Icons.Default.LocalFireDepartment
        )
    )"""

repl_accessories_list = """    val accessoriesList = listOf(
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
    )"""

text = text.replace(target_accessories_list, repl_accessories_list)

# 4. Update the Box with the real product AsyncImage
target_box = """                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isChecked) ThemeBlueVibrant.copy(alpha = 0.15f) else ThemeIceWhite),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = acc.icon,
                                        contentDescription = null,
                                        tint = if (isChecked) ThemeBlueVibrant else TextMuted,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }"""

repl_box = """                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(ThemeIceWhite)
                                        .border(
                                            1.dp,
                                            if (isChecked) ThemeBlueVibrant else BorderClean,
                                            RoundedCornerShape(10.dp)
                                        )
                                ) {
                                    AsyncImage(
                                        model = acc.imageUrl,
                                        contentDescription = acc.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }"""

# Normalize and check
text_norm = text.replace('\r\n', '\n')
target_box_norm = target_box.replace('\r\n', '\n')
repl_box_norm = repl_box.replace('\r\n', '\n')

assert target_box_norm in text_norm, "Target box not found!"
text_norm = text_norm.replace(target_box_norm, repl_box_norm)

with open(path, "w", encoding="utf-8") as f:
    f.write(text_norm)

print("SUCCESS: Updated LpgGasSection.kt with real fitting images!")
