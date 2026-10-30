package com.reign.electronics.data.model

data class DeliveryPoint(
    val id: String,
    val name: String,
    val town: String,
    val address: String,
    val landmark: String,
    val fee: Double,
    val hours: String,
    val phone: String,
    val status: String = "Active"
)

val DEFAULT_DELIVERY_POINTS = listOf(
    DeliveryPoint(
        id = "dp-molo-central",
        name = "Molo Central Flagship Hub",
        town = "Molo",
        address = "Posta Road, Opposite TotalEnergies",
        landmark = "Reign Plaza Ground Floor Counter",
        fee = 80.0,
        hours = "Mon - Sat: 7:30 AM - 8:30 PM • Sun: 9:00 AM - 6:00 PM",
        phone = "+254 712 345 678"
    ),
    DeliveryPoint(
        id = "dp-nakuru-cbd",
        name = "Nakuru CBD Station",
        town = "Nakuru",
        address = "Kenyatta Avenue, West End Mall",
        landmark = "Ground Floor next to Naivas Supermarket Entrance",
        fee = 100.0,
        hours = "Mon - Sun: 8:00 AM - 8:00 PM",
        phone = "+254 722 000 111"
    ),
    DeliveryPoint(
        id = "dp-nairobi-central",
        name = "Nairobi Central Hub",
        town = "Nairobi",
        address = "Moi Avenue, Kenya Cinema Plaza",
        landmark = "1st Floor, Shop Suite 14",
        fee = 120.0,
        hours = "Mon - Sat: 8:00 AM - 7:00 PM",
        phone = "+254 733 999 888"
    ),
    DeliveryPoint(
        id = "dp-elburgon-town",
        name = "Elburgon Town Hub",
        town = "Elburgon",
        address = "Commercial Street",
        landmark = "Opposite Equity Bank Agent",
        fee = 80.0,
        hours = "Mon - Sat: 8:00 AM - 6:30 PM",
        phone = "+254 715 444 333"
    ),
    DeliveryPoint(
        id = "dp-salgaa-rongai",
        name = "Salgaa / Rongai Junction Hub",
        town = "Salgaa",
        address = "Eldoret-Nakuru Highway Plaza",
        landmark = "Next to Shell Petrol Station",
        fee = 90.0,
        hours = "Mon - Sat: 8:00 AM - 7:00 PM",
        phone = "+254 718 555 666"
    )
)
