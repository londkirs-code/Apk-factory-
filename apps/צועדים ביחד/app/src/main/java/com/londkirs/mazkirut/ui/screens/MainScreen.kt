package com.londkirs.mazkirut.ui.screens

import com.londkirs.mazkirut.data.local.*
import com.londkirs.mazkirut.widget.ListWidget
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.ui.res.colorResource
import androidx.compose.runtime.CompositionLocalProvider
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Mic
import com.londkirs.mazkirut.app
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.londkirs.mazkirut.data.model.AlertType
import com.londkirs.mazkirut.data.model.HomeTile
import com.londkirs.mazkirut.data.model.ListKind
import com.londkirs.mazkirut.data.model.Series
import com.londkirs.mazkirut.data.model.Task
import com.londkirs.mazkirut.data.model.TaskList
import com.londkirs.mazkirut.ui.components.QuickAddBar
import com.londkirs.mazkirut.ui.screens.AlarmClocksScreen
import com.londkirs.mazkirut.ui.dialogs.PermissionPrompt
import com.londkirs.mazkirut.ui.dialogs.TaskActionsSheet
import com.londkirs.mazkirut.ui.dialogs.openSettings
import com.londkirs.mazkirut.ui.viewmodel.MainViewModel
import com.londkirs.mazkirut.util.Format
import com.londkirs.mazkirut.util.QuickParse
import com.londkirs.mazkirut.util.ShoppingCategories
import kotlinx.coroutines.launch
import java.time.LocalDateTime

private enum class Tab(val label: String, val icon: ImageVector) {
    TODAY("בית", Icons.Outlined.Home),
    TASKS("משימות", Icons.Outlined.TaskAlt),
    DRAWER("מגירה", Icons.Outlined.Inbox),
    GOALS("יעדים", Icons.Outlined.TrackChanges),
    TOGETHER("ביחד", Icons.Outlined.Groups),
    SETTINGS("הגדרות", Icons.Outlined.Settings),
    UNPACK("לפרוק", Icons.Outlined.Psychology);

