package com.londkirs.mazkirut.receiver

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import android.telephony.TelephonyManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.londkirs.mazkirut.R
import com.londkirs.mazkirut.alarm.Notifications
import com.londkirs.mazkirut.app
import com.londkirs.mazkirut.ui.screens.shekels
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * "כרטיס בזמן שיחה": when someone with a note in the drawer calls (or is called), their note and
 * any small debt pop up with a short buzz. Only when turned on in settings and permitted.
 */
class CallReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != TelephonyManager.ACTION_PHONE_STATE_CHANGED) return
        val state = intent.getStringExtra(TelephonyManager.EXTRA_STATE)
        if (state != TelephonyManager.EXTRA_STATE_RINGING && state != TelephonyManager.EXTRA_STATE_OFFHOOK) return
        @Suppress("DEPRECATION")
        val number = intent.getStringExtra(TelephonyManager.EXTRA_INCOMING_NUMBER) ?: return
        val app = context.app
        if (!app.settings.value.callCard) return
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) return
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val name = contactName(context, number) ?: return@launch
                val notes = app.database.drawerDao().openAboutPeople().filter { item ->
                    item.person.isNotBlank() && (name.contains(item.person) || item.person.contains(name.split(" ").first()))
                }
                if (notes.isEmpty()) return@launch
                val text = notes.joinToString("\n") { n ->
                    when {
                        n.section == "DEBT" && (n.amount ?: 0.0) >= 0 -> "חייב לך ${shekels(n.amount ?: 0.0)}" + if (n.text.isNotBlank()) " · ${n.text}" else ""
                        n.section == "DEBT" -> "אתה חייב לו ${shekels(n.amount ?: 0.0)}" + if (n.text.isNotBlank()) " · ${n.text}" else ""
                        else -> n.text
                    }
                }
                val notification = NotificationCompat.Builder(context, Notifications.CHANNEL_CALL)
                    .setSmallIcon(R.drawable.ic_notification)
                    .setContentTitle("בשיחה עם $name")
                    .setContentText(text)
                    .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setAutoCancel(true)
                    .setTimeoutAfter(10 * 60_000L)
                    .build()
                try { NotificationManagerCompat.from(context).notify(2_400_000, notification) } catch (_: SecurityException) { }
            } finally {
                pending.finish()
            }
        }
    }

    private fun contactName(context: Context, number: String): String? = try {
        val uri = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(number))
        context.contentResolver.query(uri, arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    } catch (e: Exception) {
        null
    }
}
