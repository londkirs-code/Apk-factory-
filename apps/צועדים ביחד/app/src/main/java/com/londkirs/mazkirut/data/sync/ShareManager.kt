package com.londkirs.mazkirut.data.sync

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.google.firebase.firestore.DocumentChange
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import com.londkirs.mazkirut.R
import com.londkirs.mazkirut.alarm.Notifications
import com.londkirs.mazkirut.alarm.Permissions
import com.londkirs.mazkirut.app
import com.londkirs.mazkirut.data.model.Activity
import com.londkirs.mazkirut.data.model.AlertType
import com.londkirs.mazkirut.data.model.Handoff
import com.londkirs.mazkirut.data.model.Person
import com.londkirs.mazkirut.data.model.PersonStatus
import com.londkirs.mazkirut.data.model.Task
import com.londkirs.mazkirut.data.model.TaskList
import com.londkirs.mazkirut.ui.MainActivity
import com.londkirs.mazkirut.util.Members
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import java.time.LocalDateTime

/**
 * "ביחד": connections between people (mutual approval), and the inbox through which tasks, nudges and
 * "done" feedback travel between them. Shared lists themselves are synced by [SyncManager].
 * There is no server: while the app runs, a live listener delivers at once; otherwise a check every
 * quarter of an hour ([PollReceiver]) picks things up.
 */
