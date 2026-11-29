package com.londkirs.barcodia

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.londkirs.barcodia.data.ThemeMode
import com.londkirs.barcodia.ui.AppRoot
import com.londkirs.barcodia.ui.AppViewModel
import com.londkirs.barcodia.ui.Tab
import com.londkirs.barcodia.ui.theme.BarcodiaTheme

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) handleIntent(intent)
        setContent {
            val settings by vm.settingsStore.settings.collectAsState()
            val dark = when (settings.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            DisposableEffect(dark) {
                enableEdgeToEdge(
                    statusBarStyle = if (dark) SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    else SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
                    navigationBarStyle = if (dark) SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    else SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
                )
                onDispose { }
            }
            BarcodiaTheme(settings.themeMode, settings.dynamicColor) {
                AppRoot(vm)
            }
        }
    }

    /** Keypad phones: digits, *, #, soft keys, call and camera keys (see ui/keys/Keypad.kt). */
    override fun onKeyDown(keyCode: Int, event: android.view.KeyEvent): Boolean {
        if (com.londkirs.barcodia.ui.keys.Keypad.onKey(this, vm, keyCode, event)) return true
        return super.onKeyDown(keyCode, event)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        intent ?: return
        when (intent.action) {
            Intent.ACTION_SEND -> {
                val type = intent.type.orEmpty()
                if (type.startsWith("image/")) {
                    @Suppress("DEPRECATION")
                    val uri = intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)
                    if (uri != null) {
                        vm.overlays.removeAll { it is com.londkirs.barcodia.ui.Overlay.Onboarding }
                        vm.tab = Tab.SCAN
                        vm.scanImage(uri)
                    }
                } else if (type.startsWith("text/")) {
                    val text = intent.getStringExtra(Intent.EXTRA_TEXT)?.trim().orEmpty()
                    if (text.isNotEmpty()) vm.editInCreator(text, null)
                }
            }
            ACTION_SCAN -> vm.openScanner()
            ACTION_SCAN_IMAGE -> vm.openScanner(fromGallery = true)
            ACTION_SHOW_CODE -> {
                val id = intent.getLongExtra(EXTRA_ITEM_ID, -1L)
                if (id > 0) vm.showItemWhenLoaded(id) else { vm.overlays.clear(); vm.tab = Tab.CREATE }
            }
            ACTION_CREATE -> { vm.overlays.clear(); vm.tab = Tab.CREATE }
            ACTION_HISTORY -> { vm.overlays.clear(); vm.tab = Tab.HISTORY }
        }
    }

    companion object {
        const val ACTION_SCAN = "com.londkirs.barcodia.SCAN"
        const val ACTION_CREATE = "com.londkirs.barcodia.CREATE"
        const val ACTION_HISTORY = "com.londkirs.barcodia.HISTORY"
        const val ACTION_SCAN_IMAGE = "com.londkirs.barcodia.SCAN_IMAGE"
        const val ACTION_SHOW_CODE = "com.londkirs.barcodia.SHOW_CODE"
        const val EXTRA_ITEM_ID = "item_id"
    }
}
