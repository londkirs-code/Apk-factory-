package com.londkirs.mazkirut.ui.components

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.ContactsContract
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.londkirs.mazkirut.data.model.Task
import com.londkirs.mazkirut.util.ActionKind
import com.londkirs.mazkirut.util.TaskAction
import com.londkirs.mazkirut.util.TaskActions

/**
 * The one-tap action of a task, as a small chip: "📞 חיוג לאמא". Calls and messages need a number:
 * the first tap opens the contact picker (no contacts permission needed) and the number is saved.
 */
@Composable
fun TaskActionChip(task: Task, onSaveTarget: (Task, String) -> Unit, modifier: Modifier = Modifier) {
    val action = remember(task.title, task.note) { TaskActions.detect(task.title) ?: TaskActions.detect(task.note) } ?: return
    val context = LocalContext.current
    var pending by remember { mutableStateOf<TaskAction?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val a = pending ?: return@rememberLauncherForActivityResult
        pending = null
        if (result.resultCode != Activity.RESULT_OK) return@rememberLauncherForActivityResult
        val number = result.data?.data?.let { uri -> readNumber(context, uri) } ?: return@rememberLauncherForActivityResult
        onSaveTarget(task, number)
        run(context, a, number)
    }
    val label = when (action.kind) {
        ActionKind.WEB -> "${action.kind.emoji} פתיחת הקישור"
        ActionKind.NAVIGATE -> "${action.kind.emoji} ניווט ל${action.target}"
        else -> "${action.kind.emoji} ${action.kind.verb} ל${action.target}"
    }
    AssistChip(
        onClick = {
            val needsNumber = action.kind == ActionKind.CALL || action.kind == ActionKind.SMS || action.kind == ActionKind.WHATSAPP
            val target = task.actionTarget
            if (needsNumber && target.isNullOrBlank()) {
                pending = action
                try {
                    picker.launch(Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI))
                } catch (e: ActivityNotFoundException) {
                    Toast.makeText(context, "אין אפליקציית אנשי קשר בטלפון", Toast.LENGTH_SHORT).show()
                }
            } else run(context, action, target)
        },
        label = { Text(label) },
        modifier = modifier.heightIn(min = 48.dp),
    )
}

private fun readNumber(context: Context, uri: Uri): String? = try {
    context.contentResolver.query(uri, arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER), null, null, null)?.use { c ->
        if (c.moveToFirst()) c.getString(0) else null
    }
} catch (e: SecurityException) {
    null
}

private fun run(context: Context, action: TaskAction, number: String?) {
    val intent = when (action.kind) {
        ActionKind.CALL -> Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + TaskActions.cleanNumber(number.orEmpty())))
        ActionKind.SMS -> Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + TaskActions.cleanNumber(number.orEmpty())))
        ActionKind.WHATSAPP -> Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/" + TaskActions.whatsappNumber(number.orEmpty())))
        ActionKind.NAVIGATE -> Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=" + Uri.encode(action.target)))
        ActionKind.WEB -> Intent(Intent.ACTION_VIEW, Uri.parse(action.target))
    }.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try {
        context.startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(context, "לא נמצאה אפליקציה מתאימה בטלפון", Toast.LENGTH_SHORT).show()
    }
}