    /** Opened from the top bar, not shown in the bottom bar. */
    val overlay: Boolean get() = this == SETTINGS || this == UNPACK
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MainScreen(vm: MainViewModel) {
    val colorsDao = LocalContext.current.app.database.listColorsDao()
    val assignments by remember(colorsDao) { colorsDao.assignments() }.collectAsStateWithLifecycle(emptyList())
    val colors = remember(assignments) { assignments.associate { it.listKey to it.tone } }
    CompositionLocalProvider(LocalListColors provides colors) { MainContent(vm, colorsDao) }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun MainContent(vm: MainViewModel, colorsDao: ListColorsDao) {
    val context = LocalContext.current
    val view = LocalView.current
    val tasks by vm.tasks.collectAsStateWithLifecycle()
    val lists by vm.lists.collectAsStateWithLifecycle()
    val history by vm.shoppingHistory.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val now by vm.now.collectAsStateWithLifecycle()
    val needs by vm.pendingNeeds.collectAsStateWithLifecycle()
    val seriesList by vm.series.collectAsStateWithLifecycle()
    val openTaskRequest by vm.openTask.collectAsStateWithLifecycle()
    val habits by vm.habits.collectAsStateWithLifecycle()
    val tracks by vm.tracks.collectAsStateWithLifecycle()
    val habitLogs by vm.habitLogs.collectAsStateWithLifecycle()
    val blocks by vm.blocks.collectAsStateWithLifecycle()
    val ritual by vm.ritual.collectAsStateWithLifecycle()
    val projects by vm.projects.collectAsStateWithLifecycle()
    val drawerItems by vm.drawer.collectAsStateWithLifecycle()
    var drawerSection by rememberSaveable { mutableStateOf<com.londkirs.mazkirut.data.model.DrawerSection?>(com.londkirs.mazkirut.data.model.DrawerSection.PEOPLE) }
    var tabBeforeSettings by rememberSaveable { mutableIntStateOf(0) }
    var searching by rememberSaveable { mutableStateOf(false) }
    val pendingDrafts by context.app.unpack.drafts.collectAsStateWithLifecycle(initialValue = emptyList())
    val events by vm.events.collectAsStateWithLifecycle()
    var focusStepId by rememberSaveable { mutableStateOf<Long?>(null) }
    var goalsRoom by rememberSaveable { mutableStateOf<GoalsRoom?>(null) }
    androidx.compose.runtime.SideEffect { Format.showHebrewForFarDates = settings.hebrewDates }

    var tabIndex by rememberSaveable { mutableIntStateOf(0) }
    val tab = Tab.entries[tabIndex]
    /** Open list in the "משימות" tab: null = all cards, INBOX_LIST = "המשימות שלי", else a list id. */
    var openList by rememberSaveable { mutableStateOf<Long?>(null) }
    var editing by remember { mutableStateOf<Task?>(null) }
    var editingSeries by remember { mutableStateOf<Series?>(null) }
    var convertingFrom by remember { mutableStateOf<Task?>(null) }
    var actionsFor by remember { mutableStateOf<Task?>(null) }
    var newListDialog by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf<TaskList?>(null) }
    var deleting by remember { mutableStateOf<TaskList?>(null) }
    var confirmClear by remember { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var quickText by rememberSaveable { mutableStateOf("") }
    var voiceOpen by rememberSaveable { mutableStateOf(false) }
    var focusQuickAdd by remember { mutableIntStateOf(0) }
    val quickFocus = remember { FocusRequester() }
    val snackbar = remember { SnackbarHostState() }
    val user by vm.user.collectAsStateWithLifecycle()
    val allPeople by vm.people.collectAsStateWithLifecycle()
    val connectedPeople = remember(allPeople) { allPeople.filter { it.status == com.londkirs.mazkirut.data.model.PersonStatus.ACCEPTED.name } }
    var personFor by remember { mutableStateOf<Pair<Task, PersonAction>?>(null) }
    var nudgeTo by remember { mutableStateOf<Pair<Task, com.londkirs.mazkirut.data.model.Person>?>(null) }
    var sharingList by remember { mutableStateOf<TaskList?>(null) }
    val scope = rememberCoroutineScope()
    val dao = remember { context.app.database.archiveDao() }
    val placementRows by remember(dao) { dao.places() }.collectAsStateWithLifecycle(emptyList())
    val folders by remember(dao) { dao.folders() }.collectAsStateWithLifecycle(emptyList())
    val places = remember(placementRows) { placementRows.associate { it.listKey to it.folder } }
    val daily by vm.dailyEntries.collectAsStateWithLifecycle()
    val nameRows by remember(colorsDao) { colorsDao.names() }.collectAsStateWithLifecycle(emptyList())
    val names = remember(nameRows) { nameRows.associate { it.tone to it.label } }
    val colors = LocalListColors.current
    var coloring by rememberSaveable { mutableStateOf<String?>(null) }
    val todayDay = com.londkirs.mazkirut.util.DayClock.logicalToday(now, settings.dayEndsHour).toEpochDay()
    val todayKey = "day/$todayDay"
    var selectedDay by rememberSaveable { mutableStateOf(todayDay) }
    val isDaily = tab == Tab.TASKS && openList == -3L
    val catalog = remember(lists, tasks, daily) { checklistCatalog(lists, tasks, daily) }
    val millis = now.atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
    val archived = catalog.filter { it.key in places || it.expired(millis) }
    val archivedKeys = archived.mapTo(hashSetOf()) { it.key }
    val active = catalog.filterNot { it.key in archivedKeys }.toMutableList()
    if (todayKey !in places && catalog.none { it.key == todayKey }) active.add(0, SavedChecklist(todayKey, dailyTitle(todayDay), emptyList()))
    active.sortBy { when { it.key == todayKey -> 0; it.key == "inbox" -> 1; it.key.startsWith("day/") -> 2; else -> 3 } }
    var showArchive by rememberSaveable { mutableStateOf(false) }
    if (showArchive && tab == Tab.TASKS) {
        ListArchiveScreen(archived, places, folders.map { it.name },
            { coloring = it }, dao, millis, { showArchive = false }, { list, item ->
                if (list.key.startsWith("day/")) vm.setDailyDone(item.id, !item.done)
                else tasks.firstOrNull { it.id == item.id }?.let { vm.setDone(it, !item.done) }
            })
    }

    coloring?.let { key ->
        ListColorPicker(listTone(key, colors), names, { coloring = null }) { tone, label ->
            scope.launch {
                colorsDao.assign(ListColor(key, tone.name))
                if (label != (names[tone.name] ?: tone.label)) colorsDao.rename(CategoryName(tone.name, label))
            }
            coloring = null
        }
    }

    // A notification or the "אני תקוע" screen asked to open a task.
    LaunchedEffect(openTaskRequest, tasks) {
        val id = openTaskRequest ?: return@LaunchedEffect
        tasks.firstOrNull { it.id == id }?.let { editing = it; vm.openTaskHandled() }
    }

    fun openRecurring(task: Task) {
        val existing = task.seriesId?.let { id -> seriesList.firstOrNull { it.id == id } }
        if (existing != null) {
            editingSeries = existing
            convertingFrom = null
        } else {
            val start = task.dueDate ?: java.time.LocalDate.now().toEpochDay()
            editingSeries = Series(
                title = task.title, note = task.note, listId = task.listId, priority = task.priority,
                alertType = task.alertType, kind = com.londkirs.mazkirut.util.RepeatKind.DAILY.name,
                times = (task.dueTime ?: (8 * 60)).toString(), startDay = start,
            )
            convertingFrom = task
        }
    }

    val isSeries = openList == SERIES_LIST
    val isInbox = openList == INBOX_LIST
    /** Real list id of the open list, or null for "המשימות שלי" / no list open. */
    val openListId: Long? = openList?.takeIf { it > 0L }
    val currentList: TaskList? = openListId?.let { id -> lists.firstOrNull { it.id == id } }
    val inDetail = tab == Tab.TASKS && openList != null
    val kind = currentList?.listKind ?: ListKind.LIST
    val targetListId: Long? = if (tab == Tab.TASKS) openListId else null
    val listMap = lists.associateBy { it.id }
    val openItems: List<Task> = when {
        isInbox -> tasks.filter { it.listId == null || it.listId !in listMap }
        openListId != null -> tasks.filter { it.listId == openListId }
        else -> emptyList()
    }

    fun toast(message: String) {
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            snackbar.showSnackbar(message)
        }
    }

    var savingDaily by remember { mutableStateOf(false) }

    // Long-pressing the general-list button creates a normal task only.
    // It deliberately bypasses addDaily(), so no DailyEntry is created.
    fun submitGeneralOnly() {
        val input = quickText
        if (input.isBlank()) return
        val added = vm.quickAdd(input, null, ListKind.LIST, dueTodayByDefault = false) ?: return
        if (quickText == input) quickText = ""
        @Suppress("DEPRECATION")
        view.announceForAccessibility("נוסף למשימות הכלליות בלבד: $added")
        toast("נשמר במשימות הכלליות בלבד")
    }

    fun submitQuickAdd(alsoGeneral: Boolean = false) {
        if (tab == Tab.TODAY || isDaily) {
            val input = quickText
            if (input.isBlank() || savingDaily) return
            savingDaily = true
            scope.launch {
                try {
                    vm.addDaily(input, alsoGeneral, if (isDaily) selectedDay else null)
                    if (quickText == input) quickText = ""
                    val day = if (isDaily) selectedDay else com.londkirs.mazkirut.util.DayClock.logicalToday(LocalDateTime.now(), settings.dayEndsHour).toEpochDay()
                    val location = if ("day/$day" in places) "ברשימה היומית שבארכיון" else "ברשימה היומית"
                    toast("נשמר $location" + if (alsoGeneral) " ובמשימות הכלליות" else "")
                } catch (e: android.database.sqlite.SQLiteException) {
                    toast("השמירה נכשלה. אפשר לנסות שוב")
                } finally {
                    savingDaily = false
                }
            }
            return
        }
        if (tab == Tab.DRAWER) {
            val landed = vm.addDrawer(quickText, drawerSection ?: com.londkirs.mazkirut.data.model.DrawerSection.IDEA) ?: return
            if (drawerSection != landed) drawerSection = landed
            @Suppress("DEPRECATION")
            view.announceForAccessibility("נשמר במגירה: ${landed.label}")
            quickText = ""
            return
        }
        val added = vm.quickAdd(quickText, targetListId, kind, dueTodayByDefault = tab == Tab.TODAY) ?: return
        quickText = ""
        @Suppress("DEPRECATION")
        view.announceForAccessibility("נוסף: $added")
    }

    if (voiceOpen) {
        com.londkirs.mazkirut.ui.components.VoiceDialog(
            settings = settings,
            onUpdate = vm::updateSettings,
            onAdd = { spoken -> voiceOpen = false; quickText = spoken; submitQuickAdd() },
            onEdit = { spoken -> voiceOpen = false; quickText = spoken; focusQuickAdd++ },
            onDismiss = { voiceOpen = false },
        )
    }

    LaunchedEffect(focusQuickAdd) {
        if (focusQuickAdd > 0) runCatching { quickFocus.requestFocus() }
    }

    val callbacks = TaskRowCallbacks(
        onToggleDone = { task, done ->
            vm.setDone(task, done)
            if (done && task.quantity.isEmpty() && currentList?.listKind != ListKind.SHOPPING) scope.launch {
                snackbar.currentSnackbarData?.dismiss()
                val word = if (settings.encouragement) " · " + doneWord(task, tasks) else ""
                val result = snackbar.showSnackbar("\"${task.title}\" בוצעה$word", actionLabel = "ביטול", duration = SnackbarDuration.Short)
                if (result == SnackbarResult.ActionPerformed) vm.setDone(task, false)
            }
        },
        onOpen = { editing = it },
        onActions = { actionsFor = it },
        onSaveTarget = { t, number -> vm.saveActionTarget(t, number) },
    )

    BackHandler(enabled = editing == null && inDetail) { openList = null }
    val inRoom = tab == Tab.GOALS && goalsRoom != null
    BackHandler(enabled = editing == null && inRoom) { goalsRoom = null }
    BackHandler(enabled = tab == Tab.UNPACK) { tabIndex = tabBeforeSettings }

    val currentSeries = editingSeries
    val current = editing
    val currentRitual = ritual
    val focusStep = focusStepId?.let { id -> tasks.firstOrNull { it.id == id } }
    if (!settings.onboarded) {
        OnboardingScreen { chosen -> vm.updateSettings { it.copy(onboarded = true, tools = chosen) } }
    } else if (focusStep != null && settings.focusUntil > 0L) {
        FocusScreen(
            step = focusStep, until = settings.focusUntil,
            onDone = { vm.setDone(focusStep, true); vm.stopFocus(); focusStepId = null; toast("כל הכבוד! ✓") },
            onMore = { vm.startFocus(25) },
            onStop = { vm.stopFocus(); focusStepId = null },
        )
    } else if (currentRitual != null) {
        RitualScreen(
            ritual = currentRitual, tasks = tasks, habits = habits, habitLogs = habitLogs, now = now,
            onChoice = { t, c ->
                when (c) {
                    RitualChoice.KEEP -> Unit
                    RitualChoice.LESS -> vm.lessUrgent(t)
                    RitualChoice.TOMORROW -> vm.snoozeTomorrow(t)
                    RitualChoice.DROP -> vm.dismiss(t)
                }
            },
            onClose = { vm.closeRitual() },
        )
    } else if (currentSeries != null) {
        SeriesEditorScreen(
            initial = currentSeries,
            onSave = { s ->
                vm.saveSeries(s, convertingFrom)
                editingSeries = null; convertingFrom = null; editing = null
                toast("התזכורת החוזרת נשמרה")
            },
            onClose = { editingSeries = null; convertingFrom = null },
        )
    } else if (current != null) {
        val events by remember(current.id) {
            if (current.id == 0L) kotlinx.coroutines.flow.flowOf(emptyList()) else vm.eventsFor(current.id)
        }.collectAsStateWithLifecycle(emptyList())
        TaskEditor(
            initial = current,
            history = remember(current, events) { com.londkirs.mazkirut.util.TaskHistory.lines(current, events) },
            lists = lists,
            onSave = { vm.save(it); editing = null },
            onDelete = { vm.delete(it); editing = null; toast("נמחק") },
            onClose = { editing = null },
            onRecurring = { openRecurring(it) },
        )
    } else {
        val imeVisible = WindowInsets.isImeVisible
        val showQuickAdd = tab == Tab.TODAY || (inDetail && !isSeries) || (tab == Tab.DRAWER && drawerSection != null)
        val detailKey = if (isDaily) "day/$selectedDay" else openListId?.let { "list/$it" } ?: "inbox"
        val detailBackground = if (isDaily) MaterialTheme.colorScheme.surfaceContainerLow else if (inDetail && !isSeries) colorResource(listTone(detailKey, colors).background) else MaterialTheme.colorScheme.background
        Scaffold(
            containerColor = detailBackground,
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            when {
                                searching -> "חיפוש"
                                inRoom -> goalsRoom?.title ?: ""
                                isDaily -> "רשימת משימות יומיות"
                                inDetail && isSeries -> "תזכורות חוזרות"
                                inDetail -> currentList?.name ?: if (isInbox) "המשימות שלי" else ""
                                else -> tab.label
                            }
                        )
                    },
                    navigationIcon = {
                        if (tab.overlay) {
                            IconButton(onClick = { tabIndex = tabBeforeSettings }) {
                                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "חזרה")
                            }
                        } else if (inRoom) {
                            IconButton(onClick = { goalsRoom = null }) {
                                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "חזרה ליעדים")
                            }
                        } else if (inDetail) {
                            IconButton(onClick = { openList = null }) {
                                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "חזרה לכל הרשימות")
                            }
                        }
                    },
                    actions = {
                        if (!tab.overlay && !inDetail && !inRoom) {
                            IconButton(onClick = { tabBeforeSettings = tabIndex; tabIndex = Tab.UNPACK.ordinal }) {
                                androidx.compose.material3.BadgedBox(badge = {
                                    if (pendingDrafts.isNotEmpty()) androidx.compose.material3.Badge { Text("${pendingDrafts.size}") }
                                }) {
                                    Icon(
                                        Icons.Outlined.Psychology,
                                        contentDescription = if (pendingDrafts.isEmpty()) "לפרוק: לכתוב או להגיד הכל, ולסדר" else "לפרוק, ${pendingDrafts.size} מחכים לבדיקה",
                                    )
                                }
                            }
                            IconButton(onClick = { searching = true }) {
                                Icon(Icons.Outlined.Search, contentDescription = "חיפוש בכל האפליקציה")
                            }
                            IconButton(onClick = { tabBeforeSettings = tabIndex; tabIndex = Tab.SETTINGS.ordinal }) {
                                Icon(Icons.Outlined.Settings, contentDescription = "הגדרות")
                            }
                        }
                        if (inDetail && !isSeries) {
                            val key = detailKey
                            IconButton(onClick = { ListWidget.pin(context, key) }) {
                                Icon(Icons.Outlined.Widgets, contentDescription = "הוספת הרשימה כווידג׳ט")
                            }
                            if ((openListId != null || isDaily && daily.any { it.day == selectedDay }) && key !in places) IconButton(onClick = {
                                scope.launch { dao.put(ArchivePlace(key, "")); openList = null; toast("הרשימה הועברה לארכיון") }
                            }) { Icon(Icons.Outlined.Archive, contentDescription = "העברה לארכיון") }
                            if (!isDaily) IconButton(onClick = { shareList(context, currentList?.name ?: "המשימות שלי", kind, openItems) }) {
                                Icon(Icons.Outlined.Share, contentDescription = "שליחת הרשימה כטקסט (למשל בוואטסאפ)")
                            }
                            if (currentList != null) {
                                var menu by remember { mutableStateOf(false) }
                                IconButton(onClick = { menu = true }) {
                                    Icon(Icons.Outlined.MoreVert, contentDescription = "עוד אפשרויות לרשימה")
                                }
                                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                                    DropdownMenuItem(text = { Text("צבע וקטגוריה") }, onClick = { menu = false; coloring = detailKey })
                                    DropdownMenuItem(text = { Text("שינוי שם") }, onClick = { menu = false; renaming = currentList })
                                    if (user != null) DropdownMenuItem(
                                        text = { Text(if (currentList?.shared == true) "להוסיף אנשים" else "שיתוף עם אנשים") },
                                        onClick = { menu = false; sharingList = currentList },
                                    )
                                    DropdownMenuItem(
                                        text = { Text(if (currentList?.shared == true) "לצאת מהרשימה המשותפת" else "מחיקת הרשימה") },
                                        onClick = { menu = false; deleting = currentList },
                                    )
                                }
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = detailBackground),
                )
            },
            bottomBar = {
                Column(Modifier.imePadding()) {
                    if (showQuickAdd) {
                        QuickAddBar(
                            text = quickText,
                            onText = { quickText = it },
                            placeholder = when {
                                isDaily -> "פריט לרשימה היומית…"
                                tab == Tab.TODAY -> "מה צריך לעשות היום?"
                                tab == Tab.DRAWER -> when (drawerSection) {
                                    com.londkirs.mazkirut.data.model.DrawerSection.PEOPLE -> "להגיד למשה על…"
                                    com.londkirs.mazkirut.data.model.DrawerSection.DEBT -> "משה חייב לי 50"
                                    com.londkirs.mazkirut.data.model.DrawerSection.ORDER -> "הזמנתי… מ…"
                                    com.londkirs.mazkirut.data.model.DrawerSection.IDEA -> "רעיון…"
                                    else -> "מה לשמור…"
                                }
                                kind == ListKind.SHOPPING -> "מה לקנות? למשל: 2 חלב"
                                openListId != null -> "פריט חדש…"
                                else -> "משימה חדשה…"
                            },
                            hint = if (tab == Tab.TODAY || isDaily) null else quickHint(quickText, kind, now),
                            onAddGeneral = if (tab == Tab.TODAY || isDaily) ({ submitQuickAdd(true) }) else null,
                            onAddGeneralLongPress = if (tab == Tab.TODAY || isDaily) ({ submitGeneralOnly() }) else null,
                            onSubmit = { submitQuickAdd() },
                            onMic = { voiceOpen = true },
                            focusRequester = quickFocus,
                        )
                    }
                    // While typing, the keyboard takes the bottom; the tabs come back when it closes.
                    if (!imeVisible) {
                        NavigationBar {
                            Tab.entries.forEachIndexed { index, t -> if (!t.overlay)
                                NavigationBarItem(
                                    selected = index == tabIndex,
                                    onClick = {
                                        if (index == tabIndex && t == Tab.TASKS) openList = null
                                        if (index == tabIndex && t == Tab.GOALS) goalsRoom = null
                                        tabIndex = index
                                    },
                                    // The visible label names the tab for TalkBack, so the icon itself is not read twice.
                                    icon = { Icon(t.icon, contentDescription = null) },
                                    label = { Text(t.label) },
                                )
                            }
                        }
                    }
                }
            },
            floatingActionButton = {
                // Screens without the quick-add bar still get ➕ and 🎤.
                if (!showQuickAdd && tab != Tab.TASKS) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SmallFloatingActionButton(
                            onClick = { tabIndex = Tab.TODAY.ordinal; voiceOpen = true },
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        ) { Icon(Icons.Outlined.Mic, contentDescription = "הוספה בדיבור") }
                        FloatingActionButton(
                            onClick = { tabIndex = Tab.TODAY.ordinal; focusQuickAdd++ },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ) { Icon(Icons.Outlined.Add, contentDescription = "הוספת משימה") }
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
                bottom = inner.calculateBottomPadding() + if (showQuickAdd || tab == Tab.TASKS) 16.dp else 140.dp,
            )
            if (searching) {
                SearchScreen(
                    tasks = tasks, series = seriesList, drawer = drawerItems, habits = habits, projects = projects,
                    onOpen = { hit ->
                        searching = false
                        when (hit) {
                            is SearchHit.OfTask -> editing = hit.task
                            is SearchHit.OfSeries -> { editingSeries = hit.series; convertingFrom = null }
                            is SearchHit.OfDrawer -> { tabIndex = Tab.DRAWER.ordinal; drawerSection = com.londkirs.mazkirut.data.model.DrawerSection.from(hit.item.section) }
                            is SearchHit.OfHabit -> { tabIndex = Tab.GOALS.ordinal; goalsRoom = GoalsRoom.HABITS }
                            is SearchHit.OfProject -> { tabIndex = Tab.GOALS.ordinal; goalsRoom = GoalsRoom.PROJECTS }
                        }
                    },
                    onClose = { searching = false },
                    contentPadding = padding,
                )
            } else when (tab) {
                Tab.TODAY -> TodayScreen(
                    tasks, listMap, now, callbacks, padding, settings.dayEndsHour,
                    daily.filter { "day/${it.day}" !in places }, { id, done -> vm.setDailyDone(id, done) },
                    { day -> scope.launch { dao.put(ArchivePlace("day/$day", "")); toast("הרשימה הועברה לארכיון") } },
                    "day/${com.londkirs.mazkirut.util.DayClock.logicalToday(now, settings.dayEndsHour).toEpochDay()}" in places,
                    HomeExtras(
                        hebrewDates = settings.hebrewDates,
                        place = com.londkirs.mazkirut.util.Places.byName(settings.placeName),
                        habits = habits, habitLogs = habitLogs, blocks = blocks,
                        onOpenHabits = { tabIndex = Tab.GOALS.ordinal; goalsRoom = GoalsRoom.HABITS },
                        onOpenSchedule = { tabIndex = Tab.GOALS.ordinal; goalsRoom = GoalsRoom.SCHEDULE },
                        onAdd = { focusQuickAdd++ },
                        onRitual = { vm.openRitual(it) },
                        projects = projects,
                        onOpenProjects = { tabIndex = Tab.GOALS.ordinal; goalsRoom = GoalsRoom.PROJECTS },
                        abroad = settings.abroad,
                        meatUntil = settings.meatUntil,
                        onCancelMeat = { vm.cancelMeat() },
                        settings = settings,
                        onStartFrame = { title, start, end -> vm.startFrame(title, start, end); toast("שקט עד ${com.londkirs.mazkirut.util.Format.time(java.time.Instant.ofEpochMilli(end).atZone(java.time.ZoneId.systemDefault()).toLocalTime().let { it.hour * 60 + it.minute })}") },
                        onEndFrame = { vm.endFrame() },
                        onRemindBefore = { t, start -> vm.remindBefore(t, start) },
                        allTasks = tasks,
                        hub = homeHub(
                            tasks = tasks, lists = lists, drawer = drawerItems, drafts = pendingDrafts.size,
                            projects = projects, people = allPeople, signedIn = user != null, tools = settings,
                            open = HubNav(
                                list = { id -> tabIndex = Tab.TASKS.ordinal; openList = id },
                                tasks = { tabIndex = Tab.TASKS.ordinal; openList = null },
                                newShopping = { tabIndex = Tab.TASKS.ordinal; newListDialog = true },
                                drawer = { section -> tabIndex = Tab.DRAWER.ordinal; drawerSection = section },
                                together = { tabIndex = Tab.TOGETHER.ordinal },
                                unpack = { tabBeforeSettings = tabIndex; tabIndex = Tab.UNPACK.ordinal },
                                goals = { room -> tabIndex = Tab.GOALS.ordinal; goalsRoom = room },
                                search = { searching = true },
                            ),
                        ),
                        onFollowUp = { t, answer ->
                            when (answer) {
                                FollowUpAnswer.DONE -> callbacks.onToggleDone(t, true)
                                FollowUpAnswer.IRRELEVANT -> { vm.dismiss(t); toast("סומנה כלא רלוונטית") }
                                FollowUpAnswer.NOT_YET -> Unit
                            }
                        },
                    ),
                )
                Tab.GOALS -> when (goalsRoom) {
                    null -> {
                        val today = java.time.LocalDate.now()
                        val todays = habits.filter { com.londkirs.mazkirut.util.HabitLogic.isScheduled(it, today) }
                        val done = todays.count { h -> habitLogs.any { it.habitId == h.id && it.day == today.toEpochDay() && it.status == "DONE" } }
                        GoalsHub(
                            tools = settings.tools,
                            habitsSummary = if (habits.isEmpty()) "" else "היום: $done מתוך ${todays.size} · ${tracks.size} מסלולים",
                            scheduleSummary = if (blocks.isEmpty()) "" else "${blocks.size} חלקים קבועים ביום",
                            projectsSummary = if (projects.isEmpty()) "" else "${projects.size} בתנועה",
                            onOpen = { goalsRoom = it },
                            contentPadding = padding,
                        )
                    }
                    GoalsRoom.HABITS -> HabitsScreen(
                        habits = habits, tracks = tracks, logs = habitLogs, today = java.time.LocalDate.now(),
                        onMark = { h, status -> vm.markHabit(h, status) },
                        onSaveHabit = { vm.saveHabit(it) },
                        onDeleteHabit = { vm.deleteHabit(it); toast("נמחק") },
                        onSaveTrack = { vm.saveTrack(it) },
                        onDeleteTrack = { vm.deleteTrack(it) },
                        onTemplate = { vm.addTemplate(it); toast("נוסף מסלול: ${it.title}") },
                        contentPadding = padding,
                    )
                    GoalsRoom.PROJECTS -> ProjectsScreen(
                        projects = projects, tasks = tasks,
                        onSave = { vm.saveProject(it) },
                        onDelete = { vm.deleteProject(it); toast("נמחק") },
                        onAddStep = { id, title, order -> vm.addStep(id, title, order) },
                        onMoveStep = { steps, step, delta -> vm.moveStep(steps, step, delta) },
                        onToggleStep = { t, done -> vm.setDone(t, done) },
                        onOpenStep = { editing = it },
                        onFocus = { step -> focusStepId = step.id; vm.startFocus(25) },
                        contentPadding = padding,
                    )
                    GoalsRoom.PROGRESS -> ProgressScreen(tasks, habits, habitLogs, events, padding)
                    GoalsRoom.ALARMS -> AlarmClocksScreen(padding)
                    GoalsRoom.COACH -> CoachScreen(settings, { vm.updateSettings(it) }, padding)
                    GoalsRoom.SCHEDULE -> ScheduleScreen(
                        blocks = blocks, tasks = tasks, now = now,
                        onBuild = { vm.buildSchedule(it); toast("סדר היום נשמר") },
                        onSaveBlock = { vm.saveBlock(it) },
                        onDeleteBlock = { vm.deleteBlock(it) },
                        onClear = { vm.clearSchedule() },
                        onPlace = { t, m -> vm.placeAt(t, m) },
                        onOpenTask = { editing = it },
                        contentPadding = padding,
                    )
                }
                Tab.TASKS -> if (openList == null) {
                    ListsScreen(
                        tasks = tasks.filter { "list/${it.listId}" !in places }, lists = lists.filter { "list/${it.id}" !in places }, now = now,
                        onArchive = { showArchive = true }, catalog = active, names = names, archiveCount = archived.size,
                        onDay = { selectedDay = it; openList = -3L }, onColor = { coloring = it },
                        onNewTask = { openList = INBOX_LIST; focusQuickAdd++ },
                        query = query, onQuery = { query = it },
                        onOpen = { openList = it },
                        onNewList = { newListDialog = true },
                        series = seriesList,
                        callbacks = callbacks, contentPadding = padding,
                    )
                } else if (isDaily) {
                    val tone = listTone(detailKey, colors)
                    DailyListScreen(
                        day = selectedDay, entries = daily.filter { it.day == selectedDay },
                        category = names[tone.name] ?: tone.label, padding = padding,
                        onColor = { coloring = detailKey }, onDone = { id, done -> vm.setDailyDone(id, done) },
                    )
                } else if (isSeries) {
                    SeriesScreen(
                        series = seriesList, tasks = tasks,
                        onNew = {
                            convertingFrom = null
                            editingSeries = Series(
                                title = "", alertType = settings.defaultAlertType.name,
                                kind = com.londkirs.mazkirut.util.RepeatKind.DAILY.name,
                                startDay = java.time.LocalDate.now().toEpochDay(),
                            )
                        },
                        onEdit = { editingSeries = it; convertingFrom = null },
                        onPause = { s, until -> vm.pauseSeries(s, until); toast("התזכורת החוזרת הושהתה") },
                        onResume = { vm.resumeSeries(it); toast("התזכורת החוזרת חזרה לפעול") },
                        onStop = { vm.stopSeries(it); toast("התזכורת החוזרת נעצרה") },
                        onDelete = { vm.deleteSeries(it); toast("נמחק") },
                        contentPadding = padding,
                    )
                } else {
                    ListDetailScreen(
                        listKey = detailKey,
                        kind = kind,
                        items = openItems,
                        history = history,
                        now = now,
                        callbacks = callbacks,
                        onAddSuggestion = { name -> openListId?.let { vm.addShoppingSuggestion(name, it) } },
                        onClearDone = { confirmClear = true },
                        onFinishShopping = {
                            openListId?.let { vm.finishShopping(it) }
                            toast("כל הכבוד! מה שקניתם יופיע בהצעות לפעם הבאה")
                        },
                        contentPadding = padding,
                        grid = settings.tasksGrid,
                    )
                }
                Tab.TOGETHER -> TogetherScreen(
                    padding, vm,
                    onOpenAccount = { tabBeforeSettings = tabIndex; tabIndex = Tab.SETTINGS.ordinal },
                    onOpenList = { id -> tabIndex = Tab.TASKS.ordinal; openList = id },
                    toast = ::toast,
                )
                Tab.DRAWER -> DrawerScreen(
                    items = drawerItems, shoppingLists = lists,
                    section = drawerSection, onSection = { drawerSection = it },
                    onOpenList = { id -> tabIndex = Tab.TASKS.ordinal; openList = id },
                    onToggle = { vm.toggleDrawer(it) },
                    onSave = { vm.saveDrawer(it) },
                    onDelete = { vm.deleteDrawer(it); toast("נמחק") },
                    onClearDone = { vm.clearDrawerDone(it) },
                    contentPadding = padding,
                )
                Tab.UNPACK -> UnpackScreen(settings, { vm.updateSettings(it) }, padding)
                Tab.SETTINGS -> SettingsScreen(
                    settings = settings,
                    onUpdate = { vm.updateSettings(it) },
                    onManageLists = { tabIndex = Tab.TASKS.ordinal; openList = null },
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
                    onCleanDone = { vm.cleanDone { n -> toast("נמחקו $n משימות שהסתיימו") } },
                    onDeleteAll = { vm.deleteAll(); toast("הכל נמחק. ההגדרות נשארו.") },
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
            onSnoozeHour = { vm.snoozeHour(task); toast("נדחתה בשעה") },
            onEvening = { vm.snoozeEvening(task); toast("נדחתה לערב") },
            onTomorrow = { vm.snoozeTomorrow(task); toast("הועברה למחר") },
            onIrrelevant = { vm.dismiss(task); toast("סומנה כלא רלוונטית") },
            onStuck = { context.startActivity(com.londkirs.mazkirut.ui.AlarmActivity.stuck(context, task)) },
            onRecurring = { openRecurring(task) },
            onEdit = { editing = task },
            onDelete = { vm.delete(task); toast("נמחק") },
            together = if (user == null) null else connectedPeople.isNotEmpty(),
            onTransfer = { personFor = task to PersonAction.TRANSFER },
            onShareWith = { personFor = task to PersonAction.SHARE },
            onNudge = { personFor = task to PersonAction.NUDGE },
            onOpenTogether = { tabIndex = Tab.TOGETHER.ordinal },
        )
    }

    personFor?.let { (task, action) ->
        com.londkirs.mazkirut.ui.dialogs.PersonPickerDialog(
            title = when (action) {
                PersonAction.TRANSFER -> "להעביר ל…"
                PersonAction.SHARE -> "לשתף עם…"
                PersonAction.NUDGE -> "להקפיץ התראה ל…"
            },
            detail = "\"${task.title}\"",
            people = connectedPeople,
            onPick = { p ->
                personFor = null
                val short = com.londkirs.mazkirut.util.Members.shortName(p.name)
                when (action) {
                    PersonAction.TRANSFER -> vm.transfer(task, p) { ok -> toast(if (ok) "הועברה ל$short" else "לא הצליח לשלוח. אולי אין אינטרנט?") }
                    PersonAction.SHARE -> vm.shareTask(task, p) { ok -> toast(if (ok) "משותפת עם $short" else "לא הצליח לשתף") }
                    PersonAction.NUDGE -> nudgeTo = task to p
                }
            },
            onDismiss = { personFor = null },
        )
    }

    nudgeTo?.let { (task, p) ->
        com.londkirs.mazkirut.ui.dialogs.NudgeTypeDialog(
            person = p,
            onPick = { type ->
                nudgeTo = null
                vm.nudge(task, p, type) { ok -> toast(if (ok) "נשלחה התראה ל${com.londkirs.mazkirut.util.Members.shortName(p.name)}" else "לא הצליח לשלוח. אולי אין אינטרנט?") }
            },
            onDismiss = { nudgeTo = null },
        )
    }

    sharingList?.let { list ->
        val already = com.londkirs.mazkirut.util.Members.decode(list.members).keys
        if (connectedPeople.isEmpty()) {
            AlertDialog(
                onDismissRequest = { sharingList = null },
                title = { Text("עוד אין עם מי לשתף") },
                text = { Text("מתחברים לאנשים בלשונית ביחד, לפי מייל. אחרי שיאשרו, אפשר לשתף איתם רשימות.") },
                confirmButton = { TextButton(onClick = { sharingList = null; tabIndex = Tab.TOGETHER.ordinal }) { Text("לביחד") } },
                dismissButton = { TextButton(onClick = { sharingList = null }) { Text("סגירה") } },
            )
        } else com.londkirs.mazkirut.ui.dialogs.PeopleMultiPickerDialog(
            title = "לשתף את \"${list.name}\" עם…",
            people = connectedPeople,
            initial = already,
            onDone = { chosen ->
                sharingList = null
                vm.shareListWith(list, chosen) { ok -> toast(if (ok) "הרשימה משותפת" else "לא הצליח לשתף") }
            },
            onDismiss = { sharingList = null },
        )
    }

    if (newListDialog) {
        NewListDialog(
            onCreate = { name, listKind ->
                newListDialog = false
                vm.addList(name, listKind) { id ->
                    tabIndex = Tab.TASKS.ordinal
                    openList = id
                    focusQuickAdd++ // straight to typing the first item
                }
            },
            onDismiss = { newListDialog = false },
        )
    }

    renaming?.let { list ->
        var name by remember(list.id) { mutableStateOf(list.name) }
        AlertDialog(
            onDismissRequest = { renaming = null },
            title = { Text("שינוי שם") },
            text = { OutlinedTextField(value = name, onValueChange = { name = it }, singleLine = true, label = { Text("שם הרשימה") }) },
            confirmButton = { TextButton(enabled = name.isNotBlank(), onClick = { vm.renameList(list, name); renaming = null }) { Text("שמירה") } },
            dismissButton = { TextButton(onClick = { renaming = null }) { Text("ביטול") } },
        )
    }

    deleting?.let { list ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(if (list.shared) "לצאת מ\"${list.name}\"?" else "למחוק את \"${list.name}\"?") },
            text = {
                Text(
                    if (list.shared) "הרשימה והפריטים שבה ייעלמו מהטלפון שלך. אצל השאר היא נשארת כמו שהיא."
                    else "הרשימה תימחק. הפריטים שבה לא יימחקו: הם יעברו ל\"המשימות שלי\"."
                )
            },
            confirmButton = {
                TextButton(onClick = { vm.deleteList(list); deleting = null; openList = null }) {
                    Text(if (list.shared) "לצאת" else "מחיקה", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("ביטול") } },
        )
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("לנקות את מה שבוצע?") },
            text = { Text("הפריטים שסומנו כבוצעו יימחקו מהרשימה.") },
            confirmButton = { TextButton(onClick = { vm.clearDone(openListId); confirmClear = false }) { Text("ניקוי") } },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("ביטול") } },
        )
    }

    PermissionPrompt(needs.firstOrNull(), onHandled = vm::needHandled)
}

