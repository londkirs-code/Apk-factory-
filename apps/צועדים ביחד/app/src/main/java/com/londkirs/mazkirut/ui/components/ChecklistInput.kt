package com.londkirs.mazkirut.ui.components

import android.view.KeyEvent
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.onPreviewKeyEvent

@Composable
internal fun checklistKeyboardActions(submit: () -> Unit): KeyboardActions {
    val submitLatest by rememberUpdatedState(submit)
    return KeyboardActions(
        onDone = { submitLatest() },
        onGo = { submitLatest() },
        onNext = { submitLatest() },
        onSend = { submitLatest() },
    )
}

internal fun Modifier.submitOnEnter(submit: () -> Unit): Modifier = onPreviewKeyEvent { event ->
    val key = event.nativeKeyEvent
    if (key.keyCode != KeyEvent.KEYCODE_ENTER && key.keyCode != KeyEvent.KEYCODE_NUMPAD_ENTER) {
        return@onPreviewKeyEvent false
    }
    if (key.action == KeyEvent.ACTION_DOWN && key.repeatCount == 0) submit()
    true
}

// Some keyboards commit a trailing line break instead of sending an editor action.
internal fun updateChecklistInput(value: String, update: (String) -> Unit, submit: () -> Unit) {
    val line = value.trimEnd('\r', '\n')
    update(line)
    if (line.length != value.length) submit()
}
