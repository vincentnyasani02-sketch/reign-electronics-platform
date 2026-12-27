import os

file_path = r"c:\Users\HP\Desktop\EstateAgency\ReignAndroidApp\app\src\main\java\com\reign\electronics\ui\components\LpgGasSection.kt"

with open(file_path, "r", encoding="utf-8") as f:
    text = f.read()

# 1. Update CollapsedStepPills to be concise and uncluttered
old_pills = '''                // Step 1 Pill
                if (currentStep > 1) {
                    val sizeLabel = when (selectedSize) {
                        "6kg" -> "6kg Compact"
                        "13kg" -> "13kg Family Standard"
                        else -> "50kg Commercial Heavy"
                    }
                    val sizePrice = when (selectedSize) {
                        "6kg" -> price6kg
                        "13kg" -> price13kg
                        else -> price50kg
                    }
                    CollapsedStepPill(
                        stepNumber = 1,
                        label = "Cylinder Size",
                        value = "$sizeLabel • KSh %,d".format(sizePrice.toInt()),
                        icon = Icons.Default.LocalFireDepartment,
                        accentColor = ThemeRedPrimary,
                        onChangeClick = { currentStep = 1 }
                    )
                }

                // Step 2 Pill (Visible if currentStep > 2 || (maxStepReached >= 2 && currentStep != 2))
                if (currentStep > 2 || (maxStepReached >= 2 && currentStep != 2)) {
                    CollapsedStepPill(
                        stepNumber = 2,
                        label = "Gas Brand",
                        value = "$selectedBrand (${currentBrandObj.certificationTag})",
                        icon = Icons.Default.Verified,
                        accentColor = ThemeBlueVibrant,
                        onChangeClick = { currentStep = 2 }
                    )
                }

                // Step 3 Pill (Visible if currentStep > 3 || (maxStepReached >= 3 && currentStep != 3))
                if (currentStep > 3 || (maxStepReached >= 3 && currentStep != 3)) {
                    CollapsedStepPill(
                        stepNumber = 3,
                        label = "Order Type",
                        value = if (isRefillOnly) "🔄 Refill Exchange (Empty Swap)" else "✨ Complete New Cylinder Set",
                        icon = Icons.Default.Refresh,
                        accentColor = ThemeBluePrimary,
                        onChangeClick = { currentStep = 3 }
                    )
                }

                // Step 4 Pill (Visible if currentStep > 4 || (maxStepReached >= 4 && currentStep != 4))
                if (currentStep > 4 || (maxStepReached >= 4 && currentStep != 4)) {
                    val accSummary = if (selectedAccessories.isNotEmpty()) {
                        accessoriesList.filter { it.id in selectedAccessories }.joinToString(", ") { it.name } +
                                " (+KSh %,d)".format(accessoriesTotal.toInt())
                    } else {
                        "No Extra Fittings (Cylinder Only)"
                    }
                    CollapsedStepPill(
                        stepNumber = 4,
                        label = "Fittings",
                        value = accSummary,
                        icon = Icons.Default.Build,
                        accentColor = ThemeBlueVibrant,
                        onChangeClick = { currentStep = 4 }
                    )
                }

                // Step 5 Pill (Visible if currentStep > 5 || (maxStepReached >= 5 && currentStep != 5))
                if (currentStep > 5 || (maxStepReached >= 5 && currentStep != 5)) {
                    CollapsedStepPill(
                        stepNumber = 5,
                        label = "Delivery",
                        value = "$deliveryLocation • $deliveryScheduledTime",
                        icon = Icons.Default.LocationOn,
                        accentColor = ThemeRedPrimary,
                        onChangeClick = { currentStep = 5 }
                    )
                }'''

