package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.CartItem
import com.example.model.FeedbackBanner
import com.example.model.NfcHardwareStatus
import com.example.model.ShopSettings
import com.example.ui.components.DashedReceiptDivider
import com.example.ui.components.LcdTotalPanel
import com.example.ui.components.NfcStatusBanner
import com.example.ui.components.PulsingNfcBadge
import com.example.ui.components.StoreLogoBadge
import com.example.ui.theme.LcdMonoFontFamily
import com.example.ui.theme.ShopTheme
import com.example.util.CurrencyFormatter

@Composable
fun CheckoutScreen(
    settings: ShopSettings,
    nfcStatus: NfcHardwareStatus,
    cartItems: List<CartItem>,
    lastAddedLineId: String?,
    feedbackBanner: FeedbackBanner?,
    onLongPressLogo: () -> Unit,
    onRemoveItemClick: (CartItem) -> Unit,
    onPayNowClick: () -> Unit,
    onDismissBanner: () -> Unit,
    onOpenNfcSettings: () -> Unit
) {
    val totalMinor = cartItems.sumOf { it.lineTotalMinor }
    val itemCount = cartItems.sumOf { it.quantity }
    val nfcReady = nfcStatus is NfcHardwareStatus.Ready

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val isTabletExpanded = maxWidth >= 720.dp

            Column(modifier = Modifier.fillMaxSize()) {
                // Classic Supermarket Header Bar
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.primary,
                    shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp),
                    tonalElevation = 4.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        StoreLogoBadge(
                            storeName = settings.storeName,
                            onLongPressAdmin = onLongPressLogo,
                            modifier = Modifier.weight(1f)
                        )
                        if (settings.showBasketItemCount) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.18f)
                            ) {
                                Text(
                                    text = if (itemCount == 1) "1 item" else "$itemCount items",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = LcdMonoFontFamily,
                                        fontSize = 13.sp
                                    ),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }

                if (isTabletExpanded) {
                    // Authentic Two-Pane Supermarket Self-Checkout Kiosk
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .navigationBarsPadding()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1.2f)
                                .fillMaxHeight()
                        ) {
                            NfcStatusBanner(
                                status = nfcStatus,
                                onOpenNfcSettings = onOpenNfcSettings,
                                modifier = Modifier.padding(bottom = 12.dp)
                            )
                            FeedbackToastStrip(
                                banner = feedbackBanner,
                                onDismiss = onDismissBanner,
                                modifier = Modifier.padding(bottom = 10.dp)
                            )
                            CartListContent(
                                cartItems = cartItems,
                                settings = settings,
                                lastAddedLineId = lastAddedLineId,
                                nfcReady = nfcReady,
                                onRemoveItemClick = onRemoveItemClick,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // Right Kiosk Control Tower
                        Surface(
                            modifier = Modifier
                                .weight(0.85f)
                                .fillMaxHeight(),
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 2.dp
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(22.dp),
                                verticalArrangement = Arrangement.SpaceBetween,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                if (settings.showRunningTotal) {
                                    LcdTotalPanel(
                                        totalMinor = totalMinor,
                                        itemCount = itemCount,
                                        showItemCount = settings.showBasketItemCount,
                                        nfcReady = nfcReady,
                                        compact = false
                                    )
                                } else {
                                    Spacer(modifier = Modifier.height(8.dp))
                                }

                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(vertical = 16.dp)
                                ) {
                                    PulsingNfcBadge(
                                        tint = MaterialTheme.colorScheme.primary,
                                        label = if (nfcReady) "Tap product tag to scan" else "NFC required to scan",
                                        pulseActive = nfcReady,
                                        iconSize = 26.dp
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = settings.welcomeMessage,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                }

                                PayNowButton(
                                    totalMinor = totalMinor,
                                    showTotal = settings.showRunningTotal,
                                    enabled = cartItems.isNotEmpty(),
                                    onClick = onPayNowClick
                                )
                            }
                        }
                    }
                } else {
                    // Phone Compact Stacked Classic Self-Checkout
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Spacer(modifier = Modifier.height(12.dp))
                        NfcStatusBanner(
                            status = nfcStatus,
                            onOpenNfcSettings = onOpenNfcSettings,
                            modifier = Modifier.padding(bottom = 10.dp)
                        )
                        if (settings.showRunningTotal) {
                            LcdTotalPanel(
                                totalMinor = totalMinor,
                                itemCount = itemCount,
                                showItemCount = settings.showBasketItemCount,
                                nfcReady = nfcReady,
                                compact = true
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                        }
                        FeedbackToastStrip(
                            banner = feedbackBanner,
                            onDismiss = onDismissBanner,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                        CartListContent(
                            cartItems = cartItems,
                            settings = settings,
                            lastAddedLineId = lastAddedLineId,
                            nfcReady = nfcReady,
                            onRemoveItemClick = onRemoveItemClick,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Bottom Sticky Pay Now Dock
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                        shadowElevation = 10.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            if (cartItems.isNotEmpty()) {
                                PulsingNfcBadge(
                                    tint = MaterialTheme.colorScheme.primary,
                                    label = if (nfcReady) "Tap another item tag anytime" else "Turn on NFC to scan",
                                    pulseActive = nfcReady,
                                    iconSize = 18.dp
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                            }
                            PayNowButton(
                                totalMinor = totalMinor,
                                showTotal = settings.showRunningTotal,
                                enabled = cartItems.isNotEmpty(),
                                onClick = onPayNowClick
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FeedbackToastStrip(
    banner: FeedbackBanner?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = banner != null,
        enter = fadeIn() + slideInVertically(spring()) { -it / 2 },
        exit = fadeOut(),
        modifier = modifier
    ) {
        if (banner != null) {
            val containerColor = if (banner.isError) {
                MaterialTheme.colorScheme.errorContainer
            } else {
                ShopTheme.extras.successContainer
            }
            val contentColor = if (banner.isError) {
                MaterialTheme.colorScheme.onErrorContainer
            } else {
                ShopTheme.extras.success
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = containerColor,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (banner.isError) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = banner.message,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = contentColor,
                        modifier = Modifier.weight(1f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Dismiss message",
                            tint = contentColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CartListContent(
    cartItems: List<CartItem>,
    settings: ShopSettings,
    lastAddedLineId: String?,
    nfcReady: Boolean,
    onRemoveItemClick: (CartItem) -> Unit,
    modifier: Modifier = Modifier
) {
    if (cartItems.isEmpty()) {
        Box(
            modifier = modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 20.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_empty_basket),
                    contentDescription = "Empty shopping basket ready to scan NFC tags",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth(0.86f)
                        .height(190.dp)
                        .clip(RoundedCornerShape(22.dp))
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Your basket is ready!",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = settings.welcomeMessage,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(16.dp))
                PulsingNfcBadge(
                    tint = MaterialTheme.colorScheme.primary,
                    label = if (nfcReady) "Hold a product tag near your phone" else "Waiting for NFC",
                    pulseActive = nfcReady
                )
            }
        }
    } else {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = ShopTheme.extras.receiptPaper,
            tonalElevation = 1.dp
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "YOUR RECEIPT",
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 1.5.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Tap Remove to scan out",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                DashedReceiptDivider(modifier = Modifier.padding(horizontal = 14.dp))
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(items = cartItems, key = { it.lineId }) { item ->
                        CartReceiptRow(
                            item = item,
                            settings = settings,
                            isHighlighted = item.lineId == lastAddedLineId,
                            onRemoveClick = { onRemoveItemClick(item) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CartReceiptRow(
    item: CartItem,
    settings: ShopSettings,
    isHighlighted: Boolean,
    onRemoveClick: () -> Unit
) {
    val bgColor = if (isHighlighted) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("cart_item_${item.product.id}"),
        shape = RoundedCornerShape(16.dp),
        color = bgColor
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (settings.showCategoryIcons) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = item.product.category.icon,
                        contentDescription = item.product.category.label,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = item.product.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (item.quantity > 1) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primary
                        ) {
                            Text(
                                text = "×${item.quantity}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                if (settings.showItemPrices) {
                    Spacer(modifier = Modifier.height(2.dp))
                    val linePriceText = CurrencyFormatter.formatMinor(item.lineTotalMinor)
                    val subtitle = if (item.quantity > 1) {
                        "$linePriceText  (${CurrencyFormatter.formatMinor(item.product.priceMinor)} each)"
                    } else {
                        linePriceText
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = LcdMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            TextButton(
                onClick = onRemoveClick,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.error
                ),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("remove_item_button_${item.product.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Remove ${item.product.title}",
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Remove",
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}

@Composable
private fun PayNowButton(
    totalMinor: Long,
    showTotal: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val extras = ShopTheme.extras
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .fillMaxWidth()
            .height(62.dp)
            .testTag("pay_now_button"),
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = extras.payCta,
            contentColor = extras.onPayCta,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp, pressedElevation = 1.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.CreditCard,
            contentDescription = null,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = if (enabled && showTotal) {
                "Pay Now · ${CurrencyFormatter.formatMinor(totalMinor)}"
            } else {
                "Pay Now"
            },
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold)
        )
    }
}
