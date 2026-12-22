package com.example.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BakeryDining
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Cookie
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Egg
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Toys
import androidx.compose.ui.graphics.vector.ImageVector

enum class StoreThemePreset(val key: String, val label: String) {
    EMERALD("emerald", "Classic Emerald"),
    BERRY("berry", "Berry Market"),
    CITRUS("citrus", "Sunny Citrus"),
    OCEAN("ocean", "Ocean Grocer");

    companion object {
        fun fromKey(key: String): StoreThemePreset =
            entries.firstOrNull { it.key == key } ?: EMERALD
    }
}

enum class ProductCategory(
    val key: String,
    val label: String,
    val icon: ImageVector
) {
    PRODUCE("produce", "Fruit & Veg", Icons.Rounded.Eco),
    BAKERY("bakery", "Bakery", Icons.Rounded.BakeryDining),
    DAIRY("dairy", "Dairy", Icons.Rounded.Egg),
    SNACKS("snacks", "Snacks", Icons.Rounded.Cookie),
    DRINKS("drinks", "Drinks", Icons.Rounded.LocalCafe),
    TOYS("toys", "Toys", Icons.Rounded.Toys),
    HOME("home", "Home", Icons.Rounded.CleaningServices),
    GENERAL("general", "Other", Icons.Rounded.ShoppingBag);

    companion object {
        fun fromKey(key: String): ProductCategory =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: GENERAL
    }
}

data class NfcProduct(
    val id: String,
    val title: String,
    val priceMinor: Long,
    val category: ProductCategory = ProductCategory.GENERAL
)

data class NfcCard(
    val id: String,
    val balanceMinor: Long,
    val cardholderName: String = ""
)

data class CartItem(
    val lineId: String,
    val product: NfcProduct,
    val quantity: Int = 1
) {
    val lineTotalMinor: Long get() = product.priceMinor * quantity
}

data class ReceiptSummary(
    val id: Long = 0L,
    val timestampMillis: Long,
    val storeName: String,
    val items: List<ReceiptLineSnapshot>,
    val totalMinor: Long,
    val previousBalanceMinor: Long,
    val newBalanceMinor: Long,
    val cardholderName: String
)

data class ReceiptLineSnapshot(
    val title: String,
    val unitPriceMinor: Long,
    val quantity: Int,
    val categoryKey: String
)

data class ShopSettings(
    val storeName: String = "TopTapShop",
    val welcomeMessage: String = "Tap an item tag to start scanning!",
    val receiptMessage: String = "Great shopping! Thanks for visiting!",
    val themePreset: StoreThemePreset = StoreThemePreset.EMERALD,
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val speechEnabled: Boolean = true,
    val groupDuplicates: Boolean = true,
    val showItemPrices: Boolean = true,
    val showRunningTotal: Boolean = true,
    val showCategoryIcons: Boolean = true,
    val showBasketItemCount: Boolean = true,
    val isDefaultPinActive: Boolean = true,
    val adminPinHash: String = "",
    val adminPinSalt: String = ""
)

sealed interface NfcHardwareStatus {
    data object Ready : NfcHardwareStatus
    data object Disabled : NfcHardwareStatus
    data object Unavailable : NfcHardwareStatus
}

sealed interface NfcOperationMode {
    data object Shopping : NfcOperationMode
    data class ConfirmRemove(val item: CartItem) : NfcOperationMode
    data object AwaitingPayment : NfcOperationMode
    data class RetryCardWrite(
        val cardId: String,
        val cardholderName: String,
        val previousBalanceMinor: Long,
        val newBalanceMinor: Long,
        val totalMinor: Long
    ) : NfcOperationMode
    data class WriteProduct(val product: NfcProduct) : NfcOperationMode
    data class WriteCard(val balanceMinor: Long, val cardholderName: String) : NfcOperationMode
    data object InspectTag : NfcOperationMode
}

enum class AdminTab(val label: String) {
    PRODUCTS("Products"),
    CARD("Debit Card"),
    CUSTOMIZE("Customize"),
    HISTORY("History")
}

sealed interface ActiveScreen {
    data object Checkout : ActiveScreen
    data class Admin(val tab: AdminTab = AdminTab.PRODUCTS) : ActiveScreen
}

sealed interface CheckoutModal {
    data object None : CheckoutModal
    data class ConfirmRemove(val item: CartItem, val errorMessage: String? = null) : CheckoutModal
    data class Payment(
        val totalMinor: Long,
        val retryWrite: Boolean = false,
        val statusMessage: String? = null,
        val pendingNewBalanceMinor: Long? = null
    ) : CheckoutModal
    data class Declined(
        val cardBalanceMinor: Long,
        val totalMinor: Long,
        val cardholderName: String
    ) : CheckoutModal
    data class Receipt(val receipt: ReceiptSummary) : CheckoutModal
    data class PinUnlock(val errorMessage: String? = null) : CheckoutModal
}

data class FeedbackBanner(
    val message: String,
    val isError: Boolean = false,
    val id: Long = System.nanoTime()
)

sealed interface TagInspectResult {
    data object Idle : TagInspectResult
    data class ProductTag(val product: NfcProduct, val techSummary: String, val capacityBytes: Int) : TagInspectResult
    data class CardTag(val card: NfcCard, val techSummary: String, val capacityBytes: Int) : TagInspectResult
    data class EmptyOrUnknown(val message: String, val techSummary: String, val capacityBytes: Int) : TagInspectResult
}

data class AdminWriteStatus(
    val message: String,
    val isSuccess: Boolean,
    val isWaiting: Boolean = false,
    val id: Long = System.nanoTime()
)
