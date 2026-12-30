package com.londkirs.mazkirut.ui

import com.londkirs.mazkirut.withHebrew
import com.londkirs.mazkirut.ui.screens.MainScreen
import com.londkirs.mazkirut.ui.theme.MazkirutTheme
import com.londkirs.mazkirut.ui.theme.isDark
import com.londkirs.mazkirut.ui.viewmodel.MainViewModel
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()
    private var locked by androidx.compose.runtime.mutableStateOf(false)
    private var leftAt = 0L

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(newBase.withHebrew())
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        locked = savedInstanceState?.getBoolean("locked") ?: (vm.settings.value.lockHash != null)
        handleIntent(intent)
        enableEdgeToEdge()
        setContent {
            val settings by vm.settings.collectAsStateWithLifecycle()
            val dark = isDark(settings.themeMode, settings.placeName)
            DisposableEffect(dark) {
                val style = if (dark) SystemBarStyle.dark(Color.TRANSPARENT)
                else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                onDispose { }
            }
            MazkirutTheme(settings) {
                val hash = settings.lockHash
                val salt = settings.lockSalt
                if (locked && hash != null && salt != null) LockScreen(salt, hash) { locked = false }
                else MainScreen(vm)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent?.action == "com.londkirs.mazkirut.MEAT") {
            com.londkirs.mazkirut.receiver.MeatReceiver.start(this)
            android.widget.Toast.makeText(this, "בשרי. אודיע כשתהיה חלבי", android.widget.Toast.LENGTH_SHORT).show()
        }
        val id = intent?.getLongExtra(EXTRA_OPEN_TASK, -1L) ?: -1L
        if (id > 0) vm.requestOpenTask(id)
        intent?.getStringExtra(EXTRA_RITUAL)?.let { name ->
            com.londkirs.mazkirut.alarm.Ritual.entries.firstOrNull { it.name == name }?.let { vm.openRitual(it) }
        }
    }

    companion object {
        private const val EXTRA_OPEN_TASK = "openTask"
        private const val EXTRA_RITUAL = "ritual"

        fun openRitual(context: Context, ritual: com.londkirs.mazkirut.alarm.Ritual): Intent =
            Intent(context, MainActivity::class.java)
                .putExtra(EXTRA_RITUAL, ritual.name)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)

        /** Opens the app straight into the details of one task. */
        fun openTask(context: Context, taskId: Long): Intent =
            Intent(context, MainActivity::class.java)
                .putExtra(EXTRA_OPEN_TASK, taskId)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean("locked", locked)
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) leftAt = System.currentTimeMillis()
    }

    override fun onStart() {
        super.onStart()
        val s = vm.settings.value
        if (s.lockHash != null && leftAt > 0 && System.currentTimeMillis() - leftAt >= s.lockAfterMin * 60_000L) locked = true
    }

    override fun onResume() {
        super.onResume()
        // The user may have just granted exact alarms in system settings.
        vm.rescheduleAll()
    }
}
