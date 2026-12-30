package com.londkirs.mazkirut.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.londkirs.mazkirut.app
import com.londkirs.mazkirut.receiver.FocusCardReceiver
import com.londkirs.mazkirut.ui.theme.MazkirutTheme
import com.londkirs.mazkirut.withHebrew

/** "כרטיס מיקוד" as a small card over the app the user is in (needs "הצגה מעל אפליקציות"). */
class FocusCardActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(newBase.withHebrew())
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val text = intent.getStringExtra(EXTRA_TEXT).orEmpty()
        val next = intent.getStringExtra(EXTRA_NEXT)
        setContent {
            MazkirutTheme(app.settings.value) {
                Card(
                    modifier = Modifier.fillMaxWidth().padding(8.dp),
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    Column(
                        Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text("🎯", fontSize = 44.sp)
                        Text(
                            "זה המקום שבו רצית להיות?", style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center,
                            modifier = Modifier.semantics { heading() },
                        )
                        Text(text, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
                        if (next != null) Text("הבא בתור: $next", style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                        Button(onClick = { open() }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                            Text(if (next != null) "לעבור למשימה" else "לפתוח את צועדים ביחד")
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { answer(FocusCardReceiver.ACTION_SNOOZE) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("עוד רבע שעה") }
                            OutlinedButton(onClick = { answer(FocusCardReceiver.ACTION_OK) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("אני בסדר") }
                        }
                    }
                }
            }
        }
    }

    private fun open() {
        sendBroadcast(Intent(this, FocusCardReceiver::class.java).setAction(FocusCardReceiver.ACTION_OK))
        startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP))
        finish()
    }

    private fun answer(action: String) {
        sendBroadcast(Intent(this, FocusCardReceiver::class.java).setAction(action))
        finish()
    }

    companion object {
        private const val EXTRA_TEXT = "text"
        private const val EXTRA_NEXT = "next"

        fun intent(context: Context, text: String, next: String?): Intent =
            Intent(context, FocusCardActivity::class.java).putExtra(EXTRA_TEXT, text).putExtra(EXTRA_NEXT, next)
    }
}
