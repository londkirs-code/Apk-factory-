package com.londkirs.mazkirut.data.sync

import com.londkirs.mazkirut.data.model.DayBlock
import com.londkirs.mazkirut.data.model.DrawerItem
import com.londkirs.mazkirut.data.model.Habit
import com.londkirs.mazkirut.data.model.HabitLog
import com.londkirs.mazkirut.data.model.Project
import com.londkirs.mazkirut.data.model.Series
import com.londkirs.mazkirut.data.model.Task
import com.londkirs.mazkirut.data.model.TaskList
import com.londkirs.mazkirut.data.model.Track

/**
 * Task and list <-> cloud document (plain maps, so nothing depends on reflection or R8).
 * Synced: what the user typed and chose. Links between rows (list, repeating reminder, project, goal, habit)
 * travel as the other row's syncId. Not synced: what only makes sense on one phone (photo files, the exact alarm time).
 */
object SyncCodec {
    const val DELETED = "deleted"
    const val UPDATED = "updatedAt"
    const val MOVED = "movedTo"

    /** Links of a task, as syncIds of the rows they point to. */
    data class TaskLinks(val list: String? = null, val series: String? = null, val project: String? = null)

    fun task(t: Task, listSyncId: String?, links: TaskLinks = TaskLinks(list = listSyncId)): Map<String, Any?> = mapOf(
        "series" to links.series,
        "project" to links.project,
        "stepOrder" to t.stepOrder,
        "title" to t.title,
        "note" to t.note,
        "list" to listSyncId,
        "priority" to t.priority,
        "dueDate" to t.dueDate,
        "dueTime" to t.dueTime,
        "reminderOn" to t.reminderOn,
        "remindBeforeMin" to t.remindBeforeMin,
        "alertType" to t.alertType,
        "done" to t.done,
        "doneAt" to t.doneAt,
        "dismissed" to t.dismissed,
        "createdAt" to t.createdAt,
        "quantity" to t.quantity,
        "snoozeCount" to t.snoozeCount,
        "emoji" to t.emoji,
        "actionTarget" to t.actionTarget,
        "fromUid" to t.fromUid,
        "fromName" to t.fromName,
        "addedBy" to t.addedBy,
        "addedByName" to t.addedByName,
        "doneBy" to if (t.done) t.doneBy else null,
        "doneByName" to if (t.done) t.doneByName else "",
        UPDATED to t.updatedAt,
        DELETED to false,
    )

    /** A shared list in shared/{syncId}: members as a list (for the rules and the query) and their names. */
    fun sharedList(l: TaskList, members: Map<String, String>): Map<String, Any?> = mapOf(
        "name" to l.name,
        "kind" to l.kind,
        "createdAt" to l.createdAt,
        "owner" to l.owner,
        "members" to members.keys.sorted(),
        "names" to members,
        UPDATED to l.updatedAt,
        DELETED to false,
    )

    /** Members of a shared list document: uid -> name. */
    @Suppress("UNCHECKED_CAST")
    fun membersOf(m: Map<String, Any?>): Map<String, String> {
        val uids = (m["members"] as? List<*>)?.filterIsInstance<String>().orEmpty()
        val names = (m["names"] as? Map<String, Any?>).orEmpty()
        return uids.associateWith { (names[it] as? String).orEmpty() }
    }

    /** The private copy of something that now lives in a shared list: other phones of the same person skip it. */
    fun moved(at: Long): Map<String, Any?> = mapOf(DELETED to true, MOVED to "shared", UPDATED to at)

    fun isMoved(m: Map<String, Any?>) = m[MOVED] != null

    fun list(l: TaskList): Map<String, Any?> = mapOf(
        "name" to l.name,
        "kind" to l.kind,
        "createdAt" to l.createdAt,
        UPDATED to l.updatedAt,
        DELETED to false,
    )

    fun deleted(at: Long): Map<String, Any?> = mapOf(DELETED to true, UPDATED to at)

    fun isDeleted(m: Map<String, Any?>) = m[DELETED] == true
    fun updatedAt(m: Map<String, Any?>) = long(m[UPDATED]) ?: 0L

