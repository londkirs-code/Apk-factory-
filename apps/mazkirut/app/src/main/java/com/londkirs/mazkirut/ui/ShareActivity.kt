package com.londkirs.mazkirut.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import com.londkirs.mazkirut.app
import com.londkirs.mazkirut.data.model.DrawerItem
import com.londkirs.mazkirut.data.model.DrawerSection
import com.londkirs.mazkirut.data.model.Task
import com.londkirs.mazkirut.ui.components.TaskImages
import com.londkirs.mazkirut.ui.theme.MazkirutTheme
import com.londkirs.mazkirut.withHebrew
import kotlinx.coroutines.launch

/** Text, a link or a photo shared from another app: save it as a task or in the drawer. */
class ShareActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(newBase.withHebrew())
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val shared = intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty().trim()
        val subject = intent.getStringExtra(Intent.EXTRA_SUBJECT).orEmpty().trim()
        val image: Uri? = if (Build.VERSION.SDK_INT >= 33) intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        else @Suppress("DEPRECATION") intent.getParcelableExtra(Intent.EXTRA_STREAM)
        setContent {
            MazkirutTheme(app.settings.value.themeMode) {
                var text by remember { mutableStateOf(listOf(subject, shared).filter { it.isNotEmpty() }.distinct().joinToString("\n")) }
                AlertDialog(
                    onDismissRequest = { finish() },
                    title = { Text("לשמור במזכירות") },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (image != null) Text("תמונה אחת", style = MaterialTheme.typography.bodyMedium)
                            OutlinedTextField(text, { text = it }, label = { Text("מה לשמור") }, modifier = Modifier.fillMaxWidth())
                            Button(onClick = { save(asTask = true, text = text, image = image) }, enabled = text.isNotBlank(), modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                                Text("משימה חדשה")
                            }
                            OutlinedButton(onClick = { save(asTask = false, text = text, image = image) }, enabled = text.isNotBlank() || image != null, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                                Text("למגירה ← מידע")
                            }
                        }
                    },
                    confirmButton = {},
                    dismissButton = { TextButton(onClick = { finish() }) { Text("ביטול") } },
                )
            }
        }
    }

    private fun save(asTask: Boolean, text: String, image: Uri?) {
        lifecycleScope.launch {
            val path = image?.let { TaskImages.importFrom(this@ShareActivity, it) }
            if (asTask) {
                app.repository.save(Task(title = text.lines().first().take(200), note = text.lines().drop(1).joinToString("\n"), imagePath = path))
                Toast.makeText(this@ShareActivity, "נוסף למשימות ✓", Toast.LENGTH_SHORT).show()
            } else {
                app.database.drawerDao().insert(DrawerItem(section = DrawerSection.INFO.name, text = text.ifBlank { "תמונה שמורה" }, imagePath = path))
                Toast.makeText(this@ShareActivity, "נשמר במגירה ← מידע ✓", Toast.LENGTH_SHORT).show()
            }
            finish()
        }
    }
}
