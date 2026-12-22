package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Contactless
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Nfc
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.NfcProduct
import com.example.model.ProductCategory
import com.example.model.TagInspectResult
import com.example.ui.theme.LcdMonoFontFamily
import com.example.util.CurrencyFormatter

@Composable
fun AdminProductsTab(
    templates: List<NfcProduct>,
    onArmWriteProduct: (title: String, priceMinor: Long, category: ProductCategory, existingId: String?) -> Unit,
    onSaveTemplateOnly: (title: String, priceMinor: Long, category: ProductCategory, existingId: String?) -> Unit,
    onDeleteTemplate: (String) -> Unit
) {
    var editingId by remember { mutableStateOf<String?>(null) }
    var title by remember { mutableStateOf("") }
    var priceInput by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(ProductCategory.PRODUCE) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val symbol = CurrencyFormatter.currencySymbol()
    val parsedMinor = CurrencyFormatter.parseToMinor(priceInput)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (editingId == null) "Create Product NFC Tag" else "Edit Product Tag",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (editingId != null) {
                            TextButton(
                                onClick = {
                                    editingId = null
                                    title = ""
                                    priceInput = ""
                                    selectedCategory = ProductCategory.PRODUCE
                                    validationError = null
                                }
                            ) {
                                Text("Clear")
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = title,
                        onValueChange = {
                            title = it.take(40)
                            validationError = null
                        },
                        label = { Text("Product title") },
                        placeholder = { Text("e.g., Fresh Apples") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_product_title_input")
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = priceInput,
                        onValueChange = {
                            priceInput = it
                            validationError = null
                        },
                        label = { Text("Price ($symbol)") },
                        prefix = { Text(symbol) },
                        placeholder = {
                            Text(if (CurrencyFormatter.fractionDigits() == 0) "150" else "1.50")
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        supportingText = {
                            if (parsedMinor != null) {
                                Text("Tag price: ${CurrencyFormatter.formatMinor(parsedMinor)}")
                            } else {
                                Text("Uses your device currency (${CurrencyFormatter.currentCurrency().currencyCode})")
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_product_price_input")
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Category icon",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ProductCategory.entries.forEach { category ->
                            FilterChip(
                                selected = selectedCategory == category,
                                onClick = { selectedCategory = category },
                                label = { Text(category.label) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = category.icon,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            )
                        }
                    }
                    if (validationError != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = validationError ?: "",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val minor = CurrencyFormatter.parseToMinor(priceInput)
                                when {
                                    title.isBlank() -> validationError = "Enter a product title."
                                    minor == null -> validationError = "Enter a valid price."
                                    else -> {
                                        onSaveTemplateOnly(title, minor, selectedCategory, editingId)
                                        editingId = null
                                        title = ""
                                        priceInput = ""
                                    }
                                }
                            },
                            modifier = Modifier
                                .weight(0.45f)
                                .height(50.dp)
                                .testTag("admin_save_template_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BookmarkAdd,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Save")
                        }
                        Button(
                            onClick = {
                                val minor = CurrencyFormatter.parseToMinor(priceInput)
                                when {
                                    title.isBlank() -> validationError = "Enter a product title."
                                    minor == null -> validationError = "Enter a valid price."
                                    else -> {
                                        onArmWriteProduct(title, minor, selectedCategory, editingId)
                                    }
                                }
                            },
                            modifier = Modifier
                                .weight(0.55f)
                                .height(50.dp)
                                .testTag("admin_write_product_tag_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Nfc,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Write Tag")
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "Saved Product Tags (${templates.size})",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = 4.dp, start = 4.dp)
            )
        }

        if (templates.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Products you save or write to NFC tags appear here so you can easily edit prices or rewrite replacement tags later.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(items = templates, key = { it.id }) { product ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = product.category.icon,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = product.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = CurrencyFormatter.formatMinor(product.priceMinor),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = LcdMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = {
                                onArmWriteProduct(product.title, product.priceMinor, product.category, product.id)
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Contactless,
                                contentDescription = "Write ${product.title} to NFC tag",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = {
                                editingId = product.id
                                title = product.title
                                priceInput = CurrencyFormatter.formatPlainInput(product.priceMinor)
                                selectedCategory = product.category
                                validationError = null
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Edit ${product.title}",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onDeleteTemplate(product.id) }) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete ${product.title}",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminDebitCardTab(
    inspectResult: TagInspectResult,
    onArmWriteCard: (balanceMinor: Long, cardholderName: String) -> Unit,
    onArmInspectTag: () -> Unit
) {
    var cardholderName by remember { mutableStateOf("") }
    var balanceInput by remember { mutableStateOf(CurrencyFormatter.formatPlainInput(CurrencyFormatter.minorUnitForMajor(10))) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val symbol = CurrencyFormatter.currencySymbol()
    val parsedMinor = CurrencyFormatter.parseToMinor(balanceInput)
    val quickAdds = listOf(1, 5, 10, 20)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.CreditCard,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Program Debit Card Tag",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Each time your child pays, the checkout deducts the total and rewrites the new balance onto this same NFC card tag.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(14.dp))
                OutlinedTextField(
                    value = cardholderName,
                    onValueChange = { cardholderName = it.take(28) },
                    label = { Text("Child's name (optional)") },
                    placeholder = { Text("e.g., Sam") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_card_name_input")
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = balanceInput,
                    onValueChange = {
                        balanceInput = it
                        errorText = null
                    },
                    label = { Text("Card balance ($symbol)") },
                    prefix = { Text(symbol) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    supportingText = {
                        if (parsedMinor != null) {
                            Text("Will write: ${CurrencyFormatter.formatMinor(parsedMinor)}")
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_card_balance_input")
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    quickAdds.forEach { major ->
                        val deltaMinor = CurrencyFormatter.minorUnitForMajor(major)
                        AssistChip(
                            onClick = {
                                val base = CurrencyFormatter.parseToMinor(balanceInput) ?: 0L
                                balanceInput = CurrencyFormatter.formatPlainInput(base + deltaMinor)
                                errorText = null
                            },
                            label = { Text("+${CurrencyFormatter.formatMinor(deltaMinor)}") }
                        )
                    }
                    AssistChip(
                        onClick = {
                            balanceInput = CurrencyFormatter.formatPlainInput(0L)
                            errorText = null
                        },
                        label = { Text("Zero") }
                    )
                }
                if (errorText != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = errorText ?: "",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.error
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = {
                        val minor = CurrencyFormatter.parseToMinor(balanceInput)
                        if (minor == null) {
                            errorText = "Please enter a valid balance."
                        } else {
                            onArmWriteCard(minor, cardholderName)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("admin_write_card_tag_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Nfc,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Write Balance to Card Tag")
                }
            }
        }

        // Tag Inspector Card
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Inspect Any NFC Tag",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    OutlinedButton(
                        onClick = onArmInspectTag,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("admin_inspect_tag_button")
                    ) {
                        Text("Scan")
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                when (inspectResult) {
                    TagInspectResult.Idle -> Text(
                        text = "Tap any product or debit card tag against your phone at any time to check what is stored on it.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    is TagInspectResult.ProductTag -> Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "PRODUCT TAG",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "${inspectResult.product.title} — ${CurrencyFormatter.formatMinor(inspectResult.product.priceMinor)}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Category: ${inspectResult.product.category.label} · ${inspectResult.techSummary} (${inspectResult.capacityBytes} B)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    is TagInspectResult.CardTag -> Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "DEBIT CARD TAG",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            val owner = inspectResult.card.cardholderName.ifBlank { "Unnamed card" }
                            Text(
                                text = "$owner · Balance: ${CurrencyFormatter.formatMinor(inspectResult.card.balanceMinor)}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Card ID: ${inspectResult.card.id} · ${inspectResult.techSummary}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    is TagInspectResult.EmptyOrUnknown -> Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = inspectResult.message,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Tech: ${inspectResult.techSummary} · Capacity: ${inspectResult.capacityBytes} B",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