    /**
     * The remote task applied over [local] (null = new here). Fields that exist only on this phone are kept.
     * [listId] = the local id of the remote's list, if that list is here.
     */
    fun toTask(syncId: String, m: Map<String, Any?>, local: Task?, listId: Long?, seriesId: Long? = local?.seriesId, projectId: Long? = local?.projectId): Task {
        val base = local ?: Task(title = "")
        return base.copy(
            seriesId = seriesId,
            projectId = projectId,
            stepOrder = if (m.containsKey("stepOrder")) int(m["stepOrder"]) else base.stepOrder,
            title = str(m["title"]) ?: base.title,
            note = str(m["note"]) ?: "",
            listId = listId,
            priority = int(m["priority"]) ?: 0,
            dueDate = long(m["dueDate"]),
            dueTime = int(m["dueTime"]),
            reminderOn = m["reminderOn"] == true,
            remindBeforeMin = int(m["remindBeforeMin"]) ?: 0,
            alertType = str(m["alertType"]) ?: base.alertType,
            done = m["done"] == true,
            doneAt = long(m["doneAt"]),
            dismissed = m["dismissed"] == true,
            createdAt = long(m["createdAt"]) ?: base.createdAt,
            quantity = str(m["quantity"]) ?: "",
            snoozeCount = int(m["snoozeCount"]) ?: 0,
            emoji = str(m["emoji"]) ?: "",
            actionTarget = str(m["actionTarget"]),
            fromUid = if (m.containsKey("fromUid")) str(m["fromUid"]) else base.fromUid,
            fromName = str(m["fromName"]) ?: base.fromName,
            addedBy = if (m.containsKey("addedBy")) str(m["addedBy"]) else base.addedBy,
            addedByName = str(m["addedByName"]) ?: base.addedByName,
            doneBy = str(m["doneBy"]),
            doneByName = str(m["doneByName"]) ?: "",
            syncId = syncId,
            updatedAt = updatedAt(m),
        )
    }

    fun toList(syncId: String, m: Map<String, Any?>, local: TaskList?): TaskList {
        val base = local ?: TaskList(name = "")
        return base.copy(
            name = str(m["name"]) ?: base.name,
            kind = str(m["kind"]) ?: base.kind,
            createdAt = long(m["createdAt"]) ?: base.createdAt,
            syncId = syncId,
            updatedAt = updatedAt(m),
        )
    }

    // ---- Repeating reminders, goals, habits, projects, schedule, drawer ----

    fun series(x: Series, listSyncId: String?): Map<String, Any?> = mapOf(
        "title" to x.title, "note" to x.note, "list" to listSyncId, "priority" to x.priority, "alertType" to x.alertType,
        "kind" to x.kind, "interval" to x.interval, "daysMask" to x.daysMask, "dayOfMonth" to x.dayOfMonth, "month" to x.month,
        "hebrewMonth" to x.hebrewMonth, "hebrewDay" to x.hebrewDay, "times" to x.times, "startDay" to x.startDay,
        "endDay" to x.endDay, "skipShabbat" to x.skipShabbat, "pausedUntil" to x.pausedUntil, "stopped" to x.stopped,
        "createdAt" to x.createdAt, UPDATED to x.updatedAt, DELETED to false,
    )

    fun toSeries(syncId: String, m: Map<String, Any?>, local: Series?, listId: Long?): Series {
        val b = local ?: Series(title = "", kind = str(m["kind"]) ?: "DAILY", startDay = long(m["startDay"]) ?: 0L)
        return b.copy(
            title = str(m["title"]) ?: b.title, note = str(m["note"]) ?: "", listId = listId, priority = int(m["priority"]) ?: 0,
            alertType = str(m["alertType"]) ?: b.alertType, kind = str(m["kind"]) ?: b.kind, interval = int(m["interval"]) ?: 1,
            daysMask = int(m["daysMask"]) ?: 0, dayOfMonth = int(m["dayOfMonth"]) ?: 1, month = int(m["month"]) ?: 1,
            hebrewMonth = int(m["hebrewMonth"]) ?: b.hebrewMonth, hebrewDay = int(m["hebrewDay"]) ?: 1, times = str(m["times"]) ?: b.times,
            startDay = long(m["startDay"]) ?: b.startDay, endDay = long(m["endDay"]), skipShabbat = m["skipShabbat"] == true,
            pausedUntil = long(m["pausedUntil"]), stopped = m["stopped"] == true, createdAt = long(m["createdAt"]) ?: b.createdAt,
            syncId = syncId, updatedAt = updatedAt(m),
        )
    }

    fun track(x: Track): Map<String, Any?> = mapOf(
        "title" to x.title, "why" to x.why, "archived" to x.archived, "createdAt" to x.createdAt, UPDATED to x.updatedAt, DELETED to false,
    )

    fun toTrack(syncId: String, m: Map<String, Any?>, local: Track?): Track {
        val b = local ?: Track(title = "")
        return b.copy(
            title = str(m["title"]) ?: b.title, why = str(m["why"]) ?: "", archived = m["archived"] == true,
            createdAt = long(m["createdAt"]) ?: b.createdAt, syncId = syncId, updatedAt = updatedAt(m),
        )
    }

    fun habit(x: Habit, trackSyncId: String?): Map<String, Any?> = mapOf(
        "title" to x.title, "emoji" to x.emoji, "frequency" to x.frequency, "daysMask" to x.daysMask, "timeMinutes" to x.timeMinutes,
        "windowStart" to x.windowStart, "windowEnd" to x.windowEnd, "alertType" to x.alertType, "track" to trackSyncId,
        "archived" to x.archived, "createdAt" to x.createdAt, UPDATED to x.updatedAt, DELETED to false,
    )