new_pills = '''                // Step 1 Pill
                if (currentStep > 1) {
                    val sizePrice = when (selectedSize) {
                        "6kg" -> price6kg
                        "13kg" -> price13kg
                        else -> price50kg
                    }
                    CollapsedStepPill(
                        stepNumber = 1,
                        label = "Size",
                        value = "${selectedSize.uppercase()} • KSh %,d".format(sizePrice.toInt()),
                        icon = Icons.Default.LocalFireDepartment,
                        accentColor = ThemeRedPrimary,
                        onChangeClick = { currentStep = 1 }
                    )
                }

                // Step 2 Pill
                if (currentStep > 2 || (maxStepReached >= 2 && currentStep != 2)) {
                    CollapsedStepPill(
                        stepNumber = 2,
                        label = "Brand",
                        value = selectedBrand,
                        icon = Icons.Default.Verified,
                        accentColor = ThemeBlueVibrant,
                        onChangeClick = { currentStep = 2 }
                    )
                }

                // Step 3 Pill
                if (currentStep > 3 || (maxStepReached >= 3 && currentStep != 3)) {
                    CollapsedStepPill(
                        stepNumber = 3,
                        label = "Type",
                        value = if (isRefillOnly) "Refill Swap" else "New Cylinder Set",
                        icon = Icons.Default.Refresh,
                        accentColor = ThemeBluePrimary,
                        onChangeClick = { currentStep = 3 }
                    )
                }

                // Step 4 Pill
                if (currentStep > 4 || (maxStepReached >= 4 && currentStep != 4)) {
                    val accSummary = if (selectedAccessories.isNotEmpty()) {
                        "${selectedAccessories.size} Fittings Added (+KSh %,d)".format(accessoriesTotal.toInt())
                    } else {
                        "None (Cylinder Only)"
                    }
                    CollapsedStepPill(
                        stepNumber = 4,
                        label = "Fittings",
                        value = accSummary,
                        icon = Icons.Default.Build,
                        accentColor = ThemeBlueVibrant,
                        onChangeClick = { currentStep = 4 }
                    )
                }

                // Step 5 Pill
                if (currentStep > 5 || (maxStepReached >= 5 && currentStep != 5)) {
                    CollapsedStepPill(
                        stepNumber = 5,
                        label = "Delivery",
                        value = deliveryLocation,
                        icon = Icons.Default.LocationOn,
                        accentColor = ThemeRedPrimary,
                        onChangeClick = { currentStep = 5 }
                    )
                }'''

if old_pills in text:
    text = text.replace(old_pills, new_pills, 1)
    print("1. CollapsedStepPills simplified successfully.")
else:
    print("Warning: old_pills not matched directly.")

# 2. Update Step 1 Header
text = text.replace(
    'title = "Select Gas Cylinder Size",\n                        subtitle = "Tap a cylinder card below to select size. Tap advances immediately."',
    'title = "1. Pick Gas Size",\n                        subtitle = "Tap the cylinder size you need:"'
)

# 3. Update Step 2 Header
text = text.replace(
    'title = "Select Certified Gas Brand / Company",\n                        subtitle = "Select an authentic EPRA & KEBS certified gas distributor in Molo"',
    'title = "2. Pick Gas Brand",\n                        subtitle = "Tap your preferred brand:"'
)

# 4. Update Step 3 Header & Cards
old_step3 = '''                    PromptHeaderBanner(
                        stepNumber = 3,
                        title = "Refill Exchange or Complete New Cylinder?",
                        subtitle = "Do you have an empty cylinder to swap or need a complete starter kit?"
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Option A: Refill Exchange (Royal Blue)
                        GasTypePromptCard(
                            title = "🔄 Refill Exchange (Empty Swap)",
                            subtitle = "Exchange your empty $selectedSize cylinder for a fresh, factory-sealed $selectedBrand.",
                            perks = listOf(
                                "Doorstep delivery in 30 minutes",
                                "Digital scale weighing before payment",
                                "Free safety leak & regulator test"
                            ),
                            priceLabel = "KSh %,d".format(
                                (currentSizeConfig?.priceRefill ?: when (selectedSize) {
                                    "6kg" -> price6kg
                                    "13kg" -> price13kg
                                    else -> price50kg
                                }).toInt()
                            ),
                            tag = "CUSTOMER BRINGS EMPTY CYLINDER",
                            accentColor = ThemeBlueVibrant,
                            onClick = {
                                isRefillOnly = true
                                advanceToStep(4) // Card prompt disappears -> proceeds to accessories!
                            }
                        )

                        // Option B: Complete New Set (Fire Red)
                        val kitTotal = currentSizeConfig?.priceNewSet ?: (
                            (currentSizeConfig?.priceRefill ?: when (selectedSize) {
                                "6kg" -> price6kg
                                "13kg" -> price13kg
                                else -> price50kg
                            }) + when (selectedSize) {
                                "6kg" -> 1800.0
                                "13kg" -> 3500.0
                                else -> 9500.0
                            }
                        )
                        GasTypePromptCard(
                            title = "✨ Complete New Cylinder Kit",
                            subtitle = "Brand new certified steel cylinder + solid brass valve + full gas fill.",
                            perks = listOf(
                                "Brand new factory pressure-tested cylinder",
                                "Certified anti-tamper security seal",
                                "Ownership booklet & lifelong refill eligibility"
                            ),
                            priceLabel = "KSh %,d".format(kitTotal.toInt()),
                            tag = "FULL STARTER KIT (NO EMPTY NEEDED)",
                            accentColor = ThemeRedPrimary,
                            onClick = {
                                isRefillOnly = false
                                advanceToStep(4) // Card prompt disappears -> proceeds to accessories!
                            }
                        )
                    }'''

