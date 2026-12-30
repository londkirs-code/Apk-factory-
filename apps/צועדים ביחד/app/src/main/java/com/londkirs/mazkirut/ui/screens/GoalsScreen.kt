package com.londkirs.mazkirut.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Landscape
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

enum class GoalsRoom(val title: String) { HABITS("הרגלים"), SCHEDULE("סדר יום"), PROJECTS("פרויקטים"), PROGRESS("התקדמות"), ALARMS("שעונים מעוררים"), COACH("המאמן") }

/** "יעדים": where the bigger things live. */
@Composable
fun GoalsHub(tools: Set<String>, habitsSummary: String, scheduleSummary: String, projectsSummary: String, onOpen: (GoalsRoom) -> Unit, contentPadding: PaddingValues) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            "לאן אתה הולך, ואיך זה מתקדם.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp),
        )
        if (tools.none { it in setOf("HABITS", "SCHEDULE", "PROJECTS", "PROGRESS") }) {
            Text("הכלים כאן כבויים, חוץ מהמאמן. אפשר להדליק אותם בהגדרות ← כלים נוספים.", style = MaterialTheme.typography.bodyLarge)
        }
        if ("HABITS" in tools) RoomCard(Icons.Outlined.Spa, "הרגלים", habitsSummary.ifEmpty { "מסלולים: מטרה ו\"למה\", וצעדים קטנים כל יום, עם רצף" }) { onOpen(GoalsRoom.HABITS) }
        if ("SCHEDULE" in tools) RoomCard(Icons.Outlined.Schedule, "סדר יום", scheduleSummary.ifEmpty { "שאלות קצרות, ואז מבנה ליום ושיבוץ משימות בזמן הפנוי" }) { onOpen(GoalsRoom.SCHEDULE) }
        if ("PROJECTS" in tools) RoomCard(Icons.Outlined.Landscape, "פרויקטים", projectsSummary.ifEmpty { "מטרות גדולות, צעד אחד בכל פעם" }) { onOpen(GoalsRoom.PROJECTS) }
        if ("PROGRESS" in tools) RoomCard(Icons.Outlined.Insights, "התקדמות", "מה הצלחת השבוע, ומה עובד לך עם תזכורות") { onOpen(GoalsRoom.PROGRESS) }
        RoomCard(Icons.Outlined.Alarm, "שעונים מעוררים", "יצירה וניהול דרך אפליקציית השעון של המכשיר") { onOpen(GoalsRoom.ALARMS) }
        RoomCard(Icons.Outlined.Forum, "המאמן", "שיחה קצרה על הרגלים וצעדים קטנים, ותשובות מהירות: מה היום, מה לקנות, מי חייב לי") { onOpen(GoalsRoom.COACH) }
    }
}

@Composable
private fun RoomCard(icon: ImageVector, title: String, detail: String, enabled: Boolean = true, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Card(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerLowest),
        border = BorderStroke(1.dp, colors.outlineVariant),
    ) {
        Row(Modifier.fillMaxWidth().heightIn(min = 80.dp).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = CircleShape, color = colors.primaryContainer, modifier = Modifier.size(48.dp)) {
                Box(contentAlignment = Alignment.Center) { Icon(icon, contentDescription = null, tint = colors.onPrimaryContainer) }
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = if (enabled) colors.onSurface else colors.onSurfaceVariant)
                Text(detail, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
            }
        }
    }
}
