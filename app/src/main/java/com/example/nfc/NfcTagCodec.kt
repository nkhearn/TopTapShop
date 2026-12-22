package com.example.nfc

import android.nfc.FormatException
import android.nfc.NdefMessage
import android.nfc.NdefRecord
import android.nfc.Tag
import android.nfc.tech.Ndef
import android.nfc.tech.NdefFormatable
import com.example.model.NfcCard
import com.example.model.NfcProduct
import com.example.model.ProductCategory
import org.json.JSONObject
import java.io.IOException
import java.nio.charset.StandardCharsets

sealed interface TagReadResult {
    data class Product(val product: NfcProduct, val techSummary: String, val capacityBytes: Int) : TagReadResult
    data class Card(val card: NfcCard, val techSummary: String, val capacityBytes: Int) : TagReadResult
    data class EmptyOrUnknown(val message: String, val techSummary: String, val capacityBytes: Int) : TagReadResult
}

sealed interface TagWriteResult {
    data object Success : TagWriteResult
    data object ReadOnly : TagWriteResult
    data class TooSmall(val neededBytes: Int, val maxBytes: Int) : TagWriteResult
    data object Unsupported : TagWriteResult
    data class Error(val message: String) : TagWriteResult
}

sealed interface CardPaymentResult {
    data class Success(
        val cardId: String,
        val cardholderName: String,
        val previousBalanceMinor: Long,
        val newBalanceMinor: Long
    ) : CardPaymentResult

    data class InsufficientFunds(val card: NfcCard) : CardPaymentResult
    data class WrongTagProduct(val product: NfcProduct) : CardPaymentResult
    data class WrongCard(val expectedName: String) : CardPaymentResult
    data class WriteInterrupted(
        val card: NfcCard,
        val targetNewBalanceMinor: Long
    ) : CardPaymentResult
    data object ReadOnlyCard : CardPaymentResult
    data class TagTooSmall(val neededBytes: Int, val maxBytes: Int) : CardPaymentResult
    data class Error(val message: String) : CardPaymentResult
}

object NfcTagCodec {
    const val MIME_PRODUCT = "application/vnd.toptapshop.product"
    const val MIME_CARD = "application/vnd.toptapshop.card"

    fun buildProductMessage(product: NfcProduct): NdefMessage {
        val json = JSONObject().apply {
            put("v", 1)
            put("id", product.id)
            put("t", product.title.trim())
            put("p", product.priceMinor)
            put("c", product.category.key)
        }.toString()
        val record = NdefRecord.createMime(MIME_PRODUCT, json.toByteArray(StandardCharsets.UTF_8))
        return NdefMessage(arrayOf(record))
    }

    fun buildCardMessage(card: NfcCard): NdefMessage {
        val json = JSONObject().apply {
            put("v", 1)
            put("id", card.id)
            put("b", card.balanceMinor)
            if (card.cardholderName.isNotBlank()) {
                put("n", card.cardholderName.trim())
            }
        }.toString()
        val record = NdefRecord.createMime(MIME_CARD, json.toByteArray(StandardCharsets.UTF_8))
        return NdefMessage(arrayOf(record))
    }

    fun parseMessage(message: NdefMessage?): Any? {
        if (message == null) return null
        for (record in message.records) {
            if (record.tnf == NdefRecord.TNF_MIME_MEDIA) {
                val mime = String(record.type, StandardCharsets.US_ASCII)
                val payload = String(record.payload, StandardCharsets.UTF_8)
                when (mime) {
                    MIME_PRODUCT -> parseProductJson(payload)?.let { return it }
                    MIME_CARD -> parseCardJson(payload)?.let { return it }
                }
            }
        }
        return null
    }

    private fun parseProductJson(raw: String): NfcProduct? {
        return try {
            val json = JSONObject(raw)
            val id = json.optString("id").ifBlank { return null }
            val title = json.optString("t").ifBlank { return null }
            val price = json.optLong("p", -1L)
            if (price < 0L) return null
            val category = ProductCategory.fromKey(json.optString("c", ProductCategory.GENERAL.key))
            NfcProduct(id = id, title = title, priceMinor = price, category = category)
        } catch (_: Exception) {
            null
        }
    }

