package com.londkirs.mazkirut.ui.dialogs

import com.londkirs.mazkirut.data.model.Task
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Snooze
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.DoNotDisturbOn
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** Short menu opened by a long press (or the ⋮ button) on a task. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskActionsSheet(
    task: Task,
    onDismiss: () -> Unit,
    onToggleDone: () -> Unit,
    onSnooze10: () -> Unit,
    onSnoozeHour: () -> Unit,
    onEvening: () -> Unit,
    onTomorrow: () -> Unit,
    onIrrelevant: () -> Unit,
    onStuck: () -> Unit,
    onRecurring: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    /** "ביחד": null = not signed in; true = there is someone to send to. */
    together: Boolean? = null,
    onTransfer: () -> Unit = {},
    onShareWith: () -> Unit = {},
    onNudge: () -> Unit = {},
    onOpenTogether: () -> Unit = {},
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var confirmDelete by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(bottom = 16.dp)
        ) {
            Text(
                text = task.title,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier
                    .padding(horizontal = 24.dp, vertical = 8.dp)
                    .semantics { heading() },
            )
            ActionRow(
                if (task.done) Icons.Outlined.RadioButtonUnchecked else Icons.Outlined.CheckCircle,
                if (task.done) "החזרה לפתוחות" else "סמן כבוצע",
            ) { onToggleDone(); onDismiss() }
            if (task.snoozeCount >= 2 && !task.done) {
                ActionRow(Icons.Outlined.SelfImprovement, "אני תקוע עם זה", "נדחתה ${task.snoozeCount} פעמים. בוא נחליט מה איתה") { onStuck(); onDismiss() }
            }
            ActionRow(Icons.Outlined.Snooze, "עוד 10 דקות") { onSnooze10(); onDismiss() }
            ActionRow(Icons.Outlined.Schedule, "בעוד שעה") { onSnoozeHour(); onDismiss() }
            ActionRow(Icons.Outlined.NightsStay, "הערב") { onEvening(); onDismiss() }
            ActionRow(Icons.Outlined.Event, "מחר", "באותה שעה") { onTomorrow(); onDismiss() }
            if (!task.done) ActionRow(Icons.Outlined.DoNotDisturbOn, "לא רלוונטי", "נסגרת בלי שבוצעה") { onIrrelevant(); onDismiss() }
            ActionRow(Icons.Outlined.Repeat, if (task.seriesId != null) "עריכת התזכורת החוזרת" else "להפוך לתזכורת חוזרת") { onRecurring(); onDismiss() }
            ActionRow(Icons.Outlined.Edit, "עריכה") { onEdit(); onDismiss() }
            ActionRow(Icons.Outlined.Delete, "מחיקה") { confirmDelete = true }

            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            Text(
                "עם אנשים אחרים",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .padding(horizontal = 24.dp, vertical = 8.dp)
                    .semantics { heading() },
            )
            when (together) {
                true -> {
                    if (task.fromUid == null) ActionRow(Icons.AutoMirrored.Outlined.Send, "העבר", "המשימה עוברת לאדם אחר והופכת לשלו. תקבל הודעה כשיסיים") { onTransfer(); onDismiss() }
                    ActionRow(Icons.Outlined.PersonAdd, "שתף", "נשארת שלך, והוא רואה אותה ויכול לסמן בוצע") { onShareWith(); onDismiss() }
                    ActionRow(Icons.Outlined.NotificationsActive, "הקפץ התראה", "התראה עליה אצלו, עכשיו") { onNudge(); onDismiss() }
                }
                false -> ActionRow(Icons.Outlined.PersonAdd, "להתחבר למישהו", "בלשונית ביחד, לפי מייל. אחרי שיאשר אפשר להעביר, לשתף ולהקפיץ") { onOpenTogether(); onDismiss() }
                null -> DisabledActionRow(Icons.AutoMirrored.Outlined.Send, "העבר · שתף · הקפץ התראה", "צריך להיכנס לחשבון: הגדרות ← חשבון וסנכרון")
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("למחוק את המשימה?") },
            text = { Text("\"${task.title}\" תימחק, וגם התזכורת שלה.") },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; onDelete(); onDismiss() }) {
                    Text("מחיקה", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("ביטול") } },
        )
    }
}

@Composable
private fun ActionRow(icon: ImageVector, label: String, detail: String? = null, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(label, style = MaterialTheme.typography.bodyLarge) },
        supportingContent = detail?.let { { Text(it) } },
        leadingContent = { Icon(icon, contentDescription = null) },
        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier
            .heightIn(min = 56.dp)
            .clickable(onClick = onClick),
    )
}

@Composable
private fun DisabledActionRow(icon: ImageVector, label: String, detail: String) {
    val faded = MaterialTheme.colorScheme.onSurfaceVariant
    ListItem(
        headlineContent = { Text(label, style = MaterialTheme.typography.bodyLarge, color = faded) },
        supportingContent = { Text(detail, color = faded) },
        leadingContent = { Icon(icon, contentDescription = null, tint = faded) },
        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier
            .heightIn(min = 56.dp)
            .semantics(mergeDescendants = true) { disabled() },
    )
}
