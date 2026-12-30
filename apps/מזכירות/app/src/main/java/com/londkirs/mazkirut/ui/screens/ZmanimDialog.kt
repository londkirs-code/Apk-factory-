package com.londkirs.mazkirut.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.londkirs.mazkirut.util.Format
import com.londkirs.mazkirut.util.Holidays
import com.londkirs.mazkirut.util.Place
import com.londkirs.mazkirut.util.Zman
import com.londkirs.mazkirut.util.Zmanim
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/** Today's times of the day, and the coming Shabbat or holiday. Computed offline for the chosen city. */
@Composable
fun ZmanimDialog(place: Place, abroad: Boolean, now: LocalDateTime, onDismiss: () -> Unit) {
    val zone = ZoneId.systemDefault()
    val today = now.toLocalDate()
    val times = Zmanim.day(today, place, zone)
    fun t(x: LocalTime?) = x?.let { Format.time(it.hour * 60 + it.minute) } ?: "—"
    val nextZman = Zman.entries.mapNotNull { z -> z.pick(times)?.let { z to it } }.firstOrNull { it.second.isAfter(now.toLocalTime()) }
    val holy = Holidays.nextHoly(today, abroad)
    val erev = holy.minusDays(1)
    val name = Holidays.yomTov(holy, abroad) ?: "שבת"
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("זמני היום · ${place.name}") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(Format.hebrewDate(Zmanim.hebrewDayOf(now, place, zone)), style = MaterialTheme.typography.titleMedium)
                nextZman?.let { (z, at) ->
                    Text("עכשיו: ${z.label} בעוד ${Format.duration(((at.toSecondOfDay() - now.toLocalTime().toSecondOfDay()) / 60).coerceAtLeast(0))}",
                        style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.primary)
                }
                HorizontalDivider(Modifier.padding(vertical = 6.dp))
                Zman.entries.filter { it != Zman.CANDLES || Holidays.isHoly(today.plusDays(1), abroad) }.forEach { z ->
                    val at = z.pick(times)
                    val isNext = nextZman?.first == z
                    Row(Modifier.fillMaxWidth()) {
                        Text(z.label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f),
                            fontWeight = if (isNext) FontWeight.Bold else null)
                        Text(t(at), style = MaterialTheme.typography.bodyLarge, fontWeight = if (isNext) FontWeight.Bold else null)
                    }
                }
                Row(Modifier.fillMaxWidth()) {
                    Text("רבנו תם (72 דק')", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Text(t(times.tzeitRabbeinuTam), style = MaterialTheme.typography.bodyMedium)
                }
                HorizontalDivider(Modifier.padding(vertical = 6.dp))
                val candles = Zmanim.day(erev, place, zone).candles
                val endDay = Holidays.quietEnds(holy.atTime(12, 0), place, zone, abroad)
                Text("$name הקרוב: כניסה ${Format.date(erev.toEpochDay(), today)} ${t(candles)} · יציאה ${Format.date(endDay.toLocalDate().toEpochDay(), today)} ${Format.time(endDay.hour * 60 + endDay.minute - 5)}",
                    style = MaterialTheme.typography.bodyLarge)
                Text("חישוב בגובה פני הים, כמו ברוב הלוחות. כדאי להשוות פעם אחת ללוח שאתה סומך עליו.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("סגירה") } },
    )
}
