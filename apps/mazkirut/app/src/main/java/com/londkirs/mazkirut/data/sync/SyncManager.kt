package com.londkirs.mazkirut.data.sync

import android.content.Context
import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentChange
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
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
 * "אותן משימות בכל מכשיר". Tasks and lists live in Room as always; when signed in, they are mirrored to
 * Firestore under users/{uid}/. Every change here is pushed a moment later, and every change from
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
    private val scheduler by lazy { ReminderScheduler(context) }
    private var uid: String? = null
    private var listeners = mutableListOf<ListenerRegistration>()
    private var pushJob: Job? = null

    /** Rows just written from the cloud (syncId -> updatedAt): not sent back. */
    private val fromCloud = HashMap<String, Long>()

    /** Starts following the signed-in account, now and whenever it changes. */
    fun init() {
        if (!Account.configured(context)) return
        FirebaseAuth.getInstance().addAuthStateListener { auth ->
            val user = auth.currentUser
            if (user == null) stop() else if (user.uid != uid) start(user.uid)
        }
    }

    @OptIn(FlowPreview::class)
    private fun start(id: String) {
        stop()
        uid = id
        // A different account than last time: send everything, not only what changed since.
        if (prefs.getString("uid", null) != id) prefs.edit().putString("uid", id).putLong("pushed", 0L).apply()
        _state.value = State(Phase.CONNECTING, prefs.getLong("lastSync", 0L))
        val root = FirebaseFirestore.getInstance().collection("users").document(id)
        var tasksStarted = false
        listeners += root.collection("lists").addSnapshotListener { snap, e ->
            if (e != null) return@addSnapshotListener fail(e)
            snap ?: return@addSnapshotListener
            val changes = snap.documentChanges.filter { it.type != DocumentChange.Type.REMOVED && !it.document.metadata.hasPendingWrites() }
            scope.launch {
                lock.withLock { changes.forEach { applyList(it.document.id, it.document.data) } }
                // Tasks after the first lists, so a task finds its list.
                if (!tasksStarted) {
                    tasksStarted = true
                    listeners += root.collection("tasks").addSnapshotListener { tSnap, tErr ->
                        if (tErr != null) return@addSnapshotListener fail(tErr)
                        tSnap ?: return@addSnapshotListener
                        val tChanges = tSnap.documentChanges.filter { it.type != DocumentChange.Type.REMOVED && !it.document.metadata.hasPendingWrites() }
                        scope.launch {
                            lock.withLock { tChanges.forEach { applyTask(it.document.id, it.document.data) } }
                            synced()
                        }
                    }
                }
            }
        }
        pushJob = scope.launch {
            push()
            dao.observeLastChange().drop(1).debounce(1500).collect { push() }
        }
    }

    fun stop() {
        listeners.forEach { it.remove() }
        listeners.clear()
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

    private suspend fun push() = lock.withLock {
        val id = uid ?: return@withLock
        try {
            val since = prefs.getLong("pushed", 0L)
            val lists = dao.listsChangedSince(since)
            val tasks = dao.tasksChangedSince(since)
            val tombs = dao.tombstonesSince(since)
            if (lists.isEmpty() && tasks.isEmpty() && tombs.isEmpty()) return@withLock
            val listSync = dao.allLists().associate { it.id to it.syncId }
            val root = FirebaseFirestore.getInstance().collection("users").document(id)
            val writes = mutableListOf<Pair<com.google.firebase.firestore.DocumentReference, Map<String, Any?>>>()
            // Rows that just came from the cloud carry another phone's clock: neither sent back nor used for the mark.
            val ownLists = lists.filter { fromCloud[it.syncId] != it.updatedAt }
            val ownTasks = tasks.filter { fromCloud[it.syncId] != it.updatedAt }
            ownLists.forEach { writes += root.collection("lists").document(it.syncId!!) to SyncCodec.list(it) }
            ownTasks.forEach {
                writes += root.collection("tasks").document(it.syncId!!) to SyncCodec.task(it, it.listId?.let { l -> listSync[l] })
            }
            tombs.forEach { writes += root.collection(if (it.kind == "list") "lists" else "tasks").document(it.syncId) to SyncCodec.deleted(it.at) }
            // Firestore accepts the batch into its offline queue at once; there is no need to wait for the server.
            writes.chunked(400).forEach { chunk ->
                val batch = FirebaseFirestore.getInstance().batch()
                chunk.forEach { (doc, data) -> batch.set(doc, data) }
                batch.commit().addOnFailureListener { fail(it) }
            }
            val newest = (ownLists.map { it.updatedAt } + ownTasks.map { it.updatedAt } + tombs.map { it.at } + since).max()
            prefs.edit().putLong("pushed", newest).apply()
            synced()
        } catch (e: Exception) {
            fail(e)
        }
    }

    private suspend fun applyList(syncId: String, m: Map<String, Any?>) {
        val local = dao.listBySync(syncId)
        if (SyncCodec.isDeleted(m)) {
            if (local != null) {
                dao.detachTasks(local.id)
                dao.deleteListBySync(syncId)
            }
            return
        }
        if (!SyncCodec.isNewer(SyncCodec.updatedAt(m), local?.updatedAt)) return
        val list = SyncCodec.toList(syncId, m, local)
        fromCloud[syncId] = list.updatedAt
        if (local == null) dao.insertList(list.copy(id = 0)) else dao.updateList(list)
    }

    private suspend fun applyTask(syncId: String, m: Map<String, Any?>) {
        val local = dao.taskBySync(syncId)
        if (SyncCodec.isDeleted(m)) {
            if (local != null) {
                scheduler.cancel(local.id)
                dao.deleteTaskBySync(syncId)
            }
            return
        }
        if (!SyncCodec.isNewer(SyncCodec.updatedAt(m), local?.updatedAt)) return
        val listId = (m["list"] as? String)?.let { dao.listBySync(it)?.id }
        val merged = SyncCodec.toTask(syncId, m, local, listId)
        val task = merged.copy(remindAt = if (merged.done) null else TaskTime.computeRemindAt(merged))
        fromCloud[syncId] = task.updatedAt
        val saved = if (local == null) task.copy(id = dao.insertTask(task.copy(id = 0))) else task.also { dao.updateTask(it) }
        scheduler.schedule(saved, allowRecentPast = false)
        // Done on another phone: a repeating reminder here lines up its next occurrence.
        val series = local?.seriesId
        if (series != null && !local.done && saved.done) context.app.repository.advanceSeries(series, local)
    }

    companion object {
        private const val TAG = "Sync"
    }
}
