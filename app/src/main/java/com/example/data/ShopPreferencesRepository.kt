package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.ShopSettings
import com.example.model.StoreThemePreset
import com.example.util.PinSecurity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.shopDataStore: DataStore<Preferences> by preferencesDataStore(name = "toptapshop_settings")

class ShopPreferencesRepository(private val context: Context) {

    private object Keys {
        val STORE_NAME = stringPreferencesKey("store_name")
        val WELCOME_MESSAGE = stringPreferencesKey("welcome_message")
        val RECEIPT_MESSAGE = stringPreferencesKey("receipt_message")
        val THEME_PRESET = stringPreferencesKey("theme_preset")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val SPEECH_ENABLED = booleanPreferencesKey("speech_enabled")
        val GROUP_DUPLICATES = booleanPreferencesKey("group_duplicates")
        val SHOW_ITEM_PRICES = booleanPreferencesKey("show_item_prices")
        val SHOW_RUNNING_TOTAL = booleanPreferencesKey("show_running_total")
        val SHOW_CATEGORY_ICONS = booleanPreferencesKey("show_category_icons")
        val SHOW_BASKET_COUNT = booleanPreferencesKey("show_basket_count")
        val DEFAULT_PIN_ACTIVE = booleanPreferencesKey("default_pin_active")
        val ADMIN_PIN_HASH = stringPreferencesKey("admin_pin_hash")
        val ADMIN_PIN_SALT = stringPreferencesKey("admin_pin_salt")
    }

    val settingsFlow: Flow<ShopSettings> = context.shopDataStore.data.map { prefs ->
        val salt = prefs[Keys.ADMIN_PIN_SALT] ?: ""
        val hash = prefs[Keys.ADMIN_PIN_HASH] ?: ""
        val hasCustomPin = salt.isNotBlank() && hash.isNotBlank()
        ShopSettings(
            storeName = prefs[Keys.STORE_NAME]?.takeIf { it.isNotBlank() } ?: "TopTapShop",
            welcomeMessage = prefs[Keys.WELCOME_MESSAGE] ?: "Tap an item tag to start scanning!",
            receiptMessage = prefs[Keys.RECEIPT_MESSAGE] ?: "Great shopping! Thanks for visiting!",
            themePreset = StoreThemePreset.fromKey(prefs[Keys.THEME_PRESET] ?: StoreThemePreset.EMERALD.key),
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            speechEnabled = prefs[Keys.SPEECH_ENABLED] ?: true,
            groupDuplicates = prefs[Keys.GROUP_DUPLICATES] ?: true,
            showItemPrices = prefs[Keys.SHOW_ITEM_PRICES] ?: true,
            showRunningTotal = prefs[Keys.SHOW_RUNNING_TOTAL] ?: true,
            showCategoryIcons = prefs[Keys.SHOW_CATEGORY_ICONS] ?: true,
            showBasketItemCount = prefs[Keys.SHOW_BASKET_COUNT] ?: true,
            isDefaultPinActive = if (hasCustomPin) (prefs[Keys.DEFAULT_PIN_ACTIVE] ?: false) else true,
            adminPinHash = hash,
            adminPinSalt = salt
        )
    }

    suspend fun ensureDefaultPinInitialized() {
        context.shopDataStore.edit { prefs ->
            if (prefs[Keys.ADMIN_PIN_HASH].isNullOrBlank() || prefs[Keys.ADMIN_PIN_SALT].isNullOrBlank()) {
                val salt = PinSecurity.generateSalt()
                val hash = PinSecurity.hashPin(PinSecurity.DEFAULT_PIN, salt)
                prefs[Keys.ADMIN_PIN_SALT] = salt
                prefs[Keys.ADMIN_PIN_HASH] = hash
                prefs[Keys.DEFAULT_PIN_ACTIVE] = true
            }
        }
    }

