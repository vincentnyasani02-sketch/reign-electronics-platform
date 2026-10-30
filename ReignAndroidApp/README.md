# Reign Electronics & Mali Mali — Android Customer App

A native Android customer-facing mobile application built using **Kotlin**, **Jetpack Compose**, and **Material 3**, with a visual theme and feature set designed to match the **Reign Electronics & Mali Mali** web ecosystem.

---

## 📱 Features

1. **Brand Identity & Theme Matching**:
   - Styled with the signature **Reign Orange** (`#FF7D3B`), **Dark Slate** (`#0F172A`), and **Emerald Green** (`#10B981`) palette.
   - Custom top app bar with the Reign "R" badge, interactive cart badge, and wishlist counter.
   - Material 3 `NavigationBar` with active route indicator pills.

2. **Home Screen**:
   - High-impact promo banner with seasonal sales and flagship hardware highlights.
   - Department filter pills: Computing, Audio & Sound, Smart Home, Mali Mali, Accessories.
   - Quick device repair banner linking directly to technician diagnostics.
   - Two-column product grid with high-resolution imagery, ratings, discount badges, and one-tap "Add to Cart" FABs.

3. **Shop & Catalog Screen**:
   - Real-time search query matching across product names, categories, and descriptions.
   - Sort toggles: Default, Price (Low to High), Price (High to Low), and Top Rated.
   - Empty state illustration with fallback suggestions.

4. **Product Details Screen**:
   - Multi-angle product imagery with stock availability indicators.
   - Verified customer reviews & rating counts.
   - Full technical specifications table (Processor, RAM, Display, Battery, Warranty).
   - Sticky bottom purchase bar with interactive quantity counter `[- 1 +]` and instant cart synchronization.

5. **Device Repairs & Diagnostics Lab**:
   - Live ticket tracker: enter ticket ID (e.g. `REP-102`) to track hardware progress in real-time.
   - Visual 4-step stepper: **Diagnostic & Assessment** ➔ **In Repair** ➔ **Ready for Pickup** ➔ **Completed**.
   - Integrated booking form: register new repair tickets directly from the mobile app.

6. **Shopping Cart & Checkout**:
   - Live cart calculation (Subtotal, 10% coupon promo code `REIGN10`, and Free Delivery on orders over $100).
   - Steppers to increment, decrement, or remove items.
   - Payment method selection: **M-Pesa Mobile Money**, **Credit/Debit Card**, and **Cash on Delivery**.
   - Instant order confirmation dialog with unique Order ID (`#ORD-XXXX`).

7. **User Profile & Admin Portal Link**:
   - User profile stats (Orders, Repairs, Loyalty Points, Saved Wishlist).
   - Direct shortcut to open the **Reign Admin Web Portal & POS Register**.

---

## 🛠️ Project Structure

```
ReignAndroidApp/
├── build.gradle.kts                # Root project Gradle configuration
├── settings.gradle.kts             # Settings and module registry
├── gradle.properties               # AndroidX & JVM allocation
├── gradle/wrapper/                 # Gradle 8.4 wrapper configuration
└── app/
    ├── build.gradle.kts            # App dependencies (Compose, Material 3, Navigation, Coil)
    ├── proguard-rules.pro          # ProGuard rules
    └── src/main/
        ├── AndroidManifest.xml     # App permissions, theme & launcher activity
        ├── res/
        │   ├── values/             # strings.xml, colors.xml, themes.xml
        │   ├── drawable/           # ic_reign_logo.xml (custom vector badge)
        │   └── mipmap-anydpi-v26/  # Adaptive launcher icons
        └── java/com/reign/electronics/
            ├── MainActivity.kt     # App entry point, Scaffold & Navigation Host
            ├── data/
            │   ├── model/          # Product, Category, CartItem, RepairTicket, User
            │   └── repository/     # ProductRepository, RepairRepository
            └── ui/
                ├── components/     # ReignTopBar, ProductCard, CategoryChip, RepairProgressCard
                ├── navigation/     # Screen routes, ReignBottomNav
                ├── screens/        # HomeScreen, CatalogScreen, ProductDetailScreen, RepairsScreen, CartScreen, ProfileScreen
                ├── theme/          # Color.kt, Type.kt, Theme.kt (Reign Theme)
                └── viewmodel/      # MainViewModel (StateFlow for Cart, Wishlist, Catalog, Repairs)
```

---

## 🚀 How to Run in Android Studio

1. Open **Android Studio** (Hedgehog, Iguana, Koala, or Ladybug).
2. Click **File** ➔ **Open...** and select the folder:
   ```
   c:\Users\HP\Desktop\EstateAgency\ReignAndroidApp
   ```
3. Allow Gradle to sync dependencies automatically.
4. Select an Android Emulator (API 24 to 34) or connect a physical Android device via USB/Wireless Debugging.
5. Click **Run 'app'** (`Shift + F10`) or press the green Play button.
