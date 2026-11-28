package com.londkirs.mazkirut.ui

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.londkirs.mazkirut.data.AlertType
import com.londkirs.mazkirut.data.Task
import com.londkirs.mazkirut.reminders.Need
import com.londkirs.mazkirut.reminders.Permissions
import kotlinx.coroutines.launch

private enum class Tab(val label: String, val icon: ImageVector) {
    TODAY("היום", Icons.Outlined.WbSunny),
    TASKS("משימות", Icons.Outlined.TaskAlt),
    TOGETHER("ביחד", Icons.Outlined.Groups),
    SETTINGS("הגדרות", Icons.Outlined.Settings),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(vm: MainViewModel) {
    val context = LocalContext.current
    val tasks by vm.tasks.collectAsStateWithLifecycle()
    val lists by vm.lists.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val now by vm.now.collectAsStateWithLifecycle()
    val needs by vm.pendingNeeds.collectAsStateWithLifecycle()

    var tabIndex by rememberSaveable { mutableIntStateOf(0) }
    val tab = Tab.entries[tabIndex]
    var editing by remember { mutableStateOf<Task?>(null) }
    var actionsFor by remember { mutableStateOf<Task?>(null) }
    var showLists by remember { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var filter by remember { mutableStateOf<ListFilter>(ListFilter.All) }
    var showDone by rememberSaveable { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    fun toast(message: String) {
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            snackbar.showSnackbar(message)
        }
    }

    val callbacks = TaskRowCallbacks(
        onToggleDone = { task, done ->
            vm.setDone(task, done)
            if (done) scope.launch {
                snackbar.currentSnackbarData?.dismiss()
                val result = snackbar.showSnackbar("\"${task.title}\" סומנה כבוצעה", actionLabel = "ביטול", duration = SnackbarDuration.Short)
                if (result == SnackbarResult.ActionPerformed) vm.setDone(task, false)
            }
        },
        onOpen = { editing = it },
        onActions = { actionsFor = it },
    )

    val current = editing
    if (current != null) {
        TaskEditor(
            initial = current,
            lists = lists,
            onSave = { vm.save(it); editing = null },
            onDelete = { vm.delete(it); editing = null; toast("המשימה נמחקה") },
            onClose = { editing = null },
        )
    } else {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(if (tab == Tab.TOGETHER) "ביחד" else tab.label) },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                )
            },
            bottomBar = {
                NavigationBar {
                    Tab.entries.forEachIndexed { index, t ->
                        NavigationBarItem(
                            selected = index == tabIndex,
                            onClick = { tabIndex = index },
                            // The visible label names the tab for TalkBack, so the icon itself is not read twice.
                            icon = { Icon(t.icon, contentDescription = null) },
                            label = { Text(t.label) },
                        )
                    }
                }
            },
            floatingActionButton = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SmallFloatingActionButton(
                        onClick = { toast("הוספה בדיבור תגיע בקרוב") },
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Icon(Icons.Outlined.Mic, contentDescription = "הוספה בדיבור (בקרוב)")
                    }
                    FloatingActionButton(
                        onClick = {
                            editing = vm.newTask(
                                dueToday = tab == Tab.TODAY,
                                listId = (filter as? ListFilter.OfList)?.id?.takeIf { tab == Tab.TASKS },
                            )
                        },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = "הוספת משימה")
                    }
                }
            },
            snackbarHost = { SnackbarHost(snackbar) },
        ) { inner ->
            val dir = LocalLayoutDirection.current
            val padding = PaddingValues(
                start = inner.calculateStartPadding(dir) + 16.dp,
                end = inner.calculateEndPadding(dir) + 16.dp,
                top = inner.calculateTopPadding(),
                // Leave room so the last item is never hidden behind the ➕ and 🎤 buttons.
                bottom = inner.calculateBottomPadding() + 140.dp,
            )
            val listMap = lists.associateBy { it.id }
            when (tab) {
                Tab.TODAY -> TodayScreen(tasks, listMap, now, callbacks, padding)
                Tab.TASKS -> TasksScreen(
                    tasks = tasks, lists = lists, now = now,
                    query = query, onQuery = { query = it },
                    filter = filter, onFilter = { filter = it },
                    showDone = showDone, onShowDone = { showDone = it },
                    onManageLists = { showLists = true },
                    callbacks = callbacks, contentPadding = padding,
                )
                Tab.TOGETHER -> TogetherScreen(padding)
                Tab.SETTINGS -> SettingsScreen(
                    settings = settings,
                    onUpdate = { vm.updateSettings(it) },
                    onManageLists = { showLists = true },
                    onTestNotification = { type ->
                        if (vm.sendTestNotification(type)) {
                            toast(
                                if (type == AlertType.FULL_SCREEN || type == AlertType.ALARM)
                                    "נשלחה התראת בדיקה. כשהטלפון נעול או שהמסך כבוי, היא נפתחת על כל המסך."
                                else "נשלחה התראת בדיקה"
                            )
                        }
                    },
                    onFixPermission = { need -> openSettings(context, need) },
                    contentPadding = padding,
                )
            }
        }
    }

    actionsFor?.let { task ->
        TaskActionsSheet(
            task = task,
            onDismiss = { actionsFor = null },
            onToggleDone = { callbacks.onToggleDone(task, !task.done) },
            onSnooze10 = { vm.snooze10(task); toast("נדחתה ב־10 דקות") },
            onTomorrow = { vm.snoozeTomorrow(task); toast("הועברה למחר") },
            onEdit = { editing = task },
            onDelete = { vm.delete(task); toast("המשימה נמחקה") },
        )
    }

    if (showLists) {
        ListsDialog(
            lists = lists,
            tasks = tasks,
            onAdd = vm::addList,
            onRename = vm::renameList,
            onDelete = { list ->
                vm.deleteList(list)
                if (filter == ListFilter.OfList(list.id)) filter = ListFilter.All
            },
            onDismiss = { showLists = false },
        )
    }

    PermissionPrompt(needs.firstOrNull(), onHandled = vm::needHandled)
}

/** Explains one missing permission in plain words, then asks the system for it. */
@Composable
private fun PermissionPrompt(need: Need?, onHandled: (Need, Boolean) -> Unit) {
    val context = LocalContext.current
    val notificationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        onHandled(Need.NOTIFICATIONS, !granted)
    }
    if (need == null) return
    AlertDialog(
        onDismissRequest = { onHandled(need, true) },
        title = { Text(needTitle(need)) },
        text = { Text(needExplanation(need)) },
        confirmButton = {
            TextButton(onClick = {
                val runtimeMissing = Build.VERSION.SDK_INT >= 33 &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                if (need == Need.NOTIFICATIONS && runtimeMissing) {
                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    openSettings(context, need)
                    onHandled(need, false)
                }
            }) { Text(if (need == Need.NOTIFICATIONS) "אישור" else "פתיחת ההגדרות") }
        },
        dismissButton = { TextButton(onClick = { onHandled(need, true) }) { Text("לא עכשיו") } },
    )
}

private fun openSettings(context: Context, need: Need) {
    try {
        context.startActivity(Permissions.settingsIntent(context, need))
    } catch (e: ActivityNotFoundException) {
        context.startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + context.packageName))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}