    fun toHabit(syncId: String, m: Map<String, Any?>, local: Habit?, trackId: Long?): Habit {
        val b = local ?: Habit(title = "")
        return b.copy(
            title = str(m["title"]) ?: b.title, emoji = str(m["emoji"]) ?: "", frequency = str(m["frequency"]) ?: b.frequency,
            daysMask = int(m["daysMask"]) ?: 0, timeMinutes = int(m["timeMinutes"]), windowStart = int(m["windowStart"]) ?: b.windowStart,
            windowEnd = int(m["windowEnd"]) ?: b.windowEnd, alertType = str(m["alertType"]) ?: b.alertType, trackId = trackId,
            archived = m["archived"] == true, createdAt = long(m["createdAt"]) ?: b.createdAt, syncId = syncId, updatedAt = updatedAt(m),
        )
    }

    /** A habit's day lives at "<habit syncId>:<day>". */
    fun habitLogId(habitSyncId: String, day: Long) = "$habitSyncId:$day"

    /** (habit syncId, day) from a habit day's document id, or null. */
    fun parseHabitLogId(id: String): Pair<String, Long>? {
        val cut = id.lastIndexOf(':')
        if (cut <= 0) return null
        val day = id.substring(cut + 1).toLongOrNull() ?: return null
        return id.substring(0, cut) to day
    }

    fun habitLog(x: HabitLog): Map<String, Any?> = mapOf("day" to x.day, "status" to x.status, UPDATED to x.at, DELETED to false)

    fun toHabitLog(habitId: Long, day: Long, m: Map<String, Any?>) =
        HabitLog(habitId = habitId, day = day, status = str(m["status"]) ?: "DONE", at = updatedAt(m))

    fun project(x: Project): Map<String, Any?> = mapOf(
        "title" to x.title, "goal" to x.goal, "targetDay" to x.targetDay, "status" to x.status, "createdAt" to x.createdAt,
        "doneAt" to x.doneAt, UPDATED to x.updatedAt, DELETED to false,
    )

    fun toProject(syncId: String, m: Map<String, Any?>, local: Project?): Project {
        val b = local ?: Project(title = "")
        return b.copy(
            title = str(m["title"]) ?: b.title, goal = str(m["goal"]) ?: "", targetDay = long(m["targetDay"]),
            status = str(m["status"]) ?: b.status, createdAt = long(m["createdAt"]) ?: b.createdAt, doneAt = long(m["doneAt"]),
            syncId = syncId, updatedAt = updatedAt(m),
        )
    }

    fun block(x: DayBlock): Map<String, Any?> = mapOf(
        "title" to x.title, "kind" to x.kind, "startMinute" to x.startMinute, "endMinute" to x.endMinute, "daysMask" to x.daysMask,
        UPDATED to x.updatedAt, DELETED to false,
    )

    fun toBlock(syncId: String, m: Map<String, Any?>, local: DayBlock?): DayBlock {
        val b = local ?: DayBlock(title = "", startMinute = 0, endMinute = 0)
        return b.copy(
            title = str(m["title"]) ?: b.title, kind = str(m["kind"]) ?: b.kind, startMinute = int(m["startMinute"]) ?: b.startMinute,
            endMinute = int(m["endMinute"]) ?: b.endMinute, daysMask = int(m["daysMask"]) ?: b.daysMask, syncId = syncId, updatedAt = updatedAt(m),
        )
    }

    fun drawer(x: DrawerItem): Map<String, Any?> = mapOf(
        "section" to x.section, "text" to x.text, "person" to x.person, "amount" to x.amount, "done" to x.done,
        "createdAt" to x.createdAt, "doneAt" to x.doneAt, UPDATED to x.updatedAt, DELETED to false,
    )

    fun toDrawer(syncId: String, m: Map<String, Any?>, local: DrawerItem?): DrawerItem {
        val b = local ?: DrawerItem(section = str(m["section"]) ?: "INFO", text = "")
        return b.copy(
            section = str(m["section"]) ?: b.section, text = str(m["text"]) ?: "", person = str(m["person"]) ?: "",
            amount = (m["amount"] as? Number)?.toDouble(), done = m["done"] == true, createdAt = long(m["createdAt"]) ?: b.createdAt,
            doneAt = long(m["doneAt"]), syncId = syncId, updatedAt = updatedAt(m),
        )
    }

    /** A remote change is applied only when it is newer than what is here. */
    fun isNewer(remoteUpdatedAt: Long, localUpdatedAt: Long?) = localUpdatedAt == null || remoteUpdatedAt > localUpdatedAt

    private fun str(v: Any?) = v as? String
    private fun long(v: Any?): Long? = (v as? Number)?.toLong()
    private fun int(v: Any?): Int? = (v as? Number)?.toInt()
}
