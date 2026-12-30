package com.londkirs.mazkirut.util

/**
 * "כרטיס מיקוד": how long the app on the screen has been there without a break.
 * Pure logic over usage events, so it can be tested without Android.
 */
object FocusWatch {

    enum class Kind { FOREGROUND, BACKGROUND, SCREEN_OFF }

    data class Event(val pkg: String, val kind: Kind, val at: Long)

    /** The app on the screen now and since when it has been there continuously. */
    data class Session(val pkg: String, val since: Long)

    /** A visit to another app shorter than this does not break the session (a quick look at a message). */
    const val SHORT_BREAK_MS = 45_000L

    /**
     * [ignored] = packages that never start or break a session (this app, the launcher, system UI).
     * Returns null when the screen is off or nothing is in the foreground.
     */
    fun current(events: List<Event>, ignored: Set<String> = emptySet()): Session? {
        var pkg: String? = null
        var since = 0L
        // The app that was on screen before a short visit elsewhere, and when that visit began.
        var previous: Session? = null
        var leftAt = 0L
        for (e in events.sortedBy { it.at }) {
            when (e.kind) {
                Kind.SCREEN_OFF -> { pkg = null; previous = null }
                Kind.FOREGROUND -> {
                    if (e.pkg in ignored || e.pkg == pkg) continue
                    val back = previous
                    if (back != null && back.pkg == e.pkg && e.at - leftAt <= SHORT_BREAK_MS) {
                        pkg = back.pkg; since = back.since; previous = null
                    } else {
                        if (pkg != null) { previous = Session(pkg, since); leftAt = e.at }
                        pkg = e.pkg; since = e.at
                    }
                }
                Kind.BACKGROUND -> Unit
            }
        }
        return pkg?.let { Session(it, since) }
    }

    /**
     * Whether to show the card now. [watched] = apps the user chose; [limitMin] = minutes;
     * [snoozedUntil] = "עוד רבע שעה"; [shownForSince] = the session start the card was already shown for
     * (and answered "אני בסדר"), so the same session is not interrupted twice.
     */
    fun shouldShow(
        session: Session?, now: Long, watched: Set<String>, limitMin: Int,
        snoozedUntil: Long, shownForSince: Long,
    ): Boolean {
        if (session == null || session.pkg !in watched) return false
        if (now < snoozedUntil) return false
        if (session.since == shownForSince) return false
        return now - session.since >= limitMin * 60_000L
    }

    /** The task the card suggests: overdue or today (earliest first), else the most important open one. */
    fun nextTask(tasks: List<com.londkirs.mazkirut.data.model.Task>, today: Long): com.londkirs.mazkirut.data.model.Task? {
        val open = tasks.filter { !it.done && it.quantity.isEmpty() }
        return open.filter { it.dueDate != null && it.dueDate <= today }
            .sortedWith(compareBy({ it.dueDate }, { it.dueTime ?: Int.MAX_VALUE }, { -it.priority }))
            .firstOrNull()
            ?: open.filter { it.dueDate == null }.sortedWith(compareBy({ -it.priority }, { it.createdAt })).firstOrNull()
    }
}
