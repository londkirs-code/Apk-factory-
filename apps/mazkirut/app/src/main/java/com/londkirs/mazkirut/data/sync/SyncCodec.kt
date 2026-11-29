package com.londkirs.mazkirut.data.sync

import com.londkirs.mazkirut.data.model.Task
import com.londkirs.mazkirut.data.model.TaskList

/**
 * Task and list <-> cloud document (plain maps, so nothing depends on reflection or R8).
 * Synced: what the user typed and chose. Not synced: things that only make sense on one phone
 * (the photo file, the reminder's exact alarm time, links to repeating reminders and projects).
 */
object SyncCodec {
    const val DELETED = "deleted"
    const val UPDATED = "updatedAt"

    fun task(t: Task, listSyncId: String?): Map<String, Any?> = mapOf(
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
        UPDATED to t.updatedAt,
        DELETED to false,
    )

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
    fun toTask(syncId: String, m: Map<String, Any?>, local: Task?, listId: Long?): Task {
        val base = local ?: Task(title = "")
        return base.copy(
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

    /** A remote change is applied only when it is newer than what is here. */
    fun isNewer(remoteUpdatedAt: Long, localUpdatedAt: Long?) = localUpdatedAt == null || remoteUpdatedAt > localUpdatedAt

    private fun str(v: Any?) = v as? String
    private fun long(v: Any?): Long? = (v as? Number)?.toLong()
    private fun int(v: Any?): Int? = (v as? Number)?.toInt()
}