new_step3 = '''                    PromptHeaderBanner(
                        stepNumber = 3,
                        title = "3. Refill or New Set?",
                        subtitle = "Do you have an empty cylinder to swap?"
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val currentRefillPrice = currentSizeConfig?.priceRefill ?: when (selectedSize) {
                            "6kg" -> price6kg
                            "13kg" -> price13kg
                            else -> price50kg
                        }
                        val kitTotal = currentSizeConfig?.priceNewSet ?: (
                            currentRefillPrice + when (selectedSize) {
                                "6kg" -> 1800.0
                                "13kg" -> 3500.0
                                else -> 9500.0
                            }
                        )

                        // Option A: Refill Exchange (Royal Blue)
                        GasTypePromptCard(
                            title = "🔄 Refill Exchange",
                            subtitle = "I have an empty $selectedSize cylinder to swap",
                            priceLabel = "KSh %,d".format(currentRefillPrice.toInt()),
                            tag = "EMPTY SWAP",
                            accentColor = ThemeBlueVibrant,
                            onClick = {
                                isRefillOnly = true
                                advanceToStep(4)
                            }
                        )

                        // Option B: Complete New Set (Fire Red)
                        GasTypePromptCard(
                            title = "✨ Complete New Cylinder",
                            subtitle = "Brand new $selectedSize cylinder with full gas (Starter Kit)",
                            priceLabel = "KSh %,d".format(kitTotal.toInt()),
                            tag = "NEW SET",
                            accentColor = ThemeRedPrimary,
                            onClick = {
                                isRefillOnly = false
                                advanceToStep(4)
                            }
                        )
                    }'''

if old_step3 in text:
    text = text.replace(old_step3, new_step3, 1)
    print("2. Step 3 simplified successfully.")
else:
    print("Warning: old_step3 not matched.")

# 5. Update Step 4 Header & Accessory Row (remove description clutter)
text = text.replace(
    'title = "Need Safety Fittings or Regulators?",\n                        subtitle = "Select any add-ons needed. Our technician installs and tests them free!"',
    'title = "4. Safety Fittings (Optional)",\n                        subtitle = "Add any fittings needed, or tap Continue below:"'
)

old_acc_col = '''                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = acc.name,
                                        color = if (isChecked) ThemeBluePrimary else TextNavy,
                                        fontSize = 13.sp,
                                        fontWeight = if (isChecked) FontWeight.Bold else FontWeight.Medium
                                    )
                                    Text(
                                        text = acc.description,
                                        color = TextMuted,
                                        fontSize = 11.sp
                                    )
                                }'''

new_acc_col = '''                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = acc.name,
                                        color = if (isChecked) ThemeBluePrimary else TextNavy,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (isChecked) "Added to your order" else "Tap to add",
                                        color = if (isChecked) ThemeBlueVibrant else TextMuted,
                                        fontSize = 11.5.sp
                                    )
                                }'''

if old_acc_col in text:
    text = text.replace(old_acc_col, new_acc_col, 1)
    print("3. Accessory row in Step 4 simplified successfully.")

# 6. Update Step 5 Header
text = text.replace(
    'title = "Delivery Destination & Dispatch Speed",\n                        subtitle = "Fast 15-25 min doorstep dispatch across Molo"',
    'title = "5. Delivery Location",\n                        subtitle = "Where should we bring your gas?"'
)

# 7. Update Step 6 Header
text = text.replace(
    'title = "Order Review & Instant Checkout",\n                        subtitle = "We weigh with certified digital scale and leak-test before payment"',
    'title = "6. Confirm & Order",\n                        subtitle = "Check your details and tap to confirm:"'
)

