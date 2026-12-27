file_path = r"c:\Users\HP\Desktop\EstateAgency\ReignAndroidApp\app\src\main\java\com\reign\electronics\ui\components\LpgGasSection.kt"
with open(file_path, "r", encoding="utf-8") as f:
    text = f.read()

p1 = text.find("// Step 1 Pill")
p2 = text.find("if (currentStep != 1) {", p1)

new_pills = """// Step 1 Pill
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
                        value = if (isRefillOnly) "Refill Swap" else "New Cylinder Kit",
                        icon = Icons.Default.Refresh,
                        accentColor = ThemeBluePrimary,
                        onChangeClick = { currentStep = 3 }
                    )
                }

                // Step 4 Pill
                if (currentStep > 4 || (maxStepReached >= 4 && currentStep != 4)) {
                    val accSummary = if (selectedAccessories.isNotEmpty()) {
                        "${selectedAccessories.size} Added (+KSh %,d)".format(accessoriesTotal.toInt())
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
                }
            }

            """

if p1 != -1 and p2 != -1:
    text = text[:p1] + new_pills + text[p2:]
    with open(file_path, "w", encoding="utf-8") as f:
        f.write(text)
    print("Pills updated successfully.")
else:
    print(f"Error finding pills: p1={p1}, p2={p2}")
