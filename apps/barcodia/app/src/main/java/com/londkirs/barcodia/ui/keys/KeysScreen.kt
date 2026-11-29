package com.londkirs.barcodia.ui.keys

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.londkirs.barcodia.ui.AppViewModel
import com.londkirs.barcodia.ui.components.AppTopBar
import com.londkirs.barcodia.ui.components.SectionTitle

/** Reference of every keypad shortcut — opened with 0, the left soft key or Menu. */
@Composable
fun KeysScreen(vm: AppViewModel) {
    Scaffold(topBar = { AppTopBar("קיצורי מקשים", onBack = { vm.pop() }) }) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).navigationBarsPadding(),
        ) {
            Text(
                "בטלפון מקשים אפשר לעשות הכול בלי מסך מגע: החיצים עוברים בין הכפתורים, ומקש האישור לוחץ. " +
                    "המקשים הבאים פועלים מכל מקום (חוץ מבזמן הקלדה בשדה טקסט).",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Group("בכל מקום", Keypad.global)
            Group("במסך הסריקה", Keypad.scanner)
            Group("במסך היצירה", Keypad.create)
            Group("במסך תוצאה", Keypad.result)
            Group("מקשי הפעולה", Keypad.actionKeys)
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun Group(title: String, keys: List<KeyHint>) {
    SectionTitle(title, Modifier.padding(top = 10.dp))
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        keys.forEachIndexed { i, k ->
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp).semantics(mergeDescendants = true) {},
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.widthIn(min = 44.dp).background(MaterialTheme.colorScheme.primary, RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        k.key, color = MaterialTheme.colorScheme.onPrimary,
                        style = if (k.key.length <= 2) MaterialTheme.typography.titleMedium else MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                    )
                }
                Spacer(Modifier.size(12.dp))
                Text(k.action, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            }
            if (i < keys.lastIndex) HorizontalDivider(Modifier.padding(horizontal = 12.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        }
    }
}
