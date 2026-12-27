# Reign Admin Android Application

> **Standalone Android Operations & POS Management Suite for Reign Electronics & Mali Mali**  
> Matches all core capabilities of the web Admin Portal (`admin/index.html`, `inventory.html`, `orders.html`, `repairs.html`, and `pos.html`).

---

## 📱 Application Modules & Features

### 1. Operations Dashboard (`DashboardScreen.kt`)
- **Real-Time KPIs**: Live gross revenue counter, customer orders volume, active diagnostic repairs in progress, and low stock warehouse alerts.
- **Quick Action Bar**: One-tap access to **New POS Sale**, **Add New Product**, **Log Diagnostic Ticket**, and **Sync Live Database**.
- **Recent Orders Live Feed**: Real-time status cards (Pending, Processing, Dispatched, Delivered).
- **Warehouse Alert Stream**: Highlights products with stock $\le 5$ with immediate 1-tap `+10 Restock` button.

### 2. Inventory & Catalog Management (`InventoryScreen.kt`)
- Full catalog view with async image loading (Coil), titles, categories, pricing (KSh), and stock indicators.
- Multi-field search (by title, category, or SKU) and category chip filtering.
- **1-Tap Stock Adjustments**: Instant `+` and `-` quantity adjustment buttons that sync with backend `/api/products/{id}`.
- **Add Product Modal**: Complete product registration form with name, category, price, stock, image URL, and specs.

### 3. Orders & Fulfillment (`OrdersScreen.kt`)
- Tabbed status filter: `ALL`, `PENDING`, `PROCESSING`, `DISPATCHED`, `DELIVERED`.
- Detailed breakdown with customer contact, doorstep delivery address, items list, payment method (M-Pesa, Card, Cash), and total.
- **Workflow State Transitions**: Single-tap progression (`Mark Processing` $\to$ `Mark Dispatched 🏍️` $\to$ `Mark Delivered ✅`).

### 4. Repairs & Diagnostic Kanban (`RepairsScreen.kt`)
- 4-Stage Kanban Workflow:
  1. 🔍 **Diagnostic Scan**
  2. ⚙️ **In Repair**
  3. 📦 **Ready for Pickup**
  4. ✅ **Completed & Closed**
- **Handover Badges**:
  - 🏍️ `Rider Pick-up: [Doorstep Address]` (Amber alert badge)
  - 🏢 `Station Drop-off (Molo Central Depot)` (Clean gray badge)
- **Log Diagnostic Ticket Dialog**: Customer info, device model, reported symptoms, lead technician, estimated cost, and handover choice (Station vs. Courier Rider).

### 5. Staff POS Register (`PosScreen.kt`)
- **Step 1 - Cart Building**: Browse catalog, search items, adjust quantity, and view live subtotal.
- **Step 2 - Checkout Drawer**: Customer info, payment method selector (**M-PESA**, **CASH**, **CARD**), and "Complete Sale" action.
- **Instant Digital Receipt**: Pops up receipt dialog with items summary, timestamp, and transaction code, immediately deducting sold items from inventory.

### 6. Admin Settings & Server Connectivity (`SettingsScreen.kt`)
- Dynamic API Base URL configuration:
  - Default: `http://10.0.2.2:5000/api` (Android Emulator to local host)
  - LAN: `http://192.168.x.x:5000/api` (Physical Android device on WiFi)
  - Remote: `https://[tunnel-name].trycloudflare.com/api` (Cloudflare Global Edge Tunnel)
- Real-time connection ping indicator (🟢 Live vs 🔴 Offline).
- Active staff profile (Super Admin).

---

## 🛠️ Tech Stack
- **Language**: Kotlin 1.9.22
- **UI Toolkit**: Jetpack Compose with Material 3 Design
- **Architecture**: MVVM with Repository Pattern, StateFlow & Coroutines
- **Networking**: `AdminApiClient` (native `HttpURLConnection` + `org.json` for zero-overhead, ultra-reliable network calls)
- **Image Engine**: Coil Compose (`io.coil-kt:coil-compose:2.6.0`)
- **Theme**: Slate Dark Mode (`#0F172A`), Reign Emerald (`#2ECA6A`), and Tech Amber (`#FF7D3B`)

---

## 🚀 How to Run

### Open in Android Studio
1. Open Android Studio.
2. Select **Open** and choose the `ReignAdminAndroidApp` directory (`c:\Users\HP\Desktop\EstateAgency\ReignAdminAndroidApp`).
3. Allow Gradle to sync.
4. Select an Android Emulator or physical device and click **Run (Shift + F10)**.

### Build from Command Line (Terminal)
```powershell
cd c:\Users\HP\Desktop\EstateAgency\ReignAdminAndroidApp
.\gradlew assembleDebug
```
The output APK will be generated at:
`ReignAdminAndroidApp/app/build/outputs/apk/debug/app-debug.apk`