    private fun parseCardJson(raw: String): NfcCard? {
        return try {
            val json = JSONObject(raw)
            val id = json.optString("id").ifBlank { return null }
            val balance = json.optLong("b", -1L)
            if (balance < 0L) return null
            val name = json.optString("n", "")
            NfcCard(id = id, balanceMinor = balance, cardholderName = name)
        } catch (_: Exception) {
            null
        }
    }

    private fun techSummary(tag: Tag): String {
        return tag.techList.joinToString(", ") { it.substringAfterLast('.') }
    }

    fun readTag(tag: Tag): TagReadResult {
        val techs = techSummary(tag)
        val ndef = Ndef.get(tag)
            ?: return TagReadResult.EmptyOrUnknown(
                message = "Blank or non-NDEF tag. Write a product or card in Admin.",
                techSummary = techs,
                capacityBytes = 0
            )
        var maxSize = ndef.maxSize
        return try {
            ndef.connect()
            maxSize = ndef.maxSize
            val message = try {
                ndef.ndefMessage ?: ndef.cachedNdefMessage
            } catch (_: Exception) {
                ndef.cachedNdefMessage
            }
            when (val parsed = parseMessage(message)) {
                is NfcProduct -> TagReadResult.Product(parsed, techs, maxSize)
                is NfcCard -> TagReadResult.Card(parsed, techs, maxSize)
                else -> TagReadResult.EmptyOrUnknown(
                    message = "This tag does not contain TopTapShop data yet.",
                    techSummary = techs,
                    capacityBytes = maxSize
                )
            }
        } catch (e: IOException) {
            TagReadResult.EmptyOrUnknown(
                message = "Tag moved away too quickly. Please tap again.",
                techSummary = techs,
                capacityBytes = maxSize
            )
        } catch (e: FormatException) {
            TagReadResult.EmptyOrUnknown(
                message = "Could not read tag format. Try overwriting it in Admin.",
                techSummary = techs,
                capacityBytes = maxSize
            )
        } finally {
            try {
                ndef.close()
            } catch (_: Exception) {
            }
        }
    }

    fun writeTag(tag: Tag, message: NdefMessage): TagWriteResult {
        val ndef = Ndef.get(tag)
        val messageBytes = message.toByteArray().size
        if (ndef != null) {
            return try {
                ndef.connect()
                if (!ndef.isWritable) {
                    TagWriteResult.ReadOnly
                } else if (ndef.maxSize < messageBytes) {
                    TagWriteResult.TooSmall(neededBytes = messageBytes, maxBytes = ndef.maxSize)
                } else {
                    ndef.writeNdefMessage(message)
                    TagWriteResult.Success
                }
            } catch (_: IOException) {
                TagWriteResult.Error("Tag moved away too soon. Hold it steady and try again.")
            } catch (_: FormatException) {
                TagWriteResult.Error("This tag format could not be written.")
            } finally {
                try {
                    ndef.close()
                } catch (_: Exception) {
                }
            }
        }

        val formatable = NdefFormatable.get(tag)
        if (formatable != null) {
            return try {
                formatable.connect()
                formatable.format(message)
                TagWriteResult.Success
            } catch (_: IOException) {
                TagWriteResult.Error("Tag moved away while formatting. Hold it steady and try again.")
            } catch (_: FormatException) {
                TagWriteResult.Error("Unable to format this NFC tag.")
            } finally {
                try {
                    formatable.close()
                } catch (_: Exception) {
                }
            }
        }

        return TagWriteResult.Unsupported
    }

