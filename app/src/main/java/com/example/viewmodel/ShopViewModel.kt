package com.example.viewmodel

import android.nfc.Tag
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.ShopRepository
import com.example.model.ActiveScreen
import com.example.model.AdminTab
import com.example.model.AdminWriteStatus
import com.example.model.CartItem
import com.example.model.CheckoutModal
import com.example.model.FeedbackBanner
import com.example.model.NfcHardwareStatus
import com.example.model.NfcOperationMode
import com.example.model.NfcProduct
import com.example.model.ProductCategory
import com.example.model.ReceiptLineSnapshot
import com.example.model.ReceiptSummary
import com.example.model.ShopSettings
import com.example.model.TagInspectResult
import com.example.nfc.CardPaymentResult
import com.example.nfc.NfcTagCodec
import com.example.nfc.TagReadResult
import com.example.nfc.TagWriteResult
import com.example.util.CurrencyFormatter
import com.example.util.PinSecurity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

sealed interface AudioCue {
    data class ScanSuccess(val speakText: String) : AudioCue
    data class RemoveSuccess(val speakText: String) : AudioCue
    data class Declined(val speakText: String) : AudioCue
    data class PaymentSuccess(val speakText: String) : AudioCue
    data object WriteSuccess : AudioCue
    data class GentleNudge(val speakText: String? = null) : AudioCue
    data class SpeakOnly(val speakText: String) : AudioCue
}

class ShopViewModel(private val repository: ShopRepository) : ViewModel() {

