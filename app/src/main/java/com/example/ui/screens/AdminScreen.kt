package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AdminTab
import com.example.model.AdminWriteStatus
import com.example.model.NfcHardwareStatus
import com.example.model.NfcProduct
import com.example.model.ProductCategory
import com.example.model.ReceiptSummary
import com.example.model.ShopSettings
import com.example.model.TagInspectResult
import com.example.ui.components.NfcStatusBanner
import com.example.ui.components.PulsingNfcBadge
import com.example.ui.theme.ShopTheme

@Composable
fun AdminScreen(
    selectedTab: AdminTab,
    settings: ShopSettings,
    nfcStatus: NfcHardwareStatus,
    productTemplates: List<NfcProduct>,
    receiptHistory: List<ReceiptSummary>,
    writeStatus: AdminWriteStatus?,
    inspectResult: TagInspectResult,
    onSelectTab: (AdminTab) -> Unit,
    onExitToCheckout: () -> Unit,
    onOpenNfcSettings: () -> Unit,
    onArmWriteProduct: (String, Long, ProductCategory, String?) -> Unit,
    onSaveTemplateOnly: (String, Long, ProductCategory, String?) -> Unit,
    onDeleteTemplate: (String) -> Unit,
    onArmWriteCard: (Long, String) -> Unit,
    onArmInspectTag: () -> Unit,
    onCancelPendingWrite: () -> Unit,
    onUpdateSettings: ((ShopSettings) -> ShopSettings) -> Unit,
    onChangeAdminPin: (String, (Boolean, String) -> Unit) -> Unit,
    onResetDefaults: () -> Unit,
    onClearHistory: () -> Unit
) {
    BackHandler(onBack = onExitToCheckout)

    val tabIcons = mapOf(
        AdminTab.PRODUCTS to Icons.Rounded.Inventory2,
        AdminTab.CARD to Icons.Rounded.CreditCard,
        AdminTab.CUSTOMIZE to Icons.Rounded.Tune,
        AdminTab.HISTORY to Icons.Rounded.History
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 720.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.primary,
                    tonalElevation = 4.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onExitToCheckout,
                            modifier = Modifier.testTag("admin_exit_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back to Checkout",
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Parent Admin Studio",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Text(
                                text = settings.storeName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                            )
                        }
                        TextButton(onClick = onExitToCheckout) {
                            Text(
                                text = "Shop Mode",
                                color = MaterialTheme.colorScheme.onPrimary,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        AdminTab.entries.forEach { tab ->
                            NavigationBarItem(
                                selected = selectedTab == tab,
                                onClick = { onSelectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = tabIcons.getValue(tab),
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("admin_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail {
                        AdminTab.entries.forEach { tab ->
                            NavigationRailItem(
                                selected = selectedTab == tab,
                                onClick = { onSelectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = tabIcons.getValue(tab),
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) }
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    NfcStatusBanner(
                        status = nfcStatus,
                        onOpenNfcSettings = onOpenNfcSettings,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                    AnimatedVisibility(visible = writeStatus != null) {
                        if (writeStatus != null) {
                            val bg = when {
                                writeStatus.isWaiting -> MaterialTheme.colorScheme.primaryContainer
                                writeStatus.isSuccess -> ShopTheme.extras.successContainer
                                else -> MaterialTheme.colorScheme.errorContainer
                            }
                            val fg = when {
                                writeStatus.isWaiting -> MaterialTheme.colorScheme.onPrimaryContainer
                                writeStatus.isSuccess -> ShopTheme.extras.success
                                else -> MaterialTheme.colorScheme.onErrorContainer
                            }
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = bg,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    if (writeStatus.isWaiting) {
                                        PulsingNfcBadge(
                                            tint = MaterialTheme.colorScheme.primary,
                                            label = "Ready",
                                            iconSize = 18.dp
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                    } else {
                                        Icon(
                                            imageVector = if (writeStatus.isSuccess) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                                            contentDescription = null,
                                            tint = fg,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                    }
                                    Text(
                                        text = writeStatus.message,
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                        color = fg,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(onClick = onCancelPendingWrite) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Cancel",
                                            tint = fg,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        when (selectedTab) {
                            AdminTab.PRODUCTS -> AdminProductsTab(
                                templates = productTemplates,
                                onArmWriteProduct = onArmWriteProduct,
                                onSaveTemplateOnly = onSaveTemplateOnly,
                                onDeleteTemplate = onDeleteTemplate
                            )
                            AdminTab.CARD -> AdminDebitCardTab(
                                inspectResult = inspectResult,
                                onArmWriteCard = onArmWriteCard,
                                onArmInspectTag = onArmInspectTag
                            )
                            AdminTab.CUSTOMIZE -> AdminCustomizeTab(
                                settings = settings,
                                onUpdateSettings = onUpdateSettings,
                                onChangeAdminPin = onChangeAdminPin,
                                onResetDefaults = onResetDefaults
                            )
                            AdminTab.HISTORY -> AdminHistoryTab(
                                receipts = receiptHistory,
                                onClearHistory = onClearHistory
                            )
                        }
                    }
                }
            }
        }
    }
}