    /**
     * Atomically reads the Debit Card NFC tag, verifies sufficient balance, and
     * immediately rewrites the deducted balance back to the exact same tag during one tap.
     */
    fun processCardPayment(tag: Tag, totalMinor: Long): CardPaymentResult {
        val ndef = Ndef.get(tag)
            ?: return CardPaymentResult.Error("That isn't a TopTapShop payment card.")
        return try {
            ndef.connect()
            val message = try {
                ndef.ndefMessage ?: ndef.cachedNdefMessage
            } catch (_: Exception) {
                ndef.cachedNdefMessage
            }
            when (val parsed = parseMessage(message)) {
                is NfcProduct -> CardPaymentResult.WrongTagProduct(parsed)
                is NfcCard -> {
                    if (parsed.balanceMinor < totalMinor) {
                        CardPaymentResult.InsufficientFunds(parsed)
                    } else if (!ndef.isWritable) {
                        CardPaymentResult.ReadOnlyCard
                    } else {
                        val newBalance = parsed.balanceMinor - totalMinor
                        val updatedMessage = buildCardMessage(
                            parsed.copy(balanceMinor = newBalance)
                        )
                        val neededBytes = updatedMessage.toByteArray().size
                        if (ndef.maxSize < neededBytes) {
                            CardPaymentResult.TagTooSmall(neededBytes, ndef.maxSize)
                        } else {
                            try {
                                ndef.writeNdefMessage(updatedMessage)
                                CardPaymentResult.Success(
                                    cardId = parsed.id,
                                    cardholderName = parsed.cardholderName,
                                    previousBalanceMinor = parsed.balanceMinor,
                                    newBalanceMinor = newBalance
                                )
                            } catch (_: IOException) {
                                CardPaymentResult.WriteInterrupted(parsed, newBalance)
                            }
                        }
                    }
                }
                else -> CardPaymentResult.Error("This tag isn't set up as a payment card yet.")
            }
        } catch (_: IOException) {
            CardPaymentResult.Error("Card moved away too fast. Hold it steady and tap again!")
        } catch (_: FormatException) {
            CardPaymentResult.Error("Could not read this card tag. Ask a grown-up to rewrite it.")
        } finally {
            try {
                ndef.close()
            } catch (_: Exception) {
            }
        }
    }

    /**
     * Completes an interrupted debit card balance rewrite on the follow-up tap.
     */
    fun retryCardBalanceWrite(
        tag: Tag,
        expectedCardId: String,
        expectedName: String,
        previousBalanceMinor: Long,
        targetNewBalanceMinor: Long
    ): CardPaymentResult {
        val ndef = Ndef.get(tag)
            ?: return CardPaymentResult.Error("Please tap the same payment card to finish.")
        return try {
            ndef.connect()
            val message = try {
                ndef.ndefMessage ?: ndef.cachedNdefMessage
            } catch (_: Exception) {
                ndef.cachedNdefMessage
            }
            when (val parsed = parseMessage(message)) {
                is NfcProduct -> CardPaymentResult.WrongTagProduct(parsed)
                is NfcCard -> {
                    if (parsed.id != expectedCardId) {
                        CardPaymentResult.WrongCard(expectedName.ifBlank { "your card" })
                    } else if (!ndef.isWritable) {
                        CardPaymentResult.ReadOnlyCard
                    } else {
                        val updatedMessage = buildCardMessage(
                            parsed.copy(balanceMinor = targetNewBalanceMinor)
                        )
                        val neededBytes = updatedMessage.toByteArray().size
                        if (ndef.maxSize < neededBytes) {
                            CardPaymentResult.TagTooSmall(neededBytes, ndef.maxSize)
                        } else {
                            try {
                                ndef.writeNdefMessage(updatedMessage)
                                CardPaymentResult.Success(
                                    cardId = parsed.id,
                                    cardholderName = parsed.cardholderName,
                                    previousBalanceMinor = previousBalanceMinor,
                                    newBalanceMinor = targetNewBalanceMinor
                                )
                            } catch (_: IOException) {
                                CardPaymentResult.WriteInterrupted(parsed, targetNewBalanceMinor)
                            }
                        }
                    }
                }
                else -> CardPaymentResult.Error("Please tap the same payment card to finish.")
            }
        } catch (_: IOException) {
            CardPaymentResult.Error("Hold your card steady for a moment to finish saving!")
        } catch (_: FormatException) {
            CardPaymentResult.Error("Could not update this card tag.")
        } finally {
            try {
                ndef.close()
            } catch (_: Exception) {
            }
        }
    }
}