    val settings: StateFlow<ShopSettings> = repository.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ShopSettings()
    )

    val productTemplates: StateFlow<List<NfcProduct>> = repository.productTemplates.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val receiptHistory: StateFlow<List<ReceiptSummary>> = repository.receiptHistory.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private val _nfcStatus = MutableStateFlow<NfcHardwareStatus>(NfcHardwareStatus.Ready)
    val nfcStatus: StateFlow<NfcHardwareStatus> = _nfcStatus.asStateFlow()

    private val _activeScreen = MutableStateFlow<ActiveScreen>(ActiveScreen.Checkout)
    val activeScreen: StateFlow<ActiveScreen> = _activeScreen.asStateFlow()

    private val _cartItems = MutableStateFlow<List<CartItem>>(emptyList())
    val cartItems: StateFlow<List<CartItem>> = _cartItems.asStateFlow()

    private val _modal = MutableStateFlow<CheckoutModal>(CheckoutModal.None)
    val modal: StateFlow<CheckoutModal> = _modal.asStateFlow()

    private val _feedbackBanner = MutableStateFlow<FeedbackBanner?>(null)
    val feedbackBanner: StateFlow<FeedbackBanner?> = _feedbackBanner.asStateFlow()

    private val _nfcMode = MutableStateFlow<NfcOperationMode>(NfcOperationMode.Shopping)
    val nfcMode: StateFlow<NfcOperationMode> = _nfcMode.asStateFlow()

    private val _lastAddedLineId = MutableStateFlow<String?>(null)
    val lastAddedLineId: StateFlow<String?> = _lastAddedLineId.asStateFlow()

    private val _adminWriteStatus = MutableStateFlow<AdminWriteStatus?>(null)
    val adminWriteStatus: StateFlow<AdminWriteStatus?> = _adminWriteStatus.asStateFlow()

    private val _inspectResult = MutableStateFlow<TagInspectResult>(TagInspectResult.Idle)
    val inspectResult: StateFlow<TagInspectResult> = _inspectResult.asStateFlow()

    private val _audioCues = MutableSharedFlow<AudioCue>(extraBufferCapacity = 16)
    val audioCues = _audioCues.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.ensureDefaultPin()
        }
    }

    fun updateNfcStatus(status: NfcHardwareStatus) {
        _nfcStatus.value = status
    }

    fun cartTotalMinor(): Long = _cartItems.value.sumOf { it.lineTotalMinor }

    fun cartItemCount(): Int = _cartItems.value.sumOf { it.quantity }

    fun dismissBanner() {
        _feedbackBanner.value = null
    }

    private fun showBanner(message: String, isError: Boolean = false) {
        _feedbackBanner.value = FeedbackBanner(message = message, isError = isError)
    }

    // --- Checkout Actions ---

    fun requestRemoveItem(item: CartItem) {
        _modal.value = CheckoutModal.ConfirmRemove(item = item, errorMessage = null)
        _nfcMode.value = NfcOperationMode.ConfirmRemove(item = item)
        _audioCues.tryEmit(AudioCue.SpeakOnly("Scan ${item.product.title} to remove it"))
    }

    fun cancelModalAndReturnToShopping() {
        _modal.value = CheckoutModal.None
        if (_activeScreen.value is ActiveScreen.Checkout) {
            _nfcMode.value = NfcOperationMode.Shopping
        }
    }

    fun startPayment() {
        val total = cartTotalMinor()
        if (_cartItems.value.isEmpty()) return
        _modal.value = CheckoutModal.Payment(totalMinor = total)
        _nfcMode.value = NfcOperationMode.AwaitingPayment
        val formattedTotal = CurrencyFormatter.spokenPrice(total)
        _audioCues.tryEmit(AudioCue.SpeakOnly("Total is $formattedTotal. Please tap your card to pay."))
    }

    fun returnToCartAfterDecline() {
        _modal.value = CheckoutModal.None
        _nfcMode.value = NfcOperationMode.Shopping
        showBanner("Try removing an item and tapping Pay Now again!", isError = false)
    }

    fun startNewShop() {
        _cartItems.value = emptyList()
        _lastAddedLineId.value = null
        _modal.value = CheckoutModal.None
        _nfcMode.value = NfcOperationMode.Shopping
        _feedbackBanner.value = null
    }

    // --- Admin Unlock & Navigation ---

    fun openPinUnlock() {
        _modal.value = CheckoutModal.PinUnlock(errorMessage = null)
    }

    fun submitAdminPin(enteredPin: String) {
        val currentSettings = settings.value
        val isValid = if (currentSettings.adminPinHash.isBlank() || currentSettings.adminPinSalt.isBlank()) {
            enteredPin == PinSecurity.DEFAULT_PIN
        } else {
            PinSecurity.verifyPin(enteredPin, currentSettings.adminPinHash, currentSettings.adminPinSalt)
        }
        if (isValid) {
            _modal.value = CheckoutModal.None
            _adminWriteStatus.value = null
            _inspectResult.value = TagInspectResult.Idle
            _activeScreen.value = ActiveScreen.Admin(AdminTab.PRODUCTS)
            _nfcMode.value = NfcOperationMode.InspectTag
        } else {
            _modal.value = CheckoutModal.PinUnlock(errorMessage = "Incorrect PIN. Please try again.")
            _audioCues.tryEmit(AudioCue.GentleNudge(null))
        }
    }

    fun selectAdminTab(tab: AdminTab) {
        _activeScreen.value = ActiveScreen.Admin(tab)
        _adminWriteStatus.value = null
        if (tab == AdminTab.CARD || tab == AdminTab.PRODUCTS) {
            _nfcMode.value = NfcOperationMode.InspectTag
        } else {
            _nfcMode.value = NfcOperationMode.InspectTag
        }
    }

    fun exitAdminToCheckout() {
        _activeScreen.value = ActiveScreen.Checkout
        _adminWriteStatus.value = null
        _modal.value = CheckoutModal.None
        _nfcMode.value = NfcOperationMode.Shopping
    }

    // --- Admin NFC Write & Template Management ---

    fun armWriteProduct(title: String, priceMinor: Long, category: ProductCategory, existingId: String? = null) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) {
            _adminWriteStatus.value = AdminWriteStatus("Please enter a product title first.", isSuccess = false)
            return
        }
        val product = NfcProduct(
            id = existingId ?: UUID.randomUUID().toString().take(12),
            title = cleanTitle,
            priceMinor = priceMinor,
            category = category
        )
        _nfcMode.value = NfcOperationMode.WriteProduct(product)
        _adminWriteStatus.value = AdminWriteStatus(
            message = "Hold a product NFC tag to your phone to write \"${product.title}\" (${CurrencyFormatter.formatMinor(product.priceMinor)})…",
            isSuccess = false,
            isWaiting = true
        )
    }

    fun armWriteCard(balanceMinor: Long, cardholderName: String) {
        val cleanName = cardholderName.trim()
        _nfcMode.value = NfcOperationMode.WriteCard(balanceMinor = balanceMinor, cardholderName = cleanName)
        _adminWriteStatus.value = AdminWriteStatus(
            message = "Hold the child's debit card NFC tag to write ${CurrencyFormatter.formatMinor(balanceMinor)}…",
            isSuccess = false,
            isWaiting = true
        )
    }

    fun armInspectTag() {
        _nfcMode.value = NfcOperationMode.InspectTag
        _adminWriteStatus.value = AdminWriteStatus(
            message = "Hold any NFC tag near the back of your phone to read it…",
            isSuccess = false,
            isWaiting = true
        )
    }

    fun cancelPendingAdminWrite() {
        _nfcMode.value = NfcOperationMode.InspectTag
        _adminWriteStatus.value = null
    }

    fun saveProductTemplateOnly(title: String, priceMinor: Long, category: ProductCategory, existingId: String? = null) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return
        val product = NfcProduct(
            id = existingId ?: UUID.randomUUID().toString().take(12),
            title = cleanTitle,
            priceMinor = priceMinor,
            category = category
        )
        viewModelScope.launch {
            repository.saveProductTemplate(product)
            _adminWriteStatus.value = AdminWriteStatus(
                message = "Saved \"${product.title}\" to your product list.",
                isSuccess = true
            )
        }
    }

    fun deleteProductTemplate(id: String) {
        viewModelScope.launch {
            repository.deleteProductTemplate(id)
        }
    }

    // --- Admin Customization & History ---

    fun updateSettings(transform: (ShopSettings) -> ShopSettings) {
        viewModelScope.launch {
            repository.updateSettings(transform)
        }
    }

    fun resetCustomization() {
        viewModelScope.launch {
            repository.resetCustomization()
        }
    }

    fun changeAdminPin(newPin: String, onComplete: (Boolean, String) -> Unit) {
        if (newPin.length < 4 || newPin.length > 8 || !newPin.all { it.isDigit() }) {
            onComplete(false, "PIN must be 4 to 8 digits.")
            return
        }
        viewModelScope.launch {
            repository.updateAdminPin(newPin)
            onComplete(true, "Admin PIN updated!")
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearReceiptHistory()
        }
    }

    // --- Real Hardware NFC Tag Handler ---

    fun onTagDiscovered(tag: Tag) {
        val mode = _nfcMode.value
        viewModelScope.launch {
            when (mode) {
                is NfcOperationMode.Shopping -> handleShoppingTap(tag)
                is NfcOperationMode.ConfirmRemove -> handleConfirmRemoveTap(tag, mode.item)
                is NfcOperationMode.AwaitingPayment -> handlePaymentTap(tag)
                is NfcOperationMode.RetryCardWrite -> handleRetryCardWriteTap(tag, mode)
                is NfcOperationMode.WriteProduct -> handleWriteProductTap(tag, mode.product)
                is NfcOperationMode.WriteCard -> handleWriteCardTap(tag, mode.balanceMinor, mode.cardholderName)
                is NfcOperationMode.InspectTag -> handleInspectTap(tag)
            }
        }
    }

    private suspend fun handleShoppingTap(tag: Tag) {
        val result = withContext(Dispatchers.IO) { NfcTagCodec.readTag(tag) }
        when (result) {
            is TagReadResult.Product -> addProductToCart(result.product)
            is TagReadResult.Card -> {
                val msg = "That's your payment card! Tap Pay Now when you're ready."
                showBanner(msg, isError = false)
                _audioCues.tryEmit(AudioCue.GentleNudge(msg))
            }
            is TagReadResult.EmptyOrUnknown -> {
                showBanner(result.message, isError = true)
                _audioCues.tryEmit(AudioCue.GentleNudge("Oops! That tag isn't a shop item yet."))
            }
        }
    }

    private fun addProductToCart(product: NfcProduct) {
        val groupDuplicates = settings.value.groupDuplicates
        var highlightedLineId: String? = null
        _cartItems.update { current ->
            if (groupDuplicates) {
                val existingIndex = current.indexOfFirst { it.product.id == product.id }
                if (existingIndex >= 0) {
                    val existing = current[existingIndex]
                    highlightedLineId = existing.lineId
                    current.toMutableList().apply {
                        set(existingIndex, existing.copy(quantity = existing.quantity + 1))
                    }
                } else {
                    val lineId = UUID.randomUUID().toString()
                    highlightedLineId = lineId
                    listOf(CartItem(lineId = lineId, product = product, quantity = 1)) + current
                }
            } else {
                val lineId = UUID.randomUUID().toString()
                highlightedLineId = lineId
                listOf(CartItem(lineId = lineId, product = product, quantity = 1)) + current
            }
        }
        _lastAddedLineId.value = highlightedLineId
        val priceText = CurrencyFormatter.formatMinor(product.priceMinor)
        showBanner("Added ${product.title} — $priceText", isError = false)
        _audioCues.tryEmit(AudioCue.ScanSuccess("${product.title}, $priceText"))
    }

    private suspend fun handleConfirmRemoveTap(tag: Tag, targetItem: CartItem) {
        val result = withContext(Dispatchers.IO) { NfcTagCodec.readTag(tag) }
        when (result) {
            is TagReadResult.Product -> {
                val matches = result.product.id == targetItem.product.id ||
                    (result.product.title.equals(targetItem.product.title, ignoreCase = true) &&
                        result.product.priceMinor == targetItem.product.priceMinor)
                if (matches) {
                    removeOneUnit(targetItem)
                    _modal.value = CheckoutModal.None
                    _nfcMode.value = NfcOperationMode.Shopping
                    showBanner("Removed ${targetItem.product.title}", isError = false)
                    _audioCues.tryEmit(AudioCue.RemoveSuccess("${targetItem.product.title} removed"))
                } else {
                    val msg = "Oops, that's ${result.product.title}! Scan ${targetItem.product.title} to remove it."
                    _modal.value = CheckoutModal.ConfirmRemove(item = targetItem, errorMessage = msg)
                    _audioCues.tryEmit(AudioCue.GentleNudge(msg))
                }
            }
            is TagReadResult.Card -> {
                val msg = "That's your card! Please scan ${targetItem.product.title} to remove it."
                _modal.value = CheckoutModal.ConfirmRemove(item = targetItem, errorMessage = msg)
                _audioCues.tryEmit(AudioCue.GentleNudge(msg))
            }
            is TagReadResult.EmptyOrUnknown -> {
                val msg = "Not recognized. Please scan ${targetItem.product.title} to remove it."
                _modal.value = CheckoutModal.ConfirmRemove(item = targetItem, errorMessage = msg)
                _audioCues.tryEmit(AudioCue.GentleNudge(null))
            }
        }
    }

    private fun removeOneUnit(targetItem: CartItem) {
        _cartItems.update { current ->
            current.mapNotNull { item ->
                if (item.lineId == targetItem.lineId) {
                    if (item.quantity > 1) item.copy(quantity = item.quantity - 1) else null
                } else {
                    item
                }
            }
        }
    }

    private suspend fun handlePaymentTap(tag: Tag) {
        val total = cartTotalMinor()
        val result = withContext(Dispatchers.IO) {
            NfcTagCodec.processCardPayment(tag = tag, totalMinor = total)
        }
        when (result) {
            is CardPaymentResult.Success -> completePurchase(
                cardholderName = result.cardholderName,
                previousBalanceMinor = result.previousBalanceMinor,
                newBalanceMinor = result.newBalanceMinor,
                totalMinor = total
            )
            is CardPaymentResult.InsufficientFunds -> {
                _modal.value = CheckoutModal.Declined(
                    cardBalanceMinor = result.card.balanceMinor,
                    totalMinor = total,
                    cardholderName = result.card.cardholderName
                )
                _nfcMode.value = NfcOperationMode.Shopping
                val cardBalanceText = CurrencyFormatter.spokenPrice(result.card.balanceMinor)
                val totalText = CurrencyFormatter.spokenPrice(total)
                _audioCues.tryEmit(
                    AudioCue.Declined("Oops! Not enough money. Your card has $cardBalanceText and you need $totalText.")
                )
            }
            is CardPaymentResult.WriteInterrupted -> {
                _nfcMode.value = NfcOperationMode.RetryCardWrite(
                    cardId = result.card.id,
                    cardholderName = result.card.cardholderName,
                    previousBalanceMinor = result.card.balanceMinor,
                    newBalanceMinor = result.targetNewBalanceMinor,
                    totalMinor = total
                )
                _modal.value = CheckoutModal.Payment(
                    totalMinor = total,
                    retryWrite = true,
                    pendingNewBalanceMinor = result.targetNewBalanceMinor,
                    statusMessage = "Almost done! Hold your card steady again to finish saving your new balance."
                )
                _audioCues.tryEmit(AudioCue.GentleNudge("Hold your card steady again to finish updating your balance."))
            }
            is CardPaymentResult.WrongTagProduct -> {
                _modal.value = CheckoutModal.Payment(
                    totalMinor = total,
                    statusMessage = "That's ${result.product.title}! Please tap your debit card to pay."
                )
                _audioCues.tryEmit(AudioCue.GentleNudge("That's an item. Please tap your payment card."))
            }
            is CardPaymentResult.ReadOnlyCard -> {
                _modal.value = CheckoutModal.Payment(
                    totalMinor = total,
                    statusMessage = "This card tag is locked and cannot be updated. Ask a grown-up to use a writable tag."
                )
                _audioCues.tryEmit(AudioCue.GentleNudge(null))
            }
            is CardPaymentResult.TagTooSmall -> {
                _modal.value = CheckoutModal.Payment(
                    totalMinor = total,
                    statusMessage = "This NFC tag is too small (${result.maxBytes} bytes). Please use a larger tag."
                )
                _audioCues.tryEmit(AudioCue.GentleNudge(null))
            }
            is CardPaymentResult.WrongCard -> {
                _modal.value = CheckoutModal.Payment(
                    totalMinor = total,
                    statusMessage = "Please tap ${result.expectedName} to complete payment."
                )
                _audioCues.tryEmit(AudioCue.GentleNudge(null))
            }
            is CardPaymentResult.Error -> {
                _modal.value = CheckoutModal.Payment(
                    totalMinor = total,
                    statusMessage = result.message
                )
                _audioCues.tryEmit(AudioCue.GentleNudge(null))
            }
        }
    }

    private suspend fun handleRetryCardWriteTap(tag: Tag, retryState: NfcOperationMode.RetryCardWrite) {
        val result = withContext(Dispatchers.IO) {
            NfcTagCodec.retryCardBalanceWrite(
                tag = tag,
                expectedCardId = retryState.cardId,
                expectedName = retryState.cardholderName,
                previousBalanceMinor = retryState.previousBalanceMinor,
                targetNewBalanceMinor = retryState.newBalanceMinor
            )
        }
        when (result) {
            is CardPaymentResult.Success -> completePurchase(
                cardholderName = result.cardholderName,
                previousBalanceMinor = result.previousBalanceMinor,
                newBalanceMinor = result.newBalanceMinor,
                totalMinor = retryState.totalMinor
            )
            is CardPaymentResult.WrongCard -> {
                _modal.value = CheckoutModal.Payment(
                    totalMinor = retryState.totalMinor,
                    retryWrite = true,
                    pendingNewBalanceMinor = retryState.newBalanceMinor,
                    statusMessage = "Oops, please tap the exact same card (${result.expectedName}) to save your new balance."
                )
                _audioCues.tryEmit(AudioCue.GentleNudge(null))
            }
            is CardPaymentResult.WrongTagProduct -> {
                _modal.value = CheckoutModal.Payment(
                    totalMinor = retryState.totalMinor,
                    retryWrite = true,
                    pendingNewBalanceMinor = retryState.newBalanceMinor,
                    statusMessage = "That's ${result.product.title}! Tap your debit card again to finish."
                )
                _audioCues.tryEmit(AudioCue.GentleNudge(null))
            }
            is CardPaymentResult.WriteInterrupted -> {
                _modal.value = CheckoutModal.Payment(
                    totalMinor = retryState.totalMinor,
                    retryWrite = true,
                    pendingNewBalanceMinor = retryState.newBalanceMinor,
                    statusMessage = "Hold your card still against the phone for one full second!"
                )
                _audioCues.tryEmit(AudioCue.GentleNudge(null))
            }
            is CardPaymentResult.ReadOnlyCard -> {
                _modal.value = CheckoutModal.Payment(
                    totalMinor = retryState.totalMinor,
                    statusMessage = "Card is locked read-only. Ask a grown-up for help."
                )
                _nfcMode.value = NfcOperationMode.AwaitingPayment
            }
            is CardPaymentResult.TagTooSmall -> {
                _modal.value = CheckoutModal.Payment(
                    totalMinor = retryState.totalMinor,
                    statusMessage = "Tag is too small (${result.maxBytes} bytes)."
                )
                _nfcMode.value = NfcOperationMode.AwaitingPayment
            }
            is CardPaymentResult.Error -> {
                _modal.value = CheckoutModal.Payment(
                    totalMinor = retryState.totalMinor,
                    retryWrite = true,
                    pendingNewBalanceMinor = retryState.newBalanceMinor,
                    statusMessage = result.message
                )
            }
            is CardPaymentResult.InsufficientFunds -> Unit
        }
    }

    private suspend fun completePurchase(
        cardholderName: String,
        previousBalanceMinor: Long,
        newBalanceMinor: Long,
        totalMinor: Long
    ) {
        val snapshotItems = _cartItems.value.map { item ->
            ReceiptLineSnapshot(
                title = item.product.title,
                unitPriceMinor = item.product.priceMinor,
                quantity = item.quantity,
                categoryKey = item.product.category.key
            )
        }
        val receipt = ReceiptSummary(
            timestampMillis = System.currentTimeMillis(),
            storeName = settings.value.storeName,
            items = snapshotItems,
            totalMinor = totalMinor,
            previousBalanceMinor = previousBalanceMinor,
            newBalanceMinor = newBalanceMinor,
            cardholderName = cardholderName
        )
        val savedId = repository.logReceipt(receipt)
        _modal.value = CheckoutModal.Receipt(receipt.copy(id = savedId))
        _nfcMode.value = NfcOperationMode.Shopping
        val remainingText = CurrencyFormatter.spokenPrice(newBalanceMinor)
        _audioCues.tryEmit(
            AudioCue.PaymentSuccess("Paid! ${settings.value.receiptMessage} You have $remainingText left on your card.")
        )
    }

    private suspend fun handleWriteProductTap(tag: Tag, product: NfcProduct) {
        val message = NfcTagCodec.buildProductMessage(product)
        val writeResult = withContext(Dispatchers.IO) { NfcTagCodec.writeTag(tag, message) }
        when (writeResult) {
            is TagWriteResult.Success -> {
                repository.saveProductTemplate(product)
                _nfcMode.value = NfcOperationMode.InspectTag
                _adminWriteStatus.value = AdminWriteStatus(
                    message = "Wrote \"${product.title}\" (${CurrencyFormatter.formatMinor(product.priceMinor)}) to NFC tag!",
                    isSuccess = true
                )
                _audioCues.tryEmit(AudioCue.WriteSuccess)
            }
            is TagWriteResult.ReadOnly -> {
                _adminWriteStatus.value = AdminWriteStatus("This NFC tag is read-only and cannot be overwritten.", isSuccess = false)
                _audioCues.tryEmit(AudioCue.GentleNudge(null))
            }
            is TagWriteResult.TooSmall -> {
                _adminWriteStatus.value = AdminWriteStatus(
                    "Tag is too small (${writeResult.maxBytes} bytes, needs ${writeResult.neededBytes}). Try a shorter title.",
                    isSuccess = false
                )
                _audioCues.tryEmit(AudioCue.GentleNudge(null))
            }
            is TagWriteResult.Unsupported -> {
                _adminWriteStatus.value = AdminWriteStatus("This NFC tag doesn't support NDEF writing.", isSuccess = false)
                _audioCues.tryEmit(AudioCue.GentleNudge(null))
            }
            is TagWriteResult.Error -> {
                _adminWriteStatus.value = AdminWriteStatus(writeResult.message, isSuccess = false, isWaiting = true)
                _audioCues.tryEmit(AudioCue.GentleNudge(null))
            }
        }
    }

    private suspend fun handleWriteCardTap(tag: Tag, balanceMinor: Long, cardholderName: String) {
        // Keep existing card ID if rewriting an already-configured TopTapShop card tag
        val existingId = withContext(Dispatchers.IO) {
            when (val existing = NfcTagCodec.readTag(tag)) {
                is TagReadResult.Card -> existing.card.id
                else -> UUID.randomUUID().toString().take(12)
            }
        }
        val card = com.example.model.NfcCard(
            id = existingId,
            balanceMinor = balanceMinor,
            cardholderName = cardholderName
        )
        val writeResult = withContext(Dispatchers.IO) {
            NfcTagCodec.writeTag(tag, NfcTagCodec.buildCardMessage(card))
        }
        when (writeResult) {
            is TagWriteResult.Success -> {
                _nfcMode.value = NfcOperationMode.InspectTag
                _inspectResult.value = TagInspectResult.CardTag(card, "Written just now", 0)
                val ownerLabel = if (cardholderName.isNotBlank()) " for $cardholderName" else ""
                _adminWriteStatus.value = AdminWriteStatus(
                    message = "Debit Card updated$ownerLabel with balance ${CurrencyFormatter.formatMinor(balanceMinor)}!",
                    isSuccess = true
                )
                _audioCues.tryEmit(AudioCue.WriteSuccess)
            }
            is TagWriteResult.ReadOnly -> {
                _adminWriteStatus.value = AdminWriteStatus("This NFC tag is read-only.", isSuccess = false)
                _audioCues.tryEmit(AudioCue.GentleNudge(null))
            }
            is TagWriteResult.TooSmall -> {
                _adminWriteStatus.value = AdminWriteStatus(
                    "Tag is too small (${writeResult.maxBytes} bytes, needs ${writeResult.neededBytes}).",
                    isSuccess = false
                )
                _audioCues.tryEmit(AudioCue.GentleNudge(null))
            }
            is TagWriteResult.Unsupported -> {
                _adminWriteStatus.value = AdminWriteStatus("This NFC tag doesn't support NDEF writing.", isSuccess = false)
                _audioCues.tryEmit(AudioCue.GentleNudge(null))
            }
            is TagWriteResult.Error -> {
                _adminWriteStatus.value = AdminWriteStatus(writeResult.message, isSuccess = false, isWaiting = true)
                _audioCues.tryEmit(AudioCue.GentleNudge(null))
            }
        }
    }

    private suspend fun handleInspectTap(tag: Tag) {
        val result = withContext(Dispatchers.IO) { NfcTagCodec.readTag(tag) }
        _inspectResult.value = when (result) {
            is TagReadResult.Product -> TagInspectResult.ProductTag(
                product = result.product,
                techSummary = result.techSummary,
                capacityBytes = result.capacityBytes
            )
            is TagReadResult.Card -> TagInspectResult.CardTag(
                card = result.card,
                techSummary = result.techSummary,
                capacityBytes = result.capacityBytes
            )
            is TagReadResult.EmptyOrUnknown -> TagInspectResult.EmptyOrUnknown(
                message = result.message,
                techSummary = result.techSummary,
                capacityBytes = result.capacityBytes
            )
        }
        _adminWriteStatus.value = null
        _audioCues.tryEmit(AudioCue.WriteSuccess)
    }

    class Factory(private val repository: ShopRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ShopViewModel(repository) as T
        }
    }
}
