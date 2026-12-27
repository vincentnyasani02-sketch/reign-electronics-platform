path = r"ReignAdminAndroidApp\app\src\main\java\com\reign\admin\ui\viewmodel\AdminViewModel.kt"
with open(path, "r", encoding="utf-8") as f:
    content = f.read()

target = """    fun deleteItemFromPosCart(productId: String) {
        val current = _posCart.value.toMutableList()
        current.removeAll { it.product.id == productId }
        _posCart.value = current
    }"""

replacement = """    fun deleteItemFromPosCart(productId: String) {
        val current = _posCart.value.toMutableList()
        current.removeAll { it.product.id == productId }
        _posCart.value = current
    }

    // Bargaining / Price Negotiation for Walk-in Customers
    fun updateItemBargainedPrice(productId: String, agreedPrice: Double) {
        val current = _posCart.value.toMutableList()
        val idx = current.indexOfFirst { it.product.id == productId }
        if (idx != -1) {
            val item = current[idx]
            current[idx] = item.copy(bargainedPrice = agreedPrice.coerceAtLeast(0.0))
            _posCart.value = current
            showToast("Bargained price for '${item.product.name}' set to KSh ${agreedPrice.toInt()}")
        }
    }

    fun resetItemBargainedPrice(productId: String) {
        val current = _posCart.value.toMutableList()
        val idx = current.indexOfFirst { it.product.id == productId }
        if (idx != -1) {
            val item = current[idx]
            current[idx] = item.copy(bargainedPrice = null)
            _posCart.value = current
            showToast("Price reset to original store price (KSh ${item.product.price.toInt()})")
        }
    }"""

content = content.replace(target, replacement)

# Replace grossSubtotal calculation
old_subtotal = "val grossSubtotal = items.sumOf { it.product.price * it.quantity }"
new_subtotal = "val grossSubtotal = items.sumOf { it.lineTotal }"
content = content.replace(old_subtotal, new_subtotal)

with open(path, "w", encoding="utf-8") as f:
    f.write(content)
print("Updated AdminViewModel.kt with bargaining support!")
