package com.londkirs.mazkirut.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.unit.dp
import com.londkirs.mazkirut.data.local.ListTone

internal val LocalListColors = compositionLocalOf<Map<String,String>> { emptyMap() }

@Composable
internal fun ToneDot(tone: ListTone) {
    Spacer(Modifier.size(12.dp).background(colorResource(tone.accent), CircleShape))
}

@Composable
internal fun ListColorPicker(initial: ListTone, names: Map<String,String>, close: () -> Unit, save: (ListTone,String) -> Unit) {
    var chosen by rememberSaveable { mutableStateOf(initial) }
    var label by rememberSaveable(chosen) { mutableStateOf(names[chosen.name] ?: chosen.label) }
    AlertDialog(onDismissRequest = close, title = { Text("קטגוריית הרשימה") }, text = {
        Column {
            ListTone.entries.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { pair.forEach { tone ->
                    FilterChip(selected = chosen == tone, onClick = { chosen = tone }, label = { Text(names[tone.name] ?: tone.label, maxLines = 1) },
                        leadingIcon = { ToneDot(tone) }, modifier = Modifier.weight(1f))
                } }
            }
            OutlinedTextField(label, { label = it }, singleLine = true, label = { Text("שם הקטגוריה לכל הרשימות בצבע זה") })
        }
    }, confirmButton = { TextButton(onClick = { save(chosen, label.trim().ifEmpty { chosen.label }) }) { Text("שמירה") } },
    dismissButton = { TextButton(onClick = close) { Text("ביטול") } })
}
