package com.londkirs.barcodia.ui.guide

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.londkirs.barcodia.core.BarcodeStyle
import com.londkirs.barcodia.model.BarcodeType
import com.londkirs.barcodia.ui.AppViewModel
import com.londkirs.barcodia.ui.Tab
import com.londkirs.barcodia.ui.components.AppTopBar
import com.londkirs.barcodia.ui.components.BarcodeCard
import com.londkirs.barcodia.ui.components.IconBadge
import com.londkirs.barcodia.ui.components.SectionTitle
import com.londkirs.barcodia.ui.components.rememberBarcodeBitmap
import com.londkirs.barcodia.ui.components.typeIcon

@Composable
fun TypeInfoScreen(vm: AppViewModel, type: BarcodeType) {
    Scaffold(topBar = { AppTopBar(type.hebName, onBack = { vm.pop() }) }) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(horizontal = 18.dp).navigationBarsPadding(),
        ) {
            androidx.compose.foundation.layout.Row(verticalAlignment = Alignment.CenterVertically) {
                IconBadge(typeIcon(type), size = 56)
                Spacer(Modifier.size(14.dp))
                Column {
                    Text(type.title, style = MaterialTheme.typography.titleLarge)
                    Text(
                        "${type.category.label} · ${if (type.canCreate) "סריקה ויצירה" else "סריקה בלבד"}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(type.summary, style = MaterialTheme.typography.titleMedium)

            if (type.canCreate && type.example.isNotEmpty()) {
                Spacer(Modifier.height(16.dp))
                val rendered = rememberBarcodeBitmap(type, type.example, BarcodeStyle(), 800)
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    BarcodeCard(rendered, "דוגמה ל־${type.hebName}", maxWidth = 300)
                }
                Text(
                    "דוגמה: ${type.example}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                )
            }

            Spacer(Modifier.height(12.dp))
            InfoBlock("מה זה?", type.description)
            InfoBlock("כמה מידע נכנס?", type.capacity)
            InfoBlock("איפה משתמשים בו?", type.usage)
            if (type.canCreate) InfoBlock("מה אפשר להזין?", type.inputHint)
            InfoBlock("${type.category.label} — מה זה אומר?", type.category.explain)

            if (type.canCreate) {
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        vm.setType(type)
                        vm.overlays.clear()
                        vm.tab = Tab.CREATE
                    },
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                ) {
                    Icon(Icons.Filled.AddCircle, null)
                    Spacer(Modifier.size(8.dp))
                    Text("יצירת ${type.hebName}")
                }
            } else {
                Spacer(Modifier.height(8.dp))
                Text(
                    "את הסוג הזה האפליקציה יודעת לסרוק ולפענח, אבל לא ליצור — הוא נוצר בדרך כלל במערכות ייעודיות.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
private fun InfoBlock(title: String, text: String) {
    if (text.isBlank()) return
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
    ) {
        Column(Modifier.padding(14.dp)) {
            SectionTitle(title)
            Text(text, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
