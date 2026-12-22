package com.example.data

import com.example.model.NfcProduct
import com.example.model.ProductCategory
import com.example.model.ReceiptLineSnapshot
import com.example.model.ReceiptSummary
import com.example.model.ShopSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

class ShopRepository(
    private val dao: TopTapDao,
    private val prefs: ShopPreferencesRepository
) {
    val settings: Flow<ShopSettings> = prefs.settingsFlow

    val productTemplates: Flow<List<NfcProduct>> = dao.observeProductTemplates().map { list ->
        list.map { entity ->
            NfcProduct(
                id = entity.id,
                title = entity.title,
                priceMinor = entity.priceMinor,
                category = ProductCategory.fromKey(entity.categoryKey)
            )
        }
    }

    val receiptHistory: Flow<List<ReceiptSummary>> = dao.observeReceipts().map { list ->
        list.map { entity ->
            ReceiptSummary(
                id = entity.id,
                timestampMillis = entity.timestampMillis,
                storeName = entity.storeName,
                items = decodeLines(entity.itemsJson),
                totalMinor = entity.totalMinor,
                previousBalanceMinor = entity.previousBalanceMinor,
                newBalanceMinor = entity.newBalanceMinor,
                cardholderName = entity.cardholderName
            )
        }
    }

    suspend fun ensureDefaultPin() = prefs.ensureDefaultPinInitialized()

    suspend fun updateSettings(transform: (ShopSettings) -> ShopSettings) = prefs.updateSettings(transform)

    suspend fun updateAdminPin(newPin: String) = prefs.updateAdminPin(newPin)

    suspend fun resetCustomization() = prefs.resetCustomizationToDefaults()

    suspend fun saveProductTemplate(product: NfcProduct) {
        dao.upsertProductTemplate(
            ProductTemplateEntity(
                id = product.id,
                title = product.title.trim(),
                priceMinor = product.priceMinor,
                categoryKey = product.category.key,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteProductTemplate(id: String) {
        dao.deleteProductTemplate(id)
    }

    suspend fun logReceipt(receipt: ReceiptSummary): Long {
        return dao.insertReceipt(
            ReceiptHistoryEntity(
                timestampMillis = receipt.timestampMillis,
                storeName = receipt.storeName,
                itemsJson = encodeLines(receipt.items),
                totalMinor = receipt.totalMinor,
                previousBalanceMinor = receipt.previousBalanceMinor,
                newBalanceMinor = receipt.newBalanceMinor,
                cardholderName = receipt.cardholderName
            )
        )
    }

    suspend fun clearReceiptHistory() = dao.clearReceipts()

    private fun encodeLines(lines: List<ReceiptLineSnapshot>): String {
        val array = JSONArray()
        for (line in lines) {
            array.put(
                JSONObject().apply {
                    put("t", line.title)
                    put("p", line.unitPriceMinor)
                    put("q", line.quantity)
                    put("c", line.categoryKey)
                }
            )
        }
        return array.toString()
    }

    private fun decodeLines(raw: String): List<ReceiptLineSnapshot> {
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    add(
                        ReceiptLineSnapshot(
                            title = obj.optString("t"),
                            unitPriceMinor = obj.optLong("p"),
                            quantity = obj.optInt("q", 1),
                            categoryKey = obj.optString("c", ProductCategory.GENERAL.key)
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}