class ShareManager(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val lock = Mutex()
    private val social by lazy { context.app.database.socialDao() }
    private val db get() = FirebaseFirestore.getInstance()
    private val prefs = context.getSharedPreferences("share", Context.MODE_PRIVATE)
    private val listeners = mutableListOf<ListenerRegistration>()
    private var uid: String? = null

    private fun me() = Account.current()
    private fun myName() = me()?.let { it.name.ifBlank { it.email } }.orEmpty()

    fun start(id: String) {
        stop()
        uid = id
        PollReceiver.schedule(context)
        scope.launch { registerProfile() }
        listeners += db.collection("connections").whereArrayContains("members", id).addSnapshotListener { snap, e ->
            if (e != null) { Log.e(TAG, "connections", e); return@addSnapshotListener }
            snap ?: return@addSnapshotListener
            val changes = snap.documentChanges.map { Triple(it.document.id, it.document.data, it.type == DocumentChange.Type.REMOVED) }
            scope.launch { lock.withLock { changes.forEach { (pair, data, removed) -> applyConnection(pair, data, removed) } } }
        }
        listeners += db.collection("inbox").document(id).collection("items").addSnapshotListener { snap, e ->
            if (e != null) { Log.e(TAG, "inbox", e); return@addSnapshotListener }
            snap ?: return@addSnapshotListener
            val items = snap.documentChanges.filter { it.type == DocumentChange.Type.ADDED }.map { it.document.id to it.document.data }
            scope.launch { lock.withLock { items.forEach { (itemId, data) -> receive(itemId, data) } } }
        }
    }

    fun stop() {
        listeners.forEach { it.remove() }
        listeners.clear()
        uid = null
    }

    /** Signed out: the people and their requests leave this phone with the account. */
    fun signedOut() {
        stop()
        PollReceiver.cancel(context)
        scope.launch { social.clearPeople() }
    }

    /** One check (from [PollReceiver], when the app is closed). Waits a few seconds at most. */
    suspend fun pollOnce() {
        val id = Account.current()?.uid ?: return
        withTimeoutOrNull(8_000) {
            val conns = db.collection("connections").whereArrayContains("members", id).get().await()
            val items = db.collection("inbox").document(id).collection("items").get().await()
            lock.withLock {
                val known = conns.documents.map { it.id }.toSet()
                conns.documents.forEach { applyConnection(it.id, it.data.orEmpty(), removed = false) }
                // A connection that is gone (the other side disconnected).
                social.people().filter { Members.pairId(id, it.uid) !in known }.forEach { social.deletePerson(it.uid) }
                items.documents.forEach { receive(it.id, it.data.orEmpty()) }
            }
        }
    }

    /** So that others can find me by email, and see my name. */
    private suspend fun registerProfile() {
        val u = me() ?: return
        if (u.email.isBlank()) return
        try {
            db.collection("profiles").document(u.uid)
                .set(mapOf("name" to u.name, "email" to u.email, "updatedAt" to System.currentTimeMillis()), SetOptions.merge()).await()
            db.collection("emails").document(Members.emailKey(u.email)).set(mapOf("uid" to u.uid)).await()
        } catch (e: Exception) {
            Log.e(TAG, "profile", e)
        }
    }

    // ---- Connections ----

    sealed interface InviteResult {
        data object Sent : InviteResult
        data object NotFound : InviteResult
        data object Self : InviteResult
        data object Already : InviteResult
        data class Failed(val message: String) : InviteResult
    }

    /** "להזמין לפי מייל": the other side approves before anything can be sent. */
    suspend fun invite(email: String): InviteResult {
        val id = uid ?: return InviteResult.Failed("צריך להיכנס לחשבון קודם")
        return try {
            val key = Members.emailKey(email)
            val other = db.collection("emails").document(key).get().await().getString("uid") ?: return InviteResult.NotFound
            if (other == id) return InviteResult.Self
            if (social.person(other) != null) return InviteResult.Already
            val name = db.collection("profiles").document(other).get().await().getString("name").orEmpty()
            val members = listOf(id, other).sorted()
            db.collection("connections").document(Members.pairId(id, other)).set(
                mapOf(
                    "members" to members, "from" to id, "status" to "pending",
                    "names" to mapOf(id to myName()), "emails" to mapOf(id to me()?.email.orEmpty(), other to key),
                    "createdAt" to System.currentTimeMillis(),
                )
            ).await()
            social.putPerson(Person(uid = other, name = name.ifBlank { key }, email = key, status = PersonStatus.I_ASKED.name))
            InviteResult.Sent
        } catch (e: Exception) {
            Log.e(TAG, "invite", e)
            InviteResult.Failed(e.message ?: "שגיאה")
        }
    }

    suspend fun accept(person: Person) = guarded {
        val id = uid ?: return@guarded
        db.collection("connections").document(Members.pairId(id, person.uid))
            .update(mapOf("status" to "accepted", "names.$id" to myName())).await()
        social.putPerson(person.copy(status = PersonStatus.ACCEPTED.name, since = System.currentTimeMillis()))
        activity("🤝 התחברת עם ${Members.shortName(person.name)}", person.uid)
    }

    /** Declining a request and disconnecting are the same: the connection is removed for both. */
    suspend fun disconnect(person: Person) = guarded {
        val id = uid ?: return@guarded
        db.collection("connections").document(Members.pairId(id, person.uid)).delete().await()
        social.deletePerson(person.uid)
    }

    private suspend fun applyConnection(pair: String, data: Map<String, Any?>, removed: Boolean) {
        val id = uid ?: Account.current()?.uid ?: return
        val other = Members.otherOf(pair, id) ?: return
        val before = social.person(other)
        if (removed) {
            social.deletePerson(other)
            return
        }
        @Suppress("UNCHECKED_CAST")
        val names = (data["names"] as? Map<String, Any?>).orEmpty()
        @Suppress("UNCHECKED_CAST")
        val emails = (data["emails"] as? Map<String, Any?>).orEmpty()
        val status = when {
            data["status"] == "accepted" -> PersonStatus.ACCEPTED
            data["from"] == id -> PersonStatus.I_ASKED
            else -> PersonStatus.ASKED_ME
        }
        val name = (names[other] as? String).orEmpty().ifBlank { before?.name.orEmpty() }.ifBlank { (emails[other] as? String).orEmpty() }
        social.putPerson(
            Person(
                uid = other, name = name, email = (emails[other] as? String) ?: before?.email.orEmpty(),
                status = status.name, since = before?.since ?: System.currentTimeMillis(), sentCount = before?.sentCount ?: 0,
            )
        )
        val short = Members.shortName(name)
        if (status == PersonStatus.ASKED_ME && before == null) {
            notify("$short רוצה להתחבר איתך", "אפשר לאשר בלשונית ביחד", pair.hashCode())
        }
        if (status == PersonStatus.ACCEPTED && before?.status == PersonStatus.I_ASKED.name) {
            notify("$short אישר/ה את החיבור", "עכשיו אפשר לשתף ולשלוח משימות", pair.hashCode())
            activity("🤝 $short אישר/ה את החיבור", other)
        }
    }

    // ---- Sending ----

    /** "העבר": the task becomes theirs. I get told when they finish it. */
    suspend fun transfer(task: Task, to: Person) = guarded {
        send(to, "transfer", task, task.alertType)
        social.putHandoff(Handoff(ref = task.syncId ?: "t${task.id}", peerUid = to.uid, peerName = to.name, title = task.title, outgoing = true))
        context.app.repository.delete(task.id)
        social.countSent(to.uid)
        activity("➡️ העברת ל${Members.shortName(to.name)}: \"${task.title}\"", to.uid)
    }

    /** "הקפץ התראה": they get a reminder about it now, of the kind I choose (up to the limit they set). */
    suspend fun nudge(task: Task, to: Person, type: AlertType) = guarded {
        send(to, "nudge", task, type.name)
        social.countSent(to.uid)
        activity("🔔 הקפצת ל${Members.shortName(to.name)}: \"${task.title}\"", to.uid)
    }

    /**
     * "שתף": the task stays mine, and they see it and can mark it done. It moves into the list I share with
     * that person ("נועה ואני"), which is made the first time.
     */
    suspend fun shareTask(task: Task, with: Person) = guarded {
        val list = pairList(with)
        context.app.repository.save(task.copy(listId = list.id))
        social.countSent(with.uid)
        activity("👥 שיתפת עם ${Members.shortName(with.name)}: \"${task.title}\"", with.uid)
    }

    /** Shares a list with people (I stay its owner). */
    suspend fun shareList(list: TaskList, people: List<Person>) = guarded {
        val id = uid ?: return@guarded
        val members = Members.decode(list.members) + (id to myName()) + people.associate { it.uid to it.name }
        context.app.database.taskDao().updateList(list.copy(shared = true, owner = list.owner ?: id, members = Members.encode(members)))
        // Its tasks move with it on the next sync (each task is re-sent under the shared list).
        context.app.database.taskDao().tasksIn(list.id).forEach { context.app.database.taskDao().updateTask(it) }
        people.forEach { social.countSent(it.uid) }
    }

    private suspend fun pairList(with: Person): TaskList {
        val id = uid ?: error("not signed in")
        val dao = context.app.database.taskDao()
        val want = setOf(id, with.uid)
        context.app.database.syncDao().allLists().firstOrNull { it.shared && Members.decode(it.members).keys == want }?.let { return it }
        val name = "${Members.shortName(with.name)} ואני"
        val newId = dao.insertList(
            TaskList(name = name, shared = true, owner = id, members = Members.encode(mapOf(id to myName(), with.uid to with.name)))
        )
        return dao.getList(newId)!!
    }

    private suspend fun send(to: Person, type: String, task: Task, alert: String) {
        val id = uid ?: error("not signed in")
        db.collection("inbox").document(to.uid).collection("items").add(
            mapOf(
                "type" to type, "from" to id, "fromName" to myName(), "ref" to (task.syncId ?: "t${task.id}"),
                "title" to task.title, "note" to task.note, "priority" to task.priority,
                "dueDate" to task.dueDate, "dueTime" to task.dueTime, "reminderOn" to task.reminderOn,
                "remindBeforeMin" to task.remindBeforeMin, "alertType" to alert, "emoji" to task.emoji,
                "createdAt" to System.currentTimeMillis(),
            )
        ).await()
    }

    /** A task that came from someone was finished here: tell them. */
    suspend fun onDone(task: Task) {
        val from = task.fromUid ?: return
        val id = uid ?: return
        // An incoming task's syncId is "in-<the sender's syncId>"; only transfers have a handoff to report on.
        val senderRef = task.syncId?.removePrefix("in-") ?: return
        val handoff = social.handoff("in:$senderRef") ?: return
        if (handoff.done) return
        try {
            db.collection("inbox").document(from).collection("items").add(
                mapOf("type" to "done", "from" to id, "fromName" to myName(), "ref" to senderRef, "title" to task.title, "createdAt" to System.currentTimeMillis())
            ).await()
            social.putHandoff(handoff.copy(done = true, doneAt = System.currentTimeMillis()))
        } catch (e: Exception) {
            Log.e(TAG, "feedback", e)
        }
    }

    // ---- Receiving ----

    private suspend fun receive(itemId: String, m: Map<String, Any?>) {
        val id = uid ?: Account.current()?.uid ?: return
        val seen = prefs.getStringSet("seen", emptySet()).orEmpty()
        if (itemId in seen) return
        val from = m["from"] as? String ?: return
        val fromName = (m["fromName"] as? String).orEmpty()
        val short = Members.shortName(fromName)
        val title = (m["title"] as? String).orEmpty()
        val ceiling = context.app.settings.value.incomingMax
        val sent = AlertType.from(m["alertType"] as? String)
        when (m["type"]) {
            "transfer" -> {
                val ref = (m["ref"] as? String) ?: itemId
                incomingTask(ref, m, from, fromName, Members.capAlert(sent, ceiling), now = false)
                social.putHandoff(Handoff(ref = "in:$ref", peerUid = from, peerName = fromName, title = title, outgoing = false))
                notify("$short העביר/ה לך משימה", title, itemId.hashCode())
                activity("📥 $short העביר/ה לך: \"$title\"", from)
            }
            "nudge" -> {
                val type = Members.capAlert(sent, ceiling)
                val local = (m["ref"] as? String)?.let { context.app.database.syncDao().taskBySync(it) }
                if (local != null && !local.done) {
                    val quiet = com.londkirs.mazkirut.util.Holidays.quietNow(context.app.settings.value)
                    if (!quiet) Notifications.showReminder(context, local.copy(alertType = type.name, title = "$short: ${local.title}"), context.app.settings.value)
                } else {
                    // A task they have and I don't: it arrives as a reminder now.
                    incomingTask((m["ref"] as? String) ?: itemId, m, from, fromName, type, now = true)
                }
                activity("🔔 $short הקפיץ/ה לך: \"$title\"", from)
            }
            "done" -> {
                val ref = m["ref"] as? String
                ref?.let { social.handoff(it) }?.let { social.putHandoff(it.copy(done = true, doneAt = System.currentTimeMillis())) }
                notify("$short סיים/ה: $title", "המשימה שהעברת בוצעה", itemId.hashCode())
                activity("✅ $short סיים/ה: \"$title\"", from)
            }
        }
        prefs.edit().putStringSet("seen", (seen + itemId).toList().takeLast(300).toSet()).apply()
        try { db.collection("inbox").document(id).collection("items").document(itemId).delete() } catch (_: Exception) { }
    }

    /**
     * The task that came in, saved here once (even if the item is read twice): its syncId is "in-<sender's syncId>".
     * [now] = remind right away.
     */
    private suspend fun incomingTask(senderRef: String, m: Map<String, Any?>, from: String, fromName: String, type: AlertType, now: Boolean): Task {
        val syncId = "in-$senderRef"
        context.app.database.syncDao().taskBySync(syncId)?.let { return it }
        val at = LocalDateTime.now().plusMinutes(1)
        val base = Task(
            title = (m["title"] as? String).orEmpty().ifBlank { "משימה" }, note = (m["note"] as? String).orEmpty(),
            priority = (m["priority"] as? Number)?.toInt() ?: 0, emoji = (m["emoji"] as? String).orEmpty(),
            dueDate = if (now) at.toLocalDate().toEpochDay() else (m["dueDate"] as? Number)?.toLong(),
            dueTime = if (now) at.hour * 60 + at.minute else (m["dueTime"] as? Number)?.toInt(),
            reminderOn = now || m["reminderOn"] == true, remindBeforeMin = if (now) 0 else (m["remindBeforeMin"] as? Number)?.toInt() ?: 0,
            alertType = type.name, fromUid = from, fromName = fromName, syncId = syncId,
        )
        return context.app.repository.save(base)
    }

    private suspend fun activity(text: String, peer: String?) {
        social.addActivity(Activity(text = text, peerUid = peer))
        social.trimActivity(System.currentTimeMillis() - 60L * 86_400_000L)
    }

    private fun notify(title: String, text: String, id: Int) {
        if (!Permissions.notificationsAllowed(context)) return
        val open = PendingIntent.getActivity(
            context, 7300, Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val n = NotificationCompat.Builder(context, Notifications.CHANNEL_TOGETHER)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        try { NotificationManagerCompat.from(context).notify(NOTIFY_BASE + (id and 0xffff), n) } catch (_: SecurityException) { }
    }

    /** Runs a cloud action; errors go to the log and come back as false. */
    private suspend fun guarded(block: suspend () -> Unit): Boolean = try {
        block(); true
    } catch (e: Exception) {
        Log.e(TAG, "action", e); false
    }

    /** The check every quarter of an hour while the app is closed (no server, so nothing can wake the phone). */
    class PollReceiver : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val pending = goAsync()
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                try {
                    if (Account.configured(context) && Account.current() != null) context.app.share.pollOnce()
                } catch (e: Exception) {
                    Log.e(TAG, "poll", e)
                } finally {
                    pending.finish()
                }
            }
        }

        companion object {
            private fun pending(context: Context) = PendingIntent.getBroadcast(
                context, 7301, Intent(context, PollReceiver::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            fun schedule(context: Context) {
                context.getSystemService(AlarmManager::class.java)?.setInexactRepeating(
                    AlarmManager.ELAPSED_REALTIME_WAKEUP, SystemClock.elapsedRealtime() + AlarmManager.INTERVAL_FIFTEEN_MINUTES,
                    AlarmManager.INTERVAL_FIFTEEN_MINUTES, pending(context),
                )
            }

            fun cancel(context: Context) {
                context.getSystemService(AlarmManager::class.java)?.cancel(pending(context))
            }
        }
    }

    companion object {
        private const val TAG = "Share"
        private const val NOTIFY_BASE = 1_800_000_000
    }
}