# 8. Replace GasSizePromptCard, GasBrandPromptCard, and GasTypePromptCard with clean, bold implementations
card_defs_start = text.find("fun GasSizePromptCard(")
card_defs_end = text.find("@Composable\nfun FastReturnToCheckoutButton")

if card_defs_start != -1 and card_defs_end != -1:
    new_card_defs = '''fun GasSizePromptCard(
    size: String,
    title: String,
    profile: String = "",
    burnTime: String = "",
    tareSpec: String = "",
    price: Double,
    badgeText: String = "",
    badgeColor: Color = ThemeBlueVibrant,
    imageUrl: String,
    modifier: Modifier = Modifier,
    isFeatured: Boolean = false,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .border(
                width = if (isFeatured) 2.dp else 1.dp,
                color = if (isFeatured) ThemeRedPrimary else BorderClean,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = if (isFeatured) ThemeOffWhite else ThemeWhite)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Big, Prominent Cylinder Image (76dp)
            Box(
                modifier = Modifier
                    .size(76.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ThemeWhite)
                    .border(1.dp, badgeColor.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
            ) {
                AsyncImage(
                    model = imageUrl,
                    contentDescription = "$size LPG cylinder",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(badgeColor)
                        .padding(vertical = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = size.uppercase(),
                        color = ThemeWhite,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            // Clean, Bold, Simple Info
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${size.uppercase()} Gas Cylinder",
                        color = TextNavy,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Black
                    )
                    if (badgeText.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(badgeColor.copy(alpha = 0.15f))
                                .border(1.dp, badgeColor.copy(alpha = 0.3f), RoundedCornerShape(4.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = badgeText,
                                color = badgeColor,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }

                val cleanSubtitle = when (size.lowercase()) {
                    "6kg" -> "Small & Portable • 1-2 People"
                    "13kg" -> "Standard Family Size • Most Popular"
                    "50kg" -> "Commercial Heavy Output"
                    else -> profile.ifBlank { "Certified Cooking Gas" }
                }

                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = cleanSubtitle,
                    color = TextMuted,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "From KSh %,d".format(price.toInt()),
                        color = ThemeRedPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(ThemeBlueVibrant)
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "Choose $size",
                            color = ThemeWhite,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Icon(
                            imageVector = Icons.Default.ArrowForward,
                            contentDescription = null,
                            tint = ThemeWhite,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------------------------------
// STEP 2 CARD: Brand / Company Prompt Card (Clean & Simple)
// ----------------------------------------------------------------------------
@Composable
fun GasBrandPromptCard(
    brand: GasBrand,
    imageUrl: String,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .border(1.5.dp, brand.brandColor.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
            .clickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = ThemeWhite)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(ThemeOffWhite)
                    .border(1.5.dp, brand.brandColor, RoundedCornerShape(10.dp))
            ) {
                AsyncImage(
                    model = imageUrl,
                    contentDescription = brand.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = brand.name,
                    color = TextNavy,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Black
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Verified,
                        contentDescription = null,
                        tint = brand.brandColor,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Genuine EPRA Gas",
                        color = brand.brandColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(ThemeBlueLight),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = ThemeBlueVibrant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

// ----------------------------------------------------------------------------
// STEP 3 CARD: Order Type (Simple 2 Choices)
// ----------------------------------------------------------------------------
@Composable
fun GasTypePromptCard(
    title: String,
    subtitle: String,
    perks: List<String> = emptyList(),
    priceLabel: String,
    tag: String,
    accentColor: Color,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .border(1.5.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
            .clickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = ThemeWhite)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    color = TextNavy,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Black
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(accentColor.copy(alpha = 0.12f))
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = tag,
                        color = accentColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = subtitle,
                color = TextMuted,
                fontSize = 13.sp
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = priceLabel,
                    color = ThemeRedPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(accentColor)
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = "Select",
                        color = ThemeWhite,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Default.ArrowForward,
                        contentDescription = null,
                        tint = ThemeWhite,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }
    }
}

'''
    text = text[:card_defs_start] + new_card_defs + text[card_defs_end:]
    print("4. Card definitions replaced with simple, clean versions.")
else:
    print(f"Error: card_defs_start={card_defs_start}, card_defs_end={card_defs_end}")

with open(file_path, "w", encoding="utf-8") as f:
    f.write(text)

print("LpgGasSection.kt updated and saved successfully.")
