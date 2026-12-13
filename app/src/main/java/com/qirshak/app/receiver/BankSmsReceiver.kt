package com.qirshak.app.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.qirshak.app.data.local.entity.TransactionSource
import com.qirshak.app.data.preferences.SmsIngestSettings
import com.qirshak.app.data.repository.QirshakRepository
import com.qirshak.app.domain.parser.BankDirectory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/**
 * Files a bank message the moment it arrives, on the device, without the person copying
 * anything. Two gates before a single character is read: the person's own switch in Settings,
 * and the system SMS permission. A message that is not a transaction is ignored by the parser.
 */
class BankSmsReceiver : BroadcastReceiver(), KoinComponent {

    private val repository: QirshakRepository by inject()

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        if (!SmsIngestSettings.enabled(context)) return
        val parts = Telephony.Sms.Intents.getMessagesFromIntent(intent) ?: return
        if (parts.isEmpty()) return
        val sender = parts.first().originatingAddress.orEmpty()
        val body = parts.joinToString(separator = "") { it.messageBody.orEmpty() }
        if (body.isBlank()) return
        val timestamp = parts.first().timestampMillis
        val appContext = context.applicationContext
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val bank = BankDirectory.fromSender(sender) ?: BankDirectory.fromText(body)
                repository.parseAndSaveSms(
                    rawBody = body,
                    sender = sender,
                    timestampMillis = timestamp,
                    notifyUser = true,
                    source = TransactionSource.SMS,
                    bankName = bank,
                )
            } catch (_: Exception) {
                // A message that cannot be filed is left alone; nothing is invented.
            } finally {
                pending.finish()
            }
        }
    }
}
