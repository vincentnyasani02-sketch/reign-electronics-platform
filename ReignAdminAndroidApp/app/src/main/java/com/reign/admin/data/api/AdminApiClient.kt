package com.reign.admin.data.api

import com.reign.admin.data.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

class AdminApiClient(var baseUrl: String = "http://10.0.2.2:5000/api") {

    private suspend fun request(
        endpoint: String,
        method: String = "GET",
        payload: String? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val fullUrl = if (endpoint.startsWith("http")) endpoint else "$baseUrl$endpoint"
            val url = URL(fullUrl)
            val conn = url.openConnection() as HttpURLConnection
            conn.requestMethod = method
            conn.connectTimeout = 4000
            conn.readTimeout = 4000
            conn.setRequestProperty("Accept", "application/json")

            if (payload != null && (method == "POST" || method == "PUT" || method == "PATCH")) {
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", "application/json")
                OutputStreamWriter(conn.outputStream).use { it.write(payload); it.flush() }
            }

            val code = conn.responseCode
            val isSuccess = code in 200..299
            val stream = if (isSuccess) conn.inputStream else (conn.errorStream ?: conn.inputStream)
            val reader = BufferedReader(InputStreamReader(stream))
            val sb = StringBuilder()
            var line: String?
            while (reader.readLine().also { line = it } != null) {
                sb.append(line)
            }
            reader.close()
            conn.disconnect()

            if (isSuccess) {
                Result.success(sb.toString())
            } else {
                Result.failure(Exception("HTTP $code: ${sb.toString()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun pingServer(): Boolean = withContext(Dispatchers.IO) {
        try {
            val res = request("/products?limit=1")
            res.isSuccess
        } catch (_: Exception) {
            false
        }
    }

    suspend fun fetchProducts(): Result<List<AdminProduct>> = withContext(Dispatchers.IO) {
        request("/products?limit=150").mapCatching { jsonStr ->
            val root = JSONObject(jsonStr)
            val arr = root.optJSONArray("products") ?: JSONArray()
            val list = mutableListOf<AdminProduct>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val id = obj.optString("id", obj.optString("productId", "PROD-$i"))
                val name = obj.optString("title", obj.optString("name", "Product"))
                val category = obj.optString("category", "General")
                val price = obj.optDouble("price", 0.0)
                val stock = obj.optInt("stock", 10)
                val image = obj.optString("image", obj.optString("imageUrl", ""))
                val rating = obj.optDouble("rating", 4.8)
                val description = obj.optString("description", "")
                val brand = obj.optString("brand", "")
                val sku = obj.optString("sku", id)
                list.add(
                    AdminProduct(
                        id = id,
                        name = name,
                        category = category,
                        price = price,
                        stock = stock,
                        image = image,
                        rating = rating,
                        description = description,
                        brand = brand,
                        sku = sku
                    )
                )
            }
            list
        }
    }

    suspend fun addProduct(
        name: String,
        category: String,
        price: Double,
        stock: Int,
        image: String,
        description: String
    ): Result<AdminProduct> = withContext(Dispatchers.IO) {
        val payload = JSONObject().apply {
            put("title", name)
            put("name", name)
            put("category", category)
            put("price", price)
            put("stock", stock)
            put("image", image)
            put("description", description)
        }.toString()

        request("/products", "POST", payload).mapCatching { jsonStr ->
            val root = JSONObject(jsonStr)
            val pObj = root.optJSONObject("product") ?: root
            val id = pObj.optString("id", "PROD-${System.currentTimeMillis() % 1000}")
            AdminProduct(
                id = id,
                name = name,
                category = category,
                price = price,
                stock = stock,
                image = image,
                description = description
            )
        }
    }

    suspend fun updateProductStock(productId: String, newStock: Int): Result<Boolean> = withContext(Dispatchers.IO) {
        val payload = JSONObject().apply {
            put("stock", newStock)
        }.toString()
        request("/products/$productId", "PUT", payload).map { true }
    }

    suspend fun deleteProduct(productId: String): Result<Boolean> = withContext(Dispatchers.IO) {
        request("/products/$productId", "DELETE").map { true }
    }

    suspend fun fetchOrders(): Result<List<AdminOrder>> = withContext(Dispatchers.IO) {
        request("/orders").mapCatching { jsonStr ->
            val root = JSONObject(jsonStr)
            val arr = root.optJSONArray("orders") ?: JSONArray()
            val list = mutableListOf<AdminOrder>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val id = obj.optString("id", obj.optString("orderId", "ORD-$i"))
                val customerName = obj.optString("customerName", obj.optString("customer", "Guest Customer"))
                val phone = obj.optString("phone", obj.optString("customerPhone", ""))
                val email = obj.optString("email", "")
                val total = obj.optDouble("total", obj.optDouble("totalAmount", 0.0))
                val paymentMethod = obj.optString("paymentMethod", "M-PESA")
                val status = obj.optString("status", "PENDING").uppercase()
                val date = obj.optString("date", obj.optString("dateCreated", "Recent"))
                val address = obj.optString("shippingAddress", obj.optString("address", "Nairobi CBD"))

                val itemsArr = obj.optJSONArray("items") ?: JSONArray()
                val items = mutableListOf<AdminOrderItem>()
                for (j in 0 until itemsArr.length()) {
                    val itObj = itemsArr.getJSONObject(j)
                    items.add(
                        AdminOrderItem(
                            productId = itObj.optString("productId", "PROD-$j"),
                            name = itObj.optString("name", itObj.optString("title", "Item")),
                            price = itObj.optDouble("price", 0.0),
                            quantity = itObj.optInt("quantity", 1)
                        )
                    )
                }

                list.add(
                    AdminOrder(
                        id = id,
                        orderId = id,
                        customerName = customerName,
                        customerPhone = phone,
                        customerEmail = email,
                        items = items,
                        total = total,
                        paymentMethod = paymentMethod,
                        status = status,
                        date = date,
                        deliveryAddress = address
                    )
                )
            }
            list
        }
    }

    suspend fun updateOrderStatus(orderId: String, newStatus: String): Result<Boolean> = withContext(Dispatchers.IO) {
        val payload = JSONObject().apply {
            put("status", newStatus)
        }.toString()
        request("/orders/$orderId/status", "PUT", payload).map { true }
    }

    suspend fun fetchRepairs(): Result<List<AdminRepairTicket>> = withContext(Dispatchers.IO) {
        request("/repairs").mapCatching { jsonStr ->
            val root = JSONObject(jsonStr)
            val arr = root.optJSONArray("repairs") ?: JSONArray()
            val list = mutableListOf<AdminRepairTicket>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val ticketId = obj.optString("ticketId", obj.optString("id", "REP-$i"))
                val customer = obj.optString("customer", obj.optString("customerName", "Customer"))
                val phone = obj.optString("phone", "")
                val device = obj.optString("device", obj.optString("deviceName", "Device"))
                val fault = obj.optString("fault", obj.optString("issueDescription", "Hardware Diagnostic"))
                val technician = obj.optString("technician", obj.optString("technicianName", "Marcus Vance"))
                val stage = obj.optString("stage", "Diagnostic")
                val cost = obj.optDouble("cost", obj.optDouble("estimatedCost", 0.0))
                val intakeMethodStr = obj.optString("intakeMethod", "DROP_OFF")
                val intakeMethod = if (intakeMethodStr.contains("RIDER", ignoreCase = true)) {
                    AdminRepairIntakeMethod.RIDER_PICKUP
                } else {
                    AdminRepairIntakeMethod.DROP_OFF
                }
                val pickupAddress = obj.optString("pickupAddress", "")
                val date = obj.optString("date", obj.optString("dateCreated", "Oct 31, 2026"))
                val notes = obj.optString("notes", "")

                list.add(
                    AdminRepairTicket(
                        ticketId = ticketId,
                        customer = customer,
                        phone = phone,
                        device = device,
                        fault = fault,
                        technician = technician,
                        stage = stage,
                        cost = cost,
                        intakeMethod = intakeMethod,
                        pickupAddress = pickupAddress,
                        date = date,
                        notes = notes
                    )
                )
            }
            list
        }
    }

