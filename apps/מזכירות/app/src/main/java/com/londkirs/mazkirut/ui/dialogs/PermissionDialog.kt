package com.londkirs.mazkirut.ui.dialogs

import com.londkirs.mazkirut.alarm.Need
import com.londkirs.mazkirut.alarm.Permissions
import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat

fun needTitle(need: Need) = when (need) {
    Need.NOTIFICATIONS -> "התראות"
    Need.EXACT_ALARMS -> "תזכורות בזמן מדויק"
    Need.FULL_SCREEN -> "התראה במסך מלא"
    Need.OVERLAY -> "הצגה מעל אפליקציות אחרות"
    Need.BATTERY -> "סוללה ללא הגבלה"
}

fun needExplanation(need: Need) = when (need) {
    Need.NOTIFICATIONS -> "כדי שתזכורות יופיעו בטלפון, צריך לאפשר לאפליקציה לשלוח התראות."
    Need.EXACT_ALARMS -> "כדי שהתזכורת תגיע בדיוק בזמן ולא באיחור של כמה דקות, צריך לאשר \"התראות ותזכורות\" בהגדרות."
    Need.FULL_SCREEN -> "כדי שתזכורת \"מסך מלא\" או \"שעון מעורר\" תיפתח על כל המסך, גם כשהטלפון נעול, צריך לאשר זאת בהגדרות."
    Need.OVERLAY -> "כדי ש\"מסך מלא\", \"שעון מעורר\", כרטיס ההרגל וכרטיס המיקוד ייפתחו תמיד, גם כשמשתמשים בטלפון ולא רק כפס התראה למעלה, צריך לאשר \"הצגה מעל אפליקציות אחרות\". בהגדרות שייפתחו: להדליק את המתג של צועדים ביחד."
    Need.BATTERY -> "לא חובה. בחלק מהטלפונים, חיסכון בסוללה מעכב תזכורות. אפשר להחריג את האפליקציה מחיסכון בסוללה."
}

/** Explains one missing permission in plain words, then asks the system for it. */
@Composable
fun PermissionPrompt(need: Need?, onHandled: (Need, Boolean) -> Unit) {
    val context = LocalContext.current
    val notificationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        onHandled(Need.NOTIFICATIONS, !granted)
    }
    if (need == null) return
    AlertDialog(
        onDismissRequest = { onHandled(need, true) },
        title = { Text(needTitle(need)) },
        text = { Text(needExplanation(need)) },
        confirmButton = {
            TextButton(onClick = {
                val runtimeMissing = Build.VERSION.SDK_INT >= 33 &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                if (need == Need.NOTIFICATIONS && runtimeMissing) {
                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    openSettings(context, need)
                    onHandled(need, false)
                }
            }) { Text(if (need == Need.NOTIFICATIONS) "אישור" else "פתיחת ההגדרות") }
        },
        dismissButton = { TextButton(onClick = { onHandled(need, true) }) { Text("לא עכשיו") } },
    )
}

fun openSettings(context: Context, need: Need) {
    try {
        context.startActivity(Permissions.settingsIntent(context, need))
    } catch (e: ActivityNotFoundException) {
        context.startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + context.packageName))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}