/** Shows what the quick-add line understood, before Enter is pressed. */
private fun quickHint(text: String, kind: ListKind, now: LocalDateTime): String? {
    if (text.isBlank()) return null
    return when (kind) {
        ListKind.SHOPPING -> {
            val item = QuickParse.shopping(text)
            val category = ShoppingCategories.categorize(item.title)
            listOfNotNull(
                item.quantity.takeIf { it.isNotEmpty() }?.let { "כמות: $it" },
                category.title.takeIf { category != ShoppingCategories.other },
            ).joinToString(" · ").ifEmpty { null }
        }
        ListKind.LIST -> {
            QuickParse.repeat(text, now)?.let { return "↻ תזכורת חוזרת: " + com.londkirs.mazkirut.util.Recurrence.describe(it.rule) }
            val parsed = QuickParse.task(text, now)
            if (parsed.dueDate == null) null
            else buildString {
                append("יתווסף ל")
                append(Format.dueLabel(Task(title = "", dueDate = parsed.dueDate, dueTime = parsed.dueTime), now.toLocalDate()))
                if (parsed.dueTime != null) append(" · עם תזכורת")
            }
        }
    }
}

/** Sends the list as plain text to any app (WhatsApp, SMS...). Shopping lists keep their sections. */
private fun shareList(context: android.content.Context, name: String, kind: ListKind, items: List<Task>) {
    val open = items.filter { !it.done }
    fun line(t: Task) = "• ${t.title}" + if (t.quantity.isNotBlank()) " × ${t.quantity}" else ""
    val body = if (kind == ListKind.SHOPPING) {
        open.groupBy { ShoppingCategories.categorize(it.title) }
            .toSortedMap(compareBy<com.londkirs.mazkirut.util.ShoppingCategory> { ShoppingCategories.order(it) })
            .entries.joinToString("\n\n") { (c, g) -> c.title + "\n" + g.joinToString("\n", transform = ::line) }
    } else {
        open.sortedWith(taskOrder).joinToString("\n") { t ->
            line(t) + Format.dueLabel(t).let { if (it.isEmpty()) "" else " ($it)" }
        }
    }
    val text = "$name\n\n" + body.ifEmpty { "(הרשימה ריקה)" }
    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
    context.startActivity(Intent.createChooser(send, "שליחת הרשימה").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

/** Name + type, nothing more. Enter creates the list and opens it, ready for the first item. */
@Composable
private fun NewListDialog(onCreate: (String, ListKind) -> Unit, onDismiss: () -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    var kind by rememberSaveable { mutableStateOf(ListKind.LIST) }
    var kindTouched by rememberSaveable { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    fun create() { if (name.isNotBlank()) onCreate(name.trim(), kind) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("רשימה חדשה") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        // "קניות" in the name suggests a shopping list, unless the user already chose.
                        if (!kindTouched) kind = if (it.contains("קניות") || it.contains("סופר")) ListKind.SHOPPING else ListKind.LIST
                    },
                    label = { Text("שם הרשימה") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { create() }),
                    modifier = Modifier.fillMaxWidth().focusRequester(focus),
                )
                Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    KindOption("📝 רשימה / צ'קליסט", "כל דבר: משימות, ציוד לטיול, דברים לזכור", kind == ListKind.LIST) {
                        kind = ListKind.LIST; kindTouched = true
                    }
                    KindOption("🛒 רשימת קניות", "מסודרת לפי מחלקות בסופר, עם כמויות והצעות", kind == ListKind.SHOPPING) {
                        kind = ListKind.SHOPPING; kindTouched = true
                    }
                }
            }
        },
        confirmButton = { TextButton(enabled = name.isNotBlank(), onClick = ::create) { Text("יצירה") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("ביטול") } },
    )
}

