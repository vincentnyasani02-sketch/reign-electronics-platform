path = r"ReignAdminAndroidApp\app\src\main\java\com\reign\admin\data\api\AdminApiClient.kt"
with open(path, "r", encoding="utf-8") as f:
    content = f.read()

target = """                put("price", item.product.price)
                put("quantity", item.quantity)
                put("sku", item.product.sku)"""

replacement = """                put("price", item.effectiveUnitPrice)
                put("originalPrice", item.product.price)
                put("isBargained", item.isBargained)
                put("bargainSavings", item.totalSavings)
                put("quantity", item.quantity)
                put("sku", item.product.sku)"""

content = content.replace(target, replacement)

with open(path, "w", encoding="utf-8") as f:
    f.write(content)
print("Updated AdminApiClient.kt with effectiveUnitPrice and bargain details!")
