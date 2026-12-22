package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.LockReset
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.model.ReceiptSummary
import com.example.model.ShopSettings
import com.example.model.StoreThemePreset
import com.example.ui.components.DashedReceiptDivider
import com.example.ui.theme.BerryPrimary
import com.example.ui.theme.CitrusPrimary
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.LcdMonoFontFamily
import com.example.ui.theme.OceanPrimary
import com.example.util.CurrencyFormatter
import java.text.DateFormat
import java.util.Date

@Composable
fun AdminCustomizeTab(
    settings: ShopSettings,
    onUpdateSettings: ((ShopSettings) -> ShopSettings) -> Unit,
    onChangeAdminPin: (String, (Boolean, String) -> Unit) -> Unit,
    onResetDefaults: () -> Unit
) {
    var storeNameDraft by remember(settings.storeName) { mutableStateOf(settings.storeName) }
    var welcomeDraft by remember(settings.welcomeMessage) { mutableStateOf(settings.welcomeMessage) }
    var receiptDraft by remember(settings.receiptMessage) { mutableStateOf(settings.receiptMessage) }
    var newPinInput by remember { mutableStateOf("") }
    var pinFeedback by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Store Branding & Copy
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Store Name & Messages",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                OutlinedTextField(
                    value = storeNameDraft,
                    onValueChange = {
                        storeNameDraft = it.take(24)
                        onUpdateSettings { s -> s.copy(storeName = storeNameDraft) }
                    },
                    label = { Text("Store name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_store_name_input")
                )
                OutlinedTextField(
                    value = welcomeDraft,
                    onValueChange = {
                        welcomeDraft = it.take(90)
                        onUpdateSettings { s -> s.copy(welcomeMessage = welcomeDraft) }
                    },
                    label = { Text("Checkout welcome message") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = receiptDraft,
                    onValueChange = {
                        receiptDraft = it.take(90)
                        onUpdateSettings { s -> s.copy(receiptMessage = receiptDraft) }
                    },
                    label = { Text("Receipt thank-you message") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Theme Presets
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = "Checkout Color Theme",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(12.dp))
                val pairs = StoreThemePreset.entries.chunked(2)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    pairs.forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            row.forEach { preset ->
                                val swatch = when (preset) {
                                    StoreThemePreset.EMERALD -> EmeraldPrimary
                                    StoreThemePreset.BERRY -> BerryPrimary
                                    StoreThemePreset.CITRUS -> CitrusPrimary
                                    StoreThemePreset.OCEAN -> OceanPrimary
                                }
                                val selected = settings.themePreset == preset
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(60.dp)
                                        .border(
                                            width = if (selected) 2.5.dp else 1.dp,
                                            color = if (selected) swatch else MaterialTheme.colorScheme.outlineVariant,
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            onUpdateSettings { s -> s.copy(themePreset = preset) }
                                        }
                                        .testTag("theme_preset_${preset.key}"),
                                    color = if (selected) swatch.copy(alpha = 0.1f) else Color.Transparent
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(26.dp)
                                                .clip(CircleShape)
                                                .background(swatch),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (selected) {
                                                Icon(
                                                    imageVector = Icons.Rounded.CheckCircle,
                                                    contentDescription = "Selected",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = preset.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Sounds, Speech & Display Options
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = "Checkout Experience",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(6.dp))
                SettingToggleRow(
                    title = "Checkout beep sounds",
                    subtitle = "Play register beeps, decline buzz, and paid chime",
                    checked = settings.soundEnabled,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(soundEnabled = v) } }
                )
                SettingToggleRow(
                    title = "Haptic vibration",
                    subtitle = "Gentle tap feel when tags are scanned",
                    checked = settings.hapticsEnabled,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(hapticsEnabled = v) } }
                )
                SettingToggleRow(
                    title = "Spoken voice prompts",
                    subtitle = "Read item names, prices, and payment cues aloud",
                    checked = settings.speechEnabled,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(speechEnabled = v) } }
                )
                SettingToggleRow(
                    title = "Group identical items",
                    subtitle = "Show quantity badges (×2) instead of separate lines",
                    checked = settings.groupDuplicates,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(groupDuplicates = v) } }
                )
                SettingToggleRow(
                    title = "Show running total screen",
                    subtitle = "Display the digital LCD total while scanning",
                    checked = settings.showRunningTotal,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(showRunningTotal = v) } }
                )
                SettingToggleRow(
                    title = "Show individual item prices",
                    subtitle = "Display each product price on the receipt list",
                    checked = settings.showItemPrices,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(showItemPrices = v) } }
                )
                SettingToggleRow(
                    title = "Show category icons",
                    subtitle = "Display friendly icons beside each basket item",
                    checked = settings.showCategoryIcons,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(showCategoryIcons = v) } }
                )
                SettingToggleRow(
                    title = "Show basket item count",
                    subtitle = "Display how many items are currently scanned",
                    checked = settings.showBasketItemCount,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(showBasketItemCount = v) } }
                )
            }
        }

        // Security / PIN
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.LockReset,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Parent Admin PIN",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = newPinInput,
                        onValueChange = {
                            if (it.length <= 8 && it.all(Char::isDigit)) {
                                newPinInput = it
                                pinFeedback = null
                            }
                        },
                        label = { Text("New PIN (4–8 digits)") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("admin_new_pin_input")
                    )
                    Button(
                        onClick = {
                            onChangeAdminPin(newPinInput) { ok, msg ->
                                pinFeedback = ok to msg
                                if (ok) newPinInput = ""
                            }
                        },
                        enabled = newPinInput.length >= 4,
                        modifier = Modifier
                            .height(56.dp)
                            .padding(top = 4.dp)
                            .testTag("admin_save_pin_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Save PIN")
                    }
                }
                if (pinFeedback != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = pinFeedback!!.second,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = if (pinFeedback!!.first) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                    )
                }
            }
        }

        OutlinedButton(
            onClick = onResetDefaults,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(imageVector = Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Reset Shop Customization to Defaults")
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
fun AdminHistoryTab(
    receipts: List<ReceiptSummary>,
    onClearHistory: () -> Unit
) {
    var showConfirmClear by remember { mutableStateOf(false) }

    if (showConfirmClear) {
        AlertDialog(
            onDismissRequest = { showConfirmClear = false },
            title = { Text("Clear receipt history?") },
            text = { Text("This deletes saved practice receipts from this device. NFC tags are not affected.") },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmClear = false
                        onClearHistory()
                    }
                ) { Text("Clear") }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmClear = false }) { Text("Cancel") }
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Practice Shops (${receipts.size})",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                if (receipts.isNotEmpty()) {
                    TextButton(onClick = { showConfirmClear = true }) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteSweep,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Clear")
                    }
                }
            }
        }

        if (receipts.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ReceiptLong,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(38.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "No completed shops yet",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Completed checkouts will appear here with the total spent and card balance change.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(items = receipts, key = { it.id }) { receipt ->
                val formattedDate = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
                    .format(Date(receipt.timestampMillis))
                val totalUnits = receipt.items.sumOf { it.quantity }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = formattedDate,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = if (receipt.cardholderName.isNotBlank()) {
                                        "${receipt.cardholderName} · $totalUnits items"
                                    } else {
                                        "$totalUnits items"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = CurrencyFormatter.formatMinor(receipt.totalMinor),
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = LcdMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        DashedReceiptDivider()
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Card balance: ",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = CurrencyFormatter.formatMinor(receipt.previousBalanceMinor),
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = LcdMonoFontFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .padding(horizontal = 4.dp)
                                    .size(14.dp)
                            )
                            Text(
                                text = CurrencyFormatter.formatMinor(receipt.newBalanceMinor),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = LcdMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}
