package com.londkirs.barcodia.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddBox
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.outlined.AddBox
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.londkirs.barcodia.ui.create.CreateScreen
import com.londkirs.barcodia.ui.guide.AboutScreen
import com.londkirs.barcodia.ui.guide.GuideScreen
import com.londkirs.barcodia.ui.guide.TypeInfoScreen
import com.londkirs.barcodia.ui.history.HistoryScreen
import com.londkirs.barcodia.ui.onboarding.OnboardingScreen
import com.londkirs.barcodia.ui.result.DisplayScreen
import com.londkirs.barcodia.ui.result.ResultScreen
import com.londkirs.barcodia.ui.scan.BatchScreen
import com.londkirs.barcodia.ui.scan.ImageResultsScreen
import com.londkirs.barcodia.ui.scan.ScanScreen
import com.londkirs.barcodia.ui.settings.SettingsScreen

@Suppress("DEPRECATION")
private fun tabIcon(tab: Tab, selected: Boolean): ImageVector = when (tab) {
    Tab.SCAN -> if (selected) Icons.Filled.QrCodeScanner else Icons.Outlined.QrCodeScanner
    Tab.CREATE -> if (selected) Icons.Filled.AddBox else Icons.Outlined.AddBox
    Tab.HISTORY -> if (selected) Icons.Filled.History else Icons.Outlined.History
    Tab.GUIDE -> if (selected) Icons.AutoMirrored.Filled.MenuBook else Icons.AutoMirrored.Outlined.MenuBook
}

@Composable
fun AppRoot(vm: AppViewModel) {
    val settings by vm.settingsStore.settings.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    val top = vm.overlays.lastOrNull()

    LaunchedEffect(vm.message) {
        val m = vm.message ?: return@LaunchedEffect
        vm.message = null
        snackbar.showSnackbar(m)
    }

    BackHandler(enabled = top != null || vm.tab != Tab.SCAN) {
        if (!vm.pop()) vm.tab = Tab.SCAN
    }

    Box(Modifier.fillMaxSize()) {
        val hideMain = top != null
        Scaffold(
            modifier = if (hideMain) Modifier.clearAndSetSemantics { } else Modifier,
            contentWindowInsets = WindowInsets(0),
            bottomBar = {
                NavigationBar {
                    Tab.entries.forEach { t ->
                        val selected = vm.tab == t
                        NavigationBarItem(
                            selected = selected,
                            onClick = { vm.tab = t },
                            icon = { Icon(tabIcon(t, selected), contentDescription = null) },
                            label = { Text(t.label) },
                        )
                    }
                }
            },
            snackbarHost = { if (top == null) SnackbarHost(snackbar) },
        ) { pad ->
            Box(Modifier.fillMaxSize().padding(pad).consumeWindowInsets(pad)) {
                AnimatedContent(
                    targetState = vm.tab,
                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                    label = "tab",
                ) { tab ->
                    when (tab) {
                        Tab.SCAN -> ScanScreen(vm, settings, paused = top != null)
                        Tab.CREATE -> CreateScreen(vm)
                        Tab.HISTORY -> HistoryScreen(vm)
                        Tab.GUIDE -> GuideScreen(vm)
                    }
                }
            }
        }

        AnimatedContent(
            targetState = top,
            transitionSpec = {
                (fadeIn(tween(200)) + slideInHorizontally(tween(220)) { -it / 8 }) togetherWith fadeOut(tween(150))
            },
            label = "overlay",
            contentKey = { it?.let { o -> o::class.simpleName + o.hashCode() } ?: "none" },
        ) { o ->
            if (o != null) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Box(Modifier.fillMaxSize()) {
                        when (o) {
                            is Overlay.Result -> ResultScreen(vm, o.item, o.fresh)
                            is Overlay.Settings -> SettingsScreen(vm)
                            is Overlay.TypeInfo -> TypeInfoScreen(vm, o.type)
                            is Overlay.ImageResults -> ImageResultsScreen(vm, o.hits)
                            is Overlay.Batch -> BatchScreen(vm)
                            is Overlay.Display -> DisplayScreen(vm, o.item)
                            is Overlay.Onboarding -> OnboardingScreen(vm)
                            is Overlay.About -> AboutScreen(vm)
                            is Overlay.Keys -> com.londkirs.barcodia.ui.keys.KeysScreen(vm)
                        }
                        SnackbarHost(snackbar, Modifier.align(androidx.compose.ui.Alignment.BottomCenter).padding(bottom = 90.dp))
                    }
                }
            }
        }
    }
}
