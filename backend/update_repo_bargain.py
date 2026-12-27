path = r"ReignAdminAndroidApp\app\src\main\java\com\reign\admin\data\repository\AdminRepository.kt"
with open(path, "r", encoding="utf-8") as f:
    content = f.read()

target = "items = items.map { AdminOrderItem(it.product.id, it.product.name, it.product.price, it.quantity) },"
replacement = "items = items.map { AdminOrderItem(it.product.id, if (it.isBargained) \"${it.product.name} (Bargained)\" else it.product.name, it.effectiveUnitPrice, it.quantity) },"

content = content.replace(target, replacement)

with open(path, "w", encoding="utf-8") as f:
    f.write(content)
print("Updated AdminRepository.kt with effectiveUnitPrice!")
