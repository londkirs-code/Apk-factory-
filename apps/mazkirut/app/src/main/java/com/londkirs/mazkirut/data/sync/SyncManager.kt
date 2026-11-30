package com.londkirs.mazkirut.data.sync

import android.content.Context
import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentChange
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.londkirs.mazkirut.alarm.HabitScheduler
import com.londkirs.mazkirut.alarm.ReminderScheduler
import com.londkirs.mazkirut.app
import com.londkirs.mazkirut.util.TaskTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * "אותו מידע בכל מכשיר". Everything lives in Room as always; when signed in, it is mirrored to Firestore
 * under users/{uid}/<collection>/<syncId>. Every change here is pushed a moment later, and every change from
 * another device arrives through a live listener. The newer change wins (updatedAt).
 * Firestore keeps its own offline queue, so changes made without a connection go out later.
 */
class SyncManager(private val context: Context) {

    enum class Phase { OFF, CONNECTING, SYNCED, ERROR }

    data class State(val phase: Phase = Phase.OFF, val lastSync: Long = 0L, val error: String? = null)

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val lock = Mutex()
    private val prefs = context.getSharedPreferences("sync", Context.MODE_PRIVATE)
    private val dao by lazy { context.app.database.syncDao() }
    private val social by lazy { context.app.database.socialDao() }
    private val reminders by lazy { ReminderScheduler(context) }
    private val habitAlarms by lazy { HabitScheduler(context) }
    private var uid: String? = null
    private val listeners = mutableListOf<ListenerRegistration>()
    private var pushJob: Job? = null
    /** One listener per shared list I am in (its tasks). */
    private val sharedTaskListeners = HashMap<String, ListenerRegistration>()

    /** Documents just written from the cloud ("collection/id" -> updatedAt): not sent back. */
    private val fromCloud = HashMap<String, Long>()

    /** Starts following the signed-in account, now and whenever it changes. */
    fun init() {
        if (!Account.configured(context)) return
        FirebaseAuth.getInstance().addAuthStateListener { auth ->
            val user = auth.currentUser
            if (user == null) {
                if (uid != null) context.app.share.signedOut()
                stop()
            } else if (user.uid != uid) {
                start(user.uid)
                context.app.share.start(user.uid)
            }
        }
    }

    @OptIn(FlowPreview::class)
    private fun start(id: String) {
        stop()
        uid = id
        // A different account than last time: send everything, not only what changed since.
        if (prefs.getString("uid", null) != id) prefs.edit().putString("uid", id).putLong("pushed", 0L).apply()
        _state.value = State(Phase.CONNECTING, prefs.getLong("lastSync", 0L))
        listenFrom(0, FirebaseFirestore.getInstance().collection("users").document(id))
        listenShared(id)
        pushJob = scope.launch {
            push()
            dao.observeLastChange().drop(1).debounce(1500).collect { push() }
        }
    }

    /**
     * Listens to [ORDER] one collection after the other: each starts after the first answer of the one before,
     * so a task finds its list, repeating reminder and project, and a habit finds its goal.
     */
    private fun listenFrom(index: Int, root: DocumentReference) {
        if (index >= ORDER.size) return
        val collection = ORDER[index]
        var first = true
        listeners += root.collection(collection).addSnapshotListener { snap, e ->
            if (e != null) return@addSnapshotListener fail(e)
            snap ?: return@addSnapshotListener
            val changes = snap.documentChanges
                .filter { it.type != DocumentChange.Type.REMOVED && !it.document.metadata.hasPendingWrites() }
                .map { it.document.id to it.document.data }
            scope.launch {
                lock.withLock {
                    changes.forEach { (docId, data) ->
                        try { apply(collection, docId, data) } catch (x: Exception) { Log.e(TAG, "Apply $collection/$docId", x) }
                    }
                }
                if (first) {
                    first = false
                    listenFrom(index + 1, root)
                }
                synced()
            }
        }
    }

    fun stop() {
        listeners.forEach { it.remove() }
        listeners.clear()
        sharedTaskListeners.values.forEach { it.remove() }
        sharedTaskListeners.clear()
        pushJob?.cancel()
        pushJob = null
        uid = null
        _state.value = State(Phase.OFF, prefs.getLong("lastSync", 0L))
    }