    suspend fun updateSettings(transform: (ShopSettings) -> ShopSettings) {
        context.shopDataStore.edit { prefs ->
            val current = ShopSettings(
                storeName = prefs[Keys.STORE_NAME]?.takeIf { it.isNotBlank() } ?: "TopTapShop",
                welcomeMessage = prefs[Keys.WELCOME_MESSAGE] ?: "Tap an item tag to start scanning!",
                receiptMessage = prefs[Keys.RECEIPT_MESSAGE] ?: "Great shopping! Thanks for visiting!",
                themePreset = StoreThemePreset.fromKey(prefs[Keys.THEME_PRESET] ?: StoreThemePreset.EMERALD.key),
                soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
                hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
                speechEnabled = prefs[Keys.SPEECH_ENABLED] ?: true,
                groupDuplicates = prefs[Keys.GROUP_DUPLICATES] ?: true,
                showItemPrices = prefs[Keys.SHOW_ITEM_PRICES] ?: true,
                showRunningTotal = prefs[Keys.SHOW_RUNNING_TOTAL] ?: true,
                showCategoryIcons = prefs[Keys.SHOW_CATEGORY_ICONS] ?: true,
                showBasketItemCount = prefs[Keys.SHOW_BASKET_COUNT] ?: true,
                isDefaultPinActive = prefs[Keys.DEFAULT_PIN_ACTIVE] ?: true,
                adminPinHash = prefs[Keys.ADMIN_PIN_HASH] ?: "",
                adminPinSalt = prefs[Keys.ADMIN_PIN_SALT] ?: ""
            )
            val updated = transform(current)
            prefs[Keys.STORE_NAME] = updated.storeName.ifBlank { "TopTapShop" }
            prefs[Keys.WELCOME_MESSAGE] = updated.welcomeMessage
            prefs[Keys.RECEIPT_MESSAGE] = updated.receiptMessage
            prefs[Keys.THEME_PRESET] = updated.themePreset.key
            prefs[Keys.SOUND_ENABLED] = updated.soundEnabled
            prefs[Keys.HAPTICS_ENABLED] = updated.hapticsEnabled
            prefs[Keys.SPEECH_ENABLED] = updated.speechEnabled
            prefs[Keys.GROUP_DUPLICATES] = updated.groupDuplicates
            prefs[Keys.SHOW_ITEM_PRICES] = updated.showItemPrices
            prefs[Keys.SHOW_RUNNING_TOTAL] = updated.showRunningTotal
            prefs[Keys.SHOW_CATEGORY_ICONS] = updated.showCategoryIcons
            prefs[Keys.SHOW_BASKET_COUNT] = updated.showBasketItemCount
        }
    }

    suspend fun updateAdminPin(newPin: String) {
        val salt = PinSecurity.generateSalt()
        val hash = PinSecurity.hashPin(newPin, salt)
        context.shopDataStore.edit { prefs ->
            prefs[Keys.ADMIN_PIN_SALT] = salt
            prefs[Keys.ADMIN_PIN_HASH] = hash
            prefs[Keys.DEFAULT_PIN_ACTIVE] = (newPin == PinSecurity.DEFAULT_PIN)
        }
    }

    suspend fun resetCustomizationToDefaults() {
        context.shopDataStore.edit { prefs ->
            prefs[Keys.STORE_NAME] = "TopTapShop"
            prefs[Keys.WELCOME_MESSAGE] = "Tap an item tag to start scanning!"
            prefs[Keys.RECEIPT_MESSAGE] = "Great shopping! Thanks for visiting!"
            prefs[Keys.THEME_PRESET] = StoreThemePreset.EMERALD.key
            prefs[Keys.SOUND_ENABLED] = true
            prefs[Keys.HAPTICS_ENABLED] = true
            prefs[Keys.SPEECH_ENABLED] = true
            prefs[Keys.GROUP_DUPLICATES] = true
            prefs[Keys.SHOW_ITEM_PRICES] = true
            prefs[Keys.SHOW_RUNNING_TOTAL] = true
            prefs[Keys.SHOW_CATEGORY_ICONS] = true
            prefs[Keys.SHOW_BASKET_COUNT] = true
        }
    }
}
