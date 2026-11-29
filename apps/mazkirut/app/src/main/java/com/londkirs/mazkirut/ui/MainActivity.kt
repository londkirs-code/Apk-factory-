package com.londkirs.mazkirut.ui

import com.londkirs.mazkirut.withHebrew
import com.londkirs.mazkirut.ui.screens.MainScreen
import com.londkirs.mazkirut.ui.theme.MazkirutTheme
import com.londkirs.mazkirut.ui.theme.isDark
import com.londkirs.mazkirut.ui.viewmodel.MainViewModel
import android.content.Context
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(newBase.withHebrew())
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val settings by vm.settings.collectAsStateWithLifecycle()
            val dark = isDark(settings.themeMode)
            DisposableEffect(dark) {
                val style = if (dark) SystemBarStyle.dark(Color.TRANSPARENT)
                else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                onDispose { }
            }
            MazkirutTheme(settings.themeMode) {
                MainScreen(vm)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // The user may have just granted exact alarms in system settings.
        vm.rescheduleAll()
    }
}