    suspend fun createRepair(
        customer: String,
        phone: String,
        device: String,
        fault: String,
        cost: Double,
        technician: String,
        intakeMethod: AdminRepairIntakeMethod,
        pickupAddress: String
    ): Result<AdminRepairTicket> = withContext(Dispatchers.IO) {
        val payload = JSONObject().apply {
            put("customer", customer)
            put("customerName", customer)
            put("phone", phone)
            put("device", device)
            put("deviceName", device)
            put("fault", fault)
            put("issueDescription", fault)
            put("cost", cost)
            put("estimatedCost", cost)
            put("technician", technician)
            put("technicianName", technician)
            put("intakeMethod", if (intakeMethod == AdminRepairIntakeMethod.RIDER_PICKUP) "RIDER_PICKUP" else "DROP_OFF")
            put("pickupAddress", pickupAddress)
        }.toString()

        request("/repairs", "POST", payload).mapCatching { jsonStr ->
            val root = JSONObject(jsonStr)
            val rObj = root.optJSONObject("repair") ?: root
            val ticketId = rObj.optString("ticketId", "REP-${(100..999).random()}")
            AdminRepairTicket(
                ticketId = ticketId,
                customer = customer,
                phone = phone,
                device = device,
                fault = fault,
                technician = technician,
                stage = "Diagnostic",
                cost = cost,
                intakeMethod = intakeMethod,
                pickupAddress = pickupAddress,
                date = "Just now"
            )
        }
    }

    suspend fun updateRepairStage(ticketId: String, newStage: String): Result<Boolean> = withContext(Dispatchers.IO) {
        val payload = JSONObject().apply {
            put("stage", newStage)
        }.toString()
        request("/repairs/$ticketId/stage", "PUT", payload).map { true }
    }

    suspend fun createPosOrder(
        customerName: String,
        customerPhone: String,
        items: List<PosCartItem>,
        paymentMethod: String,
        total: Double
    ): Result<String> = withContext(Dispatchers.IO) {
        val itemsArr = JSONArray()
        for (item in items) {
            val itObj = JSONObject().apply {
                put("productId", item.product.id)
                put("title", item.product.name)
                put("name", item.product.name)
                put("price", item.product.price)
                put("quantity", item.quantity)
            }
            itemsArr.put(itObj)
        }

        val payload = JSONObject().apply {
            put("customerName", customerName.ifBlank { "Walk-in POS Customer" })
            put("phone", customerPhone.ifBlank { "N/A" })
            put("total", total)
            put("totalAmount", total)
            put("paymentMethod", paymentMethod)
            put("status", "DELIVERED")
            put("items", itemsArr)
            put("channel", "POS_TERMINAL")
        }.toString()

        request("/orders", "POST", payload).mapCatching { jsonStr ->
            val root = JSONObject(jsonStr)
            root.optString("orderId", root.optString("id", "POS-${System.currentTimeMillis() % 100000}"))
        }
    }
}
