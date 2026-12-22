package com.example

import android.content.Intent
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppDatabase
import com.example.data.ShopPreferencesRepository
import com.example.data.ShopRepository
import com.example.model.ActiveScreen
import com.example.model.CheckoutModal
import com.example.model.NfcHardwareStatus
import com.example.ui.components.PinUnlockDialog
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.CheckoutScreen
import com.example.ui.screens.ConfirmRemoveDialog
import com.example.ui.screens.DeclinedDialog
import com.example.ui.screens.PaymentDialog
import com.example.ui.screens.ReceiptDialog
import com.example.ui.theme.TopTapShopTheme
import com.example.util.CheckoutAudio
import com.example.viewmodel.AudioCue
import com.example.viewmodel.ShopViewModel

class MainActivity : ComponentActivity(), NfcAdapter.ReaderCallback {

    private var nfcAdapter: NfcAdapter? = null
    private lateinit var checkoutAudio: CheckoutAudio

    private val viewModel: ShopViewModel by viewModels {
        val db = AppDatabase.getInstance(applicationContext)
        val prefs = ShopPreferencesRepository(applicationContext)
        val repo = ShopRepository(db.topTapDao(), prefs)
        ShopViewModel.Factory(repo)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        nfcAdapter = NfcAdapter.getDefaultAdapter(this)
        checkoutAudio = CheckoutAudio(this)

        handleIncomingNfcIntent(intent)

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val nfcStatus by viewModel.nfcStatus.collectAsStateWithLifecycle()
            val activeScreen by viewModel.activeScreen.collectAsStateWithLifecycle()
            val cartItems by viewModel.cartItems.collectAsStateWithLifecycle()
            val lastAddedLineId by viewModel.lastAddedLineId.collectAsStateWithLifecycle()
            val feedbackBanner by viewModel.feedbackBanner.collectAsStateWithLifecycle()
            val modal by viewModel.modal.collectAsStateWithLifecycle()
            val templates by viewModel.productTemplates.collectAsStateWithLifecycle()
            val receipts by viewModel.receiptHistory.collectAsStateWithLifecycle()
            val writeStatus by viewModel.adminWriteStatus.collectAsStateWithLifecycle()
            val inspectResult by viewModel.inspectResult.collectAsStateWithLifecycle()

            LaunchedEffect(Unit) {
                viewModel.audioCues.collect { cue ->
                    val current = viewModel.settings.value
                    when (cue) {
                        is AudioCue.ScanSuccess -> {
                            checkoutAudio.playScanBeep(current.soundEnabled, current.hapticsEnabled)
                            checkoutAudio.speak(cue.speakText, current.speechEnabled)
                        }
                        is AudioCue.RemoveSuccess -> {
                            checkoutAudio.playRemoveBeep(current.soundEnabled, current.hapticsEnabled)
                            checkoutAudio.speak(cue.speakText, current.speechEnabled)
                        }
                        is AudioCue.Declined -> {
                            checkoutAudio.playDeclinedTone(current.soundEnabled, current.hapticsEnabled)
                            checkoutAudio.speak(cue.speakText, current.speechEnabled)
                        }
                        is AudioCue.PaymentSuccess -> {
                            checkoutAudio.playSuccessChime(current.soundEnabled, current.hapticsEnabled)
                            checkoutAudio.speak(cue.speakText, current.speechEnabled)
                        }
                        AudioCue.WriteSuccess -> {
                            checkoutAudio.playWriteSuccess(current.soundEnabled, current.hapticsEnabled)
                        }
                        is AudioCue.GentleNudge -> {
                            checkoutAudio.playGentleNudge(current.soundEnabled, current.hapticsEnabled)
                            cue.speakText?.let { checkoutAudio.speak(it, current.speechEnabled) }
                        }
                        is AudioCue.SpeakOnly -> {
                            checkoutAudio.speak(cue.speakText, current.speechEnabled)
                        }
                    }
                }
            }

            TopTapShopTheme(preset = settings.themePreset) {
                when (val screen = activeScreen) {
                    ActiveScreen.Checkout -> CheckoutScreen(
                        settings = settings,
                        nfcStatus = nfcStatus,
                        cartItems = cartItems,
                        lastAddedLineId = lastAddedLineId,
                        feedbackBanner = feedbackBanner,
                        onLongPressLogo = viewModel::openPinUnlock,
                        onRemoveItemClick = viewModel::requestRemoveItem,
                        onPayNowClick = viewModel::startPayment,
                        onDismissBanner = viewModel::dismissBanner,
                        onOpenNfcSettings = ::openNfcSettings
                    )
                    is ActiveScreen.Admin -> AdminScreen(
                        selectedTab = screen.tab,
                        settings = settings,
                        nfcStatus = nfcStatus,
                        productTemplates = templates,
                        receiptHistory = receipts,
                        writeStatus = writeStatus,
                        inspectResult = inspectResult,
                        onSelectTab = viewModel::selectAdminTab,
                        onExitToCheckout = viewModel::exitAdminToCheckout,
                        onOpenNfcSettings = ::openNfcSettings,
                        onArmWriteProduct = viewModel::armWriteProduct,
                        onSaveTemplateOnly = viewModel::saveProductTemplateOnly,
                        onDeleteTemplate = viewModel::deleteProductTemplate,
                        onArmWriteCard = viewModel::armWriteCard,
                        onArmInspectTag = viewModel::armInspectTag,
                        onCancelPendingWrite = viewModel::cancelPendingAdminWrite,
                        onUpdateSettings = viewModel::updateSettings,
                        onChangeAdminPin = viewModel::changeAdminPin,
                        onResetDefaults = viewModel::resetCustomization,
                        onClearHistory = viewModel::clearHistory
                    )
                }

                when (val currentModal = modal) {
                    CheckoutModal.None -> Unit
                    is CheckoutModal.ConfirmRemove -> ConfirmRemoveDialog(
                        item = currentModal.item,
                        errorMessage = currentModal.errorMessage,
                        onCancel = viewModel::cancelModalAndReturnToShopping
                    )
                    is CheckoutModal.Payment -> PaymentDialog(
                        totalMinor = currentModal.totalMinor,
                        retryWrite = currentModal.retryWrite,
                        pendingNewBalanceMinor = currentModal.pendingNewBalanceMinor,
                        statusMessage = currentModal.statusMessage,
                        onCancel = viewModel::cancelModalAndReturnToShopping
                    )
                    is CheckoutModal.Declined -> DeclinedDialog(
                        cardBalanceMinor = currentModal.cardBalanceMinor,
                        totalMinor = currentModal.totalMinor,
                        cardholderName = currentModal.cardholderName,
                        onBackToCart = viewModel::returnToCartAfterDecline
                    )
                    is CheckoutModal.Receipt -> ReceiptDialog(
                        receipt = currentModal.receipt,
                        receiptMessage = settings.receiptMessage,
                        onStartNewShop = viewModel::startNewShop
                    )
                    is CheckoutModal.PinUnlock -> PinUnlockDialog(
                        errorMessage = currentModal.errorMessage,
                        isDefaultPinActive = settings.isDefaultPinActive,
                        onDismiss = viewModel::cancelModalAndReturnToShopping,
                        onSubmitPin = viewModel::submitAdminPin
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        val adapter = nfcAdapter
        when {
            adapter == null -> viewModel.updateNfcStatus(NfcHardwareStatus.Unavailable)
            !adapter.isEnabled -> viewModel.updateNfcStatus(NfcHardwareStatus.Disabled)
            else -> {
                viewModel.updateNfcStatus(NfcHardwareStatus.Ready)
                val flags = NfcAdapter.FLAG_READER_NFC_A or
                    NfcAdapter.FLAG_READER_NFC_B or
                    NfcAdapter.FLAG_READER_NFC_F or
                    NfcAdapter.FLAG_READER_NFC_V or
                    NfcAdapter.FLAG_READER_NO_PLATFORM_SOUNDS
                adapter.enableReaderMode(this, this, flags, null)
            }
        }
    }

    override fun onPause() {
        super.onPause()
        nfcAdapter?.disableReaderMode(this)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingNfcIntent(intent)
    }

    override fun onTagDiscovered(tag: Tag?) {
        if (tag == null) return
        viewModel.onTagDiscovered(tag)
    }

    private fun handleIncomingNfcIntent(intent: Intent?) {
        if (intent?.action != NfcAdapter.ACTION_NDEF_DISCOVERED) return
        val tag: Tag? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(NfcAdapter.EXTRA_TAG, Tag::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(NfcAdapter.EXTRA_TAG)
        }
        if (tag != null) {
            viewModel.onTagDiscovered(tag)
        }
    }

    private fun openNfcSettings() {
        try {
            startActivity(Intent(Settings.ACTION_NFC_SETTINGS))
        } catch (_: Exception) {
            startActivity(Intent(Settings.ACTION_SETTINGS))
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        checkoutAudio.release()
    }
}
