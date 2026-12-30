package com.londkirs.mazkirut.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PlaylistAdd
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp

/**
 * The fastest way to add: type one line, press Enter, and it is saved.
 * The keyboard stays open, so the next item can be typed right away (a checklist in seconds).
 * Details (note, priority, alert type...) are edited later by tapping the item.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun QuickAddBar(
    text: String,
    onText: (String) -> Unit,
    placeholder: String,
    hint: String?,
    onSubmit: () -> Unit,
    onMic: () -> Unit,
    focusRequester: FocusRequester,
    modifier: Modifier = Modifier,
    onAddGeneral: (() -> Unit)? = null,
    onAddGeneralLongPress: (() -> Unit)? = null,
) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
            if (hint != null) {
                Text(
                    hint,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .padding(horizontal = 12.dp, vertical = 2.dp)
                        .semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {

                TextField(
                    value = text,
                    leadingIcon = {
                        IconButton(onClick = onMic) {
                            Icon(Icons.Outlined.Mic, contentDescription = "הוספה בדיבור")
                        }
                    },
                    onValueChange = { updateChecklistInput(it, onText, onSubmit) },
                    placeholder = { Text(placeholder) },
                    singleLine = true,
                    shape = MaterialTheme.shapes.extraLarge,
                    keyboardOptions = KeyboardOptions(
                        imeAction = ImeAction.Done,
                        capitalization = KeyboardCapitalization.Sentences,
                    ),
                    // Enter saves and keeps the keyboard open for the next item.
                    keyboardActions = checklistKeyboardActions(onSubmit),
                    colors = TextFieldDefaults.colors(
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        disabledIndicatorColor = Color.Transparent,
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(focusRequester)
                        .submitOnEnter(onSubmit),
                )
                if (onAddGeneral != null && text.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .combinedClickable(
                                role = Role.Button,
                                onClick = onAddGeneral,
                                onLongClick = { onAddGeneralLongPress?.invoke() },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Outlined.PlaylistAdd,
                            contentDescription = "שמירה גם במשימות הכלליות; לחיצה ארוכה: שמירה רק במשימות הכלליות",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                FilledIconButton(
                    onClick = onSubmit,
                    enabled = text.isNotBlank(),
                    modifier = Modifier.padding(start = 6.dp),
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = if (onAddGeneral == null) "הוספה" else "הוספה לרשימה היומית")
                }
            }
        }
    }
}