    /** "לסנכרן עכשיו". */
    fun syncNow() {
        scope.launch { push() }
    }

    private fun synced() {
        val now = System.currentTimeMillis()
        prefs.edit().putLong("lastSync", now).apply()
        _state.value = State(Phase.SYNCED, now)
    }

    private fun fail(e: Exception) {
        Log.e(TAG, "Sync failed", e)
        _state.value = _state.value.copy(phase = Phase.ERROR, error = e.message)
    }

    // ---- Sending ----

    private enum class Op { SET, MERGE, LEAVE }

    /** One document to write. [path] is from the database root; [key] is how [fromCloud] knows it. */
    private class Out(val path: String, val key: String, val at: Long, val data: Map<String, Any?>, val op: Op = Op.SET)

    private suspend fun push() = lock.withLock {
        val id = uid ?: return@withLock
        try {
            val since = prefs.getLong("pushed", 0L)
            val me = Account.current()
            val myName = me?.name?.ifBlank { me.email }.orEmpty()
            val out = mutableListOf<Out>()
            val mine = "users/$id"
            fun add(collection: String, syncId: String?, at: Long, path: String = "$mine/$collection/$syncId", op: Op = Op.SET, data: () -> Map<String, Any?>) {
                syncId ?: return
                // Rows that just came from the cloud carry another phone's clock: neither sent back nor used for the mark.
                if (fromCloud["$collection/$syncId"] == at) return
                out += Out(path, "$collection/$syncId", at, data(), op)
            }
            val listCache = HashMap<Long, com.londkirs.mazkirut.data.model.TaskList?>()
            suspend fun listRow(lid: Long?) = lid?.let { l -> listCache.getOrPut(l) { dao.listById(l) } }

            dao.listsChangedSince(since).forEach { l ->
                if (l.shared) {
                    val members = com.londkirs.mazkirut.util.Members.decode(l.members) + (id to myName)
                    val owner = l.owner ?: id
                    val shared = l.copy(owner = owner)
                    // Only the owner writes the members; the others change the name and kind and leave the rest alone.
                    if (owner == id) add("lists", l.syncId, l.updatedAt, "shared/${l.syncId}") { SyncCodec.sharedList(shared, members) }
                    else add("lists", l.syncId, l.updatedAt, "shared/${l.syncId}", Op.MERGE) {
                        mapOf("name" to l.name, "kind" to l.kind, SyncCodec.UPDATED to l.updatedAt, SyncCodec.DELETED to false)
                    }
                    add("lists", l.syncId, l.updatedAt) { SyncCodec.moved(l.updatedAt) }
                    social.putSharedRef(com.londkirs.mazkirut.data.model.SharedRef(l.syncId!!, "list", l.syncId))
                } else add("lists", l.syncId, l.updatedAt) { SyncCodec.list(l) }
            }
            dao.seriesChangedSince(since).forEach { s -> val l = listRow(s.listId)?.syncId; add("series", s.syncId, s.updatedAt) { SyncCodec.series(s, l) } }
            dao.projectsChangedSince(since).forEach { add("projects", it.syncId, it.updatedAt) { SyncCodec.project(it) } }
            dao.tracksChangedSince(since).forEach { add("tracks", it.syncId, it.updatedAt) { SyncCodec.track(it) } }
            dao.tasksChangedSince(since).forEach { t ->
                val list = listRow(t.listId)
                val links = SyncCodec.TaskLinks(
                    list = list?.syncId,
                    series = t.seriesId?.let { dao.seriesById(it)?.syncId },
                    project = t.projectId?.let { dao.projectsById(it)?.syncId },
                )
                val sid = t.syncId ?: return@forEach
                val ref = social.sharedRef(sid)
                if (list?.shared == true && list.syncId != null) {
                    // In a shared list: the task lives under the list, with who added and who finished it.
                    val signed = t.copy(
                        addedBy = t.addedBy ?: id, addedByName = t.addedByName.ifEmpty { if (t.addedBy == null) myName else "" },
                        doneBy = if (t.done) t.doneBy ?: id else null,
                        doneByName = if (t.done) t.doneByName.ifEmpty { if (t.doneBy == null) myName else "" } else "",
                    )
                    add("tasks", sid, t.updatedAt, "shared/${list.syncId}/tasks/$sid") { SyncCodec.task(signed, links.list, links) }
                    add("tasks", sid, t.updatedAt) { SyncCodec.moved(t.updatedAt) }
                    if (ref != null && ref.sharedId != list.syncId) add("tasks", sid, t.updatedAt, "shared/${ref.sharedId}/tasks/$sid") { SyncCodec.deleted(t.updatedAt) }
                    social.putSharedRef(com.londkirs.mazkirut.data.model.SharedRef(sid, "task", list.syncId))
                } else {
                    // Out of a shared list (or never in one).
                    if (ref != null) {
                        add("tasks", sid, t.updatedAt, "shared/${ref.sharedId}/tasks/$sid") { SyncCodec.deleted(t.updatedAt) }
                        social.deleteSharedRef(sid)
                    }
                    add("tasks", sid, t.updatedAt) { SyncCodec.task(t, links.list, links) }
                }
            }
            dao.habitsChangedSince(since).forEach { h ->
                val track = h.trackId?.let { dao.tracksById(it)?.syncId }
                add("habits", h.syncId, h.updatedAt) { SyncCodec.habit(h, track) }
            }
            dao.habitLogsChangedSince(since).forEach { log ->
                val habit = dao.habitsById(log.habitId)?.syncId ?: return@forEach
                add("habit_logs", SyncCodec.habitLogId(habit, log.day), log.at) { SyncCodec.habitLog(log) }
            }
            dao.dayblocksChangedSince(since).forEach { add("blocks", it.syncId, it.updatedAt) { SyncCodec.block(it) } }
            dao.drawerChangedSince(since).forEach { add("drawer", it.syncId, it.updatedAt) { SyncCodec.drawer(it) } }
            dao.tombstonesSince(since).forEach { tomb ->
                val collection = collectionOfKind(tomb.kind)
                add(collection, tomb.syncId, tomb.at) { SyncCodec.deleted(tomb.at) }
                val ref = social.sharedRef(tomb.syncId) ?: return@forEach
                if (ref.kind == "list") {
                    // Deleting a shared list here means leaving it: the others keep it.
                    add(collection, tomb.syncId, tomb.at, "shared/${ref.sharedId}", Op.LEAVE) { emptyMap() }
                } else {
                    add(collection, tomb.syncId, tomb.at, "shared/${ref.sharedId}/tasks/${tomb.syncId}") { SyncCodec.deleted(tomb.at) }
                }
                social.deleteSharedRef(tomb.syncId)
            }
            if (out.isEmpty()) return@withLock

            // The same document twice (deleted, then made again: a habit's day, a repeating reminder's time): the newer wins.
            val newestPerDoc = out.groupBy { it.path }.values.map { same -> same.maxBy { it.at } }
            val db = FirebaseFirestore.getInstance()
            // Firestore accepts the batch into its offline queue at once; there is no need to wait for the server.
            newestPerDoc.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach {
                    val doc = db.document(it.path)
                    when (it.op) {
                        Op.SET -> batch.set(doc, it.data)
                        Op.MERGE -> batch.set(doc, it.data, com.google.firebase.firestore.SetOptions.merge())
                        Op.LEAVE -> batch.update(doc, mapOf("members" to com.google.firebase.firestore.FieldValue.arrayRemove(id), SyncCodec.UPDATED to it.at))
                    }
                }
                batch.commit().addOnFailureListener { fail(it) }
            }
            prefs.edit().putLong("pushed", (out.map { it.at } + since).max()).apply()
            synced()
        } catch (e: Exception) {
            fail(e)
        }
    }

    // ---- Receiving ----

    private suspend fun apply(collection: String, docId: String, m: Map<String, Any?>) {
        // The private copy of something that moved into a shared list: it arrives through the shared list.
        if (SyncCodec.isMoved(m)) return
        val at = SyncCodec.updatedAt(m)
        val deleted = SyncCodec.isDeleted(m)
        when (collection) {
            "lists" -> {
                val local = dao.listBySync(docId)
                if (!SyncCodec.isNewer(at, local?.updatedAt)) return
                if (deleted) {
                    local ?: return
                    dao.detachTasks(local.id); dao.deleteListBySync(docId); dao.forgetTombstone(docId)
                } else mark(collection, docId, at) {
                    val row = SyncCodec.toList(docId, m, local)
                    if (local == null) dao.insertList(row.copy(id = 0)) else dao.updateList(row)
                }
            }
            "series" -> {
                val local = dao.seriesBySync(docId)
                if (!SyncCodec.isNewer(at, local?.updatedAt)) return
                if (deleted) {
                    local ?: return
                    dao.deleteSeriesBySync(docId); dao.forgetTombstone(docId)
                } else mark(collection, docId, at) {
                    val row = SyncCodec.toSeries(docId, m, local, listIdOf(m["list"]))
                    if (local == null) dao.insertSeries(row.copy(id = 0)) else dao.updateSeries(row)
                }
            }
            "projects" -> {
                val local = dao.projectsBySync(docId)
                if (!SyncCodec.isNewer(at, local?.updatedAt)) return
                if (deleted) {
                    local ?: return
                    dao.detachSteps(local.id); dao.deleteProjectBySync(docId); dao.forgetTombstone(docId)
                } else mark(collection, docId, at) {
                    val row = SyncCodec.toProject(docId, m, local)
                    if (local == null) dao.insertProject(row.copy(id = 0)) else dao.updateProject(row)
                }
            }
            "tracks" -> {
                val local = dao.tracksBySync(docId)
                if (!SyncCodec.isNewer(at, local?.updatedAt)) return
                if (deleted) {
                    local ?: return
                    dao.detachHabits(local.id); dao.deleteTrackBySync(docId); dao.forgetTombstone(docId)
                } else mark(collection, docId, at) {
                    val row = SyncCodec.toTrack(docId, m, local)
                    if (local == null) dao.insertTrack(row.copy(id = 0)) else dao.updateTrack(row)
                }
            }
            "tasks" -> applyTask(docId, m, at, deleted)
            "habits" -> {
                val local = dao.habitsBySync(docId)
                if (!SyncCodec.isNewer(at, local?.updatedAt)) return
                if (deleted) {
                    local ?: return
                    habitAlarms.cancel(local.id)
                    // The habit first: then deleting its days leaves no tombstones (their trigger needs the habit).
                    dao.deleteHabitBySync(docId); dao.deleteHabitLogs(local.id); dao.forgetTombstone(docId)
                    return
                }
                mark(collection, docId, at) {
                    val row = SyncCodec.toHabit(docId, m, local, (m["track"] as? String)?.let { dao.tracksBySync(it)?.id })
                    val id = if (local == null) dao.insertHabit(row.copy(id = 0)) else row.id.also { dao.updateHabit(row) }
                    dao.habitsById(id)?.let { context.app.goals.reschedule(it) }
                }
            }
            "habit_logs" -> {
                val (habitSync, day) = SyncCodec.parseHabitLogId(docId) ?: return
                val habit = dao.habitsBySync(habitSync) ?: return
                val local = dao.habitLog(habit.id, day)
                if (!SyncCodec.isNewer(at, local?.at)) return
                if (deleted) {
                    local ?: return
                    dao.deleteHabitLog(habit.id, day); dao.forgetTombstone(docId)
                } else mark(collection, docId, at) {
                    dao.putHabitLog(SyncCodec.toHabitLog(habit.id, day, m))
                }
                context.app.goals.reschedule(habit)
            }
            "blocks" -> {
                val local = dao.dayblocksBySync(docId)
                if (!SyncCodec.isNewer(at, local?.updatedAt)) return
                if (deleted) {
                    local ?: return
                    dao.deleteDayBlockBySync(docId); dao.forgetTombstone(docId)
                } else mark(collection, docId, at) {
                    val row = SyncCodec.toBlock(docId, m, local)
                    if (local == null) dao.insertDayBlock(row.copy(id = 0)) else dao.updateDayBlock(row)
                }
            }
            "drawer" -> {
                val local = dao.drawerBySync(docId)
                if (!SyncCodec.isNewer(at, local?.updatedAt)) return
                if (deleted) {
                    local ?: return
                    dao.deleteDrawerItemBySync(docId); dao.forgetTombstone(docId)
                } else mark(collection, docId, at) {
                    val row = SyncCodec.toDrawer(docId, m, local)
                    if (local == null) dao.insertDrawerItem(row.copy(id = 0)) else dao.updateDrawerItem(row)
                }
            }
        }
    }

    // ---- Shared lists ("ביחד") ----

    /** Every shared list I am a member of, and the tasks in each. */
    private fun listenShared(me: String) {
        val db = FirebaseFirestore.getInstance()
        listeners += db.collection("shared").whereArrayContains("members", me).addSnapshotListener { snap, e ->
            if (e != null) return@addSnapshotListener fail(e)
            snap ?: return@addSnapshotListener
            val changes = snap.documentChanges.filter { !it.document.metadata.hasPendingWrites() }
                .map { Triple(it.document.id, it.document.data, it.type == DocumentChange.Type.REMOVED) }
            scope.launch {
                lock.withLock {
                    changes.forEach { (listId, data, removed) ->
                        try {
                            if (removed || SyncCodec.isDeleted(data) || me !in SyncCodec.membersOf(data)) leaveLocally(listId)
                            else applySharedList(listId, data)
                        } catch (x: Exception) { Log.e(TAG, "Shared list $listId", x) }
                    }
                }
                changes.filter { (_, data, removed) -> !removed && !SyncCodec.isDeleted(data) && me in SyncCodec.membersOf(data) }
                    .forEach { (listId, _, _) -> listenSharedTasks(listId) }
                synced()
            }
        }
    }

    private fun listenSharedTasks(listId: String) {
        if (sharedTaskListeners.containsKey(listId)) return
        sharedTaskListeners[listId] = FirebaseFirestore.getInstance().collection("shared").document(listId).collection("tasks")
            .addSnapshotListener { snap, e ->
                if (e != null) return@addSnapshotListener fail(e)
                snap ?: return@addSnapshotListener
                val changes = snap.documentChanges
                    .filter { it.type != DocumentChange.Type.REMOVED && !it.document.metadata.hasPendingWrites() }
                    .map { it.document.id to it.document.data }
                scope.launch {
                    lock.withLock {
                        val local = dao.listBySync(listId) ?: return@withLock
                        changes.forEach { (taskId, data) ->
                            try { applyTask(taskId, data, SyncCodec.updatedAt(data), SyncCodec.isDeleted(data), shared = local) }
                            catch (x: Exception) { Log.e(TAG, "Shared task $listId/$taskId", x) }
                        }
                    }
                    synced()
                }
            }
    }

    private suspend fun applySharedList(listId: String, m: Map<String, Any?>) {
        val local = dao.listBySync(listId)
        val members = SyncCodec.membersOf(m)
        val encoded = com.londkirs.mazkirut.util.Members.encode(members)
        // Members can change without a newer time (someone left): take them anyway.
        if (local != null && !SyncCodec.isNewer(SyncCodec.updatedAt(m), local.updatedAt)) {
            if (local.members != encoded) mark("lists", listId, local.updatedAt + 1) {
                dao.updateList(local.copy(members = encoded, updatedAt = local.updatedAt + 1))
            }
            return
        }
        val row = SyncCodec.toList(listId, m, local).copy(shared = true, members = encoded, owner = m["owner"] as? String)
        mark("lists", listId, row.updatedAt) {
            if (local == null) dao.insertList(row.copy(id = 0)) else dao.updateList(row)
        }
        social.putSharedRef(com.londkirs.mazkirut.data.model.SharedRef(listId, "list", listId))
        if (local == null) {
            val me = Account.current()?.uid
            val owner = members[m["owner"] as? String].orEmpty()
            if (m["owner"] != me && owner.isNotBlank()) {
                activity("👥 ${com.londkirs.mazkirut.util.Members.shortName(owner)} שיתף/ה איתך את הרשימה \"${row.name}\"", m["owner"] as? String)
            }
        }
    }

    /** I am no longer in a shared list (left, removed, or it was closed): it goes away here, and nothing is sent back. */
    private suspend fun leaveLocally(listId: String) {
        sharedTaskListeners.remove(listId)?.remove()
        val local = dao.listBySync(listId) ?: return
        context.app.database.taskDao().tasksIn(local.id).forEach { reminders.cancel(it.id) }
        context.app.database.taskDao().dropSharedList(local.id)
        social.deleteSharedRef(listId)
    }

    private suspend fun activity(text: String, peer: String?) =
        social.addActivity(com.londkirs.mazkirut.data.model.Activity(text = text, peerUid = peer))

    /** [shared] = the shared list this task came from (null = my own tasks). */
    private suspend fun applyTask(syncId: String, m: Map<String, Any?>, at: Long, deleted: Boolean, shared: com.londkirs.mazkirut.data.model.TaskList? = null) {
        val local = dao.taskBySync(syncId)
        if (!SyncCodec.isNewer(at, local?.updatedAt)) return
        if (deleted) {
            local ?: return
            // A task that moved from a shared list into my own list is not deleted by the shared copy going away.
            if (shared != null && local.listId != shared.id) return
            reminders.cancel(local.id)
            dao.deleteTaskBySync(syncId); dao.forgetTombstone(syncId)
            if (shared != null) social.deleteSharedRef(syncId)
            return
        }
        val merged = SyncCodec.toTask(
            syncId, m, local, shared?.id ?: listIdOf(m["list"]),
            seriesId = (m["series"] as? String)?.let { dao.seriesBySync(it)?.id } ?: local?.seriesId,
            projectId = (m["project"] as? String)?.let { dao.projectsBySync(it)?.id } ?: local?.projectId,
        )
        val task = merged.copy(remindAt = if (merged.done) null else TaskTime.computeRemindAt(merged))
        fromCloud["tasks/$syncId"] = task.updatedAt
        val saved = if (local == null) task.copy(id = dao.insertTask(task.copy(id = 0))) else task.also { dao.updateTask(it) }
        reminders.schedule(saved, allowRecentPast = false)
        if (shared != null) {
            social.putSharedRef(com.londkirs.mazkirut.data.model.SharedRef(syncId, "task", shared.syncId!!))
            val me = Account.current()?.uid
            val short = { name: String -> com.londkirs.mazkirut.util.Members.shortName(name) }
            if (local == null && saved.addedBy != null && saved.addedBy != me) {
                activity("➕ \"${saved.title}\" · ${short(saved.addedByName)} הוסיף/ה ל${shared.name}", saved.addedBy)
            }
            if (local?.done != true && saved.done && saved.doneBy != null && saved.doneBy != me) {
                activity("✓ \"${saved.title}\" · ${short(saved.doneByName)} סימן/ה כבוצע", saved.doneBy)
            }
        }
        // Done on another phone: a repeating reminder here lines up its next occurrence (same id on both phones).
        val series = saved.seriesId
        if (series != null && local?.done != true && saved.done) context.app.repository.advanceSeries(series, saved)
    }

    private suspend fun listIdOf(listSync: Any?): Long? = (listSync as? String)?.let { dao.listBySync(it)?.id }

    private suspend inline fun mark(collection: String, docId: String, at: Long, write: () -> Unit) {
        fromCloud["$collection/$docId"] = at
        write()
    }

    companion object {
        private const val TAG = "Sync"

        /** Parents before children. */
        val ORDER = listOf("lists", "series", "projects", "tracks", "tasks", "habits", "habit_logs", "blocks", "drawer")

        /** Tombstone kinds: 0.14 wrote "task" and "list"; newer tables use their collection's name. */
        fun collectionOfKind(kind: String) = when (kind) {
            "task" -> "tasks"
            "list" -> "lists"
            else -> kind
        }
    }
}
