path = r"ReignAdminAndroidApp\app\src\main\java\com\reign\admin\data\model\AdminModels.kt"
with open(path, "r", encoding="utf-8") as f:
    content = f.read()

target = """data class PosCartItem(
    val product: AdminProduct,
    var quantity: Int
)"""

replacement = """data class PosCartItem(
    val product: AdminProduct,
    var quantity: Int,
    var bargainedPrice: Double? = null
) {
    val effectiveUnitPrice: Double
        get() = bargainedPrice ?: product.price

    val lineTotal: Double
        get() = effectiveUnitPrice * quantity

    val isBargained: Boolean
        get() = bargainedPrice != null && bargainedPrice != product.price

    val unitSavings: Double
        get() = if (isBargained) (product.price - effectiveUnitPrice).coerceAtLeast(0.0) else 0.0

    val totalSavings: Double
        get() = unitSavings * quantity
}"""

content = content.replace(target, replacement)

with open(path, "w", encoding="utf-8") as f:
    f.write(content)
print("Updated PosCartItem in AdminModels.kt!")