@Composable
private fun KindOption(title: String, detail: String, selected: Boolean, onClick: () -> Unit) {
    OutlinedCard(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton),
    ) {
        Row(Modifier.padding(12.dp).heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
            RadioButton(selected = selected, onClick = null)
            Spacer(Modifier.width(8.dp))
            Column {
                Text(title, style = MaterialTheme.typography.bodyLarge)
                Text(detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** The encouraging word for a task that was just marked done ([all] = the tasks before the change). */
private fun doneWord(task: Task, all: List<Task>): String {
    val today = java.time.LocalDate.now()
    val zone = java.time.ZoneId.systemDefault()
    val todayDay = today.toEpochDay()
    val doneToday = all.count { it.id != task.id && it.done && !it.dismissed && it.doneAt != null &&
        java.time.Instant.ofEpochMilli(it.doneAt).atZone(zone).toLocalDate() == today }
    val openToday = all.count { it.id != task.id && !it.done && it.dueDate != null && it.dueDate <= todayDay }
    val dueToday = task.dueDate != null && task.dueDate <= todayDay
    val moment = com.londkirs.mazkirut.util.Encourage.momentOf(task.snoozeCount, dueToday, openToday, doneToday)
    return com.londkirs.mazkirut.util.Encourage.forMoment(moment, task.id + todayDay)
}

private enum class PersonAction { TRANSFER, SHARE, NUDGE }

/** Where each home tile leads. */
private class HubNav(
    val list: (Long) -> Unit,
    val tasks: () -> Unit,
    val newShopping: () -> Unit,
    val drawer: (com.londkirs.mazkirut.data.model.DrawerSection) -> Unit,
    val together: () -> Unit,
    val unpack: () -> Unit,
    val goals: (GoalsRoom) -> Unit,
    val search: () -> Unit,
)

/**
 * "מרכז": a tile for every part of the app, each with what is waiting there, so the home screen
 * leads everywhere (as in "המזכיר"). Tools that are turned off do not get a tile.
 */
private fun homeHub(
    tasks: List<Task>,
    lists: List<TaskList>,
    drawer: List<com.londkirs.mazkirut.data.model.DrawerItem>,
    drafts: Int,
    projects: List<com.londkirs.mazkirut.data.model.Project>,
    people: List<com.londkirs.mazkirut.data.model.Person>,
    signedIn: Boolean,
    tools: com.londkirs.mazkirut.data.model.AppSettings,
    open: HubNav,
): List<com.londkirs.mazkirut.ui.screens.HubTile> {
    val out = mutableListOf<com.londkirs.mazkirut.ui.screens.HubTile>()
    val today = java.time.LocalDate.now().toEpochDay()
    val i = Icons.Outlined

    // Shopping: the fullest shopping list.
    val shopping = lists.filter { it.listKind == ListKind.SHOPPING }
        .map { l -> l to tasks.filter { it.listId == l.id && !it.done } }
        .maxByOrNull { it.second.size }
    out += if (shopping != null) com.londkirs.mazkirut.ui.screens.HubTile(
        HomeTile.SHOPPING, i.ShoppingCart, shopping.first.name,
        if (shopping.second.isEmpty()) "הכל נקנה" else "${shopping.second.size} לקנות",
        { open.list(shopping.first.id) },
    ) else com.londkirs.mazkirut.ui.screens.HubTile(HomeTile.SHOPPING, i.ShoppingCart, "קניות", "רשימה חדשה", open.newShopping)

    // All tasks.
    val openTasks = tasks.filter { !it.done && it.quantity.isEmpty() && it.projectId == null }
    val late = openTasks.count { it.dueDate != null && it.dueDate < today }
    val undated = openTasks.count { it.dueDate == null }
    out += com.londkirs.mazkirut.ui.screens.HubTile(
        HomeTile.TASKS, i.Checklist, "משימות", if (late > 0) "${openTasks.size} · $late באיחור" else "${openTasks.size} פתוחות",
        open.tasks, badge = late > 0,
    )

    // Drawer: debts first, then what to tell people, then orders.
    val waiting = drawer.filter { !it.done }
    val owedToMe = waiting.filter { it.section == "DEBT" }.sumOf { (it.amount ?: 0.0).coerceAtLeast(0.0) }
    val iOwe = waiting.filter { it.section == "DEBT" }.sumOf { -(it.amount ?: 0.0).coerceAtMost(0.0) }
    val toSay = waiting.count { it.section == "PEOPLE" }
    val orders = waiting.count { it.section == "ORDER" }
    fun money(x: Double) = if (x % 1.0 == 0.0) "${x.toLong()} ₪" else "%.2f ₪".format(x)
    out += com.londkirs.mazkirut.ui.screens.HubTile(
        HomeTile.DRAWER, i.Inbox, "מגירה",
        when {
            owedToMe > 0 -> "חייבים לי ${money(owedToMe)}"
            iOwe > 0 -> "אני חייב ${money(iOwe)}"
            toSay > 0 -> "$toSay להגיד"
            orders > 0 -> "$orders הזמנות"
            else -> "הכל רגוע"
        },
        {
            open.drawer(
                when {
                    owedToMe > 0 || iOwe > 0 -> com.londkirs.mazkirut.data.model.DrawerSection.DEBT
                    orders > 0 && toSay == 0 -> com.londkirs.mazkirut.data.model.DrawerSection.ORDER
                    else -> com.londkirs.mazkirut.data.model.DrawerSection.PEOPLE
                }
            )
        },
    )

    // Together.
    val asking = people.count { it.status == com.londkirs.mazkirut.data.model.PersonStatus.ASKED_ME.name }
    val sharedLists = lists.count { it.shared }
    val fromOthers = tasks.count { !it.done && it.fromUid != null }
    out += com.londkirs.mazkirut.ui.screens.HubTile(
        HomeTile.TOGETHER, i.Groups, "ביחד",
        when {
            !signedIn -> "להתחבר"
            asking > 0 -> "$asking בקשות"
            fromOthers > 0 -> "$fromOthers קיבלת"
            sharedLists > 0 -> "$sharedLists משותפות"
            else -> "להזמין"
        },
        open.together, badge = asking > 0 || fromOthers > 0,
    )

    // "לפרוק" and what waits for review.
    out += com.londkirs.mazkirut.ui.screens.HubTile(
        HomeTile.UNPACK, i.Psychology, if (drafts > 0) "לבדיקה" else "לפרוק",
        if (drafts > 0) "$drafts מחכים" else "מה שבראש",
        open.unpack, badge = drafts > 0,
    )

    if (tools.has(com.londkirs.mazkirut.data.model.Tool.PROJECTS)) {
        val active = projects.filter { it.status == "ACTIVE" }
        val next = active.firstNotNullOfOrNull { p -> tasks.filter { it.projectId == p.id && !it.done }.minByOrNull { it.stepOrder ?: 0 } }
        out += com.londkirs.mazkirut.ui.screens.HubTile(
            HomeTile.PROJECTS, i.AccountTree, "פרויקטים", next?.title ?: if (active.isEmpty()) "מטרה גדולה?" else "${active.size} פעילים",
            { open.goals(GoalsRoom.PROJECTS) },
        )
    }
    if (tools.has(com.londkirs.mazkirut.data.model.Tool.PROGRESS)) {
        out += com.londkirs.mazkirut.ui.screens.HubTile(HomeTile.WEEK, i.Insights, "השבוע", "התקדמות", { open.goals(GoalsRoom.PROGRESS) })
    }
    out += com.londkirs.mazkirut.ui.screens.HubTile(HomeTile.COACH, i.Forum, "המאמן", "לדבר רגע", { open.goals(GoalsRoom.COACH) })
    out += com.londkirs.mazkirut.ui.screens.HubTile(HomeTile.SEARCH, i.Search, "חיפוש", "בכל האפליקציה", open.search)
    return out
}
