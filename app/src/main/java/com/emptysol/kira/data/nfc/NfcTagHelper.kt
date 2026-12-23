package com.emptysol.kira.data.nfc

import android.content.Intent
import android.nfc.NdefMessage
import android.nfc.NdefRecord
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.nfc.tech.Ndef
import android.nfc.tech.NdefFormatable
import android.nfc.tech.NfcA
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.charset.Charset
import java.util.Locale

data class ScannedNfcTag(
    val uidHex: String,
    val techList: List<String>,
    val atqaHex: String,
    val sakHex: String,
    val isWritable: Boolean?,
    val maxBytes: Int?,
    val ndefSummary: String,
    val scannedAtMs: Long = System.currentTimeMillis()
)

object NfcTagHelper {

    suspend fun parseIntent(intent: Intent): ScannedNfcTag? = withContext(Dispatchers.IO) {
        val action = intent.action ?: return@withContext null
        if (action != NfcAdapter.ACTION_TAG_DISCOVERED &&
            action != NfcAdapter.ACTION_TECH_DISCOVERED &&
            action != NfcAdapter.ACTION_NDEF_DISCOVERED
        ) {
            return@withContext null
        }

        val tag: Tag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(NfcAdapter.EXTRA_TAG, Tag::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(NfcAdapter.EXTRA_TAG)
        } ?: return@withContext null

        val uidHex = tag.id?.joinToString(" ") { "%02X".format(it) }.orEmpty()
        val techs = tag.techList.orEmpty().map { it.substringAfterLast('.') }

        var atqaHex = ""
        var sakHex = ""
        NfcA.get(tag)?.let { nfcA ->
            atqaHex = "0x" + nfcA.atqa.reversedArray().joinToString("") { "%02X".format(it) }
            sakHex = "0x%02X".format(nfcA.sak.toInt() and 0xFF)
        }

        var writable: Boolean? = null
        var maxBytes: Int? = null
        var summary = "No NDEF message found"

        val ndef = Ndef.get(tag)
        if (ndef != null) {
            try {
                ndef.connect()
                writable = runCatching { ndef.isWritable }.getOrNull()
                maxBytes = runCatching { ndef.maxSize }.getOrNull()
                val msg = runCatching { ndef.ndefMessage ?: ndef.cachedNdefMessage }.getOrNull()
                if (msg != null && msg.records.isNotEmpty()) {
                    summary = msg.records.joinToString("\n") { decodeRecord(it) }
                }
            } catch (_: Exception) {
                summary = "Tag disconnected before NDEF read completed"
            } finally {
                runCatching { ndef.close() }
            }
        }

        ScannedNfcTag(
            uidHex = uidHex.ifBlank { "Unknown UID" },
            techList = techs,
            atqaHex = atqaHex,
            sakHex = sakHex,
            isWritable = writable,
            maxBytes = maxBytes,
            ndefSummary = summary
        )
    }

    suspend fun writeNdefPayload(
        tag: Tag,
        mode: String,
        payload: String
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val record = when (mode.uppercase(Locale.US)) {
                "URL" -> {
                    val normalized = if (payload.startsWith("http://") || payload.startsWith("https://")) {
                        payload
                    } else {
                        "https://$payload"
                    }
                    NdefRecord.createUri(normalized)
                }
                else -> NdefRecord.createTextRecord("en", payload)
            }
            val message = NdefMessage(arrayOf(record))

            val ndef = Ndef.get(tag)
            if (ndef != null) {
                ndef.connect()
                try {
                    if (!ndef.isWritable) {
                        return@withContext Result.failure(IllegalStateException("This NFC tag is read-only."))
                    }
                    if (ndef.maxSize < message.toByteArray().size) {
                        return@withContext Result.failure(
                            IllegalStateException("Payload (${message.toByteArray().size} B) exceeds tag capacity (${ndef.maxSize} B).")
                        )
                    }
                    ndef.writeNdefMessage(message)
                    Result.success("Written ${message.toByteArray().size} bytes to NFC tag.")
                } finally {
                    runCatching { ndef.close() }
                }
            } else {
                val formattable = NdefFormatable.get(tag)
                    ?: return@withContext Result.failure(IllegalStateException("Tag does not support NDEF formatting."))
                formattable.connect()
                try {
                    formattable.format(message)
                    Result.success("Formatted and wrote NDEF payload.")
                } finally {
                    runCatching { formattable.close() }
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun decodeRecord(record: NdefRecord): String {
        val payload = record.payload ?: return "Empty record"
        return when {
            record.tnf == NdefRecord.TNF_WELL_KNOWN && record.type.contentEquals(NdefRecord.RTD_TEXT) -> {
                if (payload.isEmpty()) return "Text: (empty)"
                val status = payload[0].toInt() and 0xFF
                val langLen = status and 0x3F
                val charset = if ((status and 0x80) == 0) Charsets.UTF_8 else Charset.forName("UTF-16")
                val text = String(payload, 1 + langLen, (payload.size - 1 - langLen).coerceAtLeast(0), charset)
                "Text: $text"
            }
            record.tnf == NdefRecord.TNF_WELL_KNOWN && record.type.contentEquals(NdefRecord.RTD_URI) -> {
                "URI: ${record.toUri()}"
            }
            record.tnf == NdefRecord.TNF_MIME_MEDIA -> {
                val mime = String(record.type, Charsets.US_ASCII)
                "MIME ($mime): ${String(payload, Charsets.UTF_8).take(120)}"
            }
            else -> {
                "Raw (${payload.size} B): ${payload.take(16).joinToString(" ") { "%02X".format(it) }}"
            }
        }
    }
}
