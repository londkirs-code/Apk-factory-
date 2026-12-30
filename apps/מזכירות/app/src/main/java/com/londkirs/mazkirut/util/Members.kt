package com.londkirs.mazkirut.util

import com.londkirs.mazkirut.data.model.AlertType

/** Small pure helpers for "ביחד" (tested without Android or Firebase). */
object Members {

    /** "uid=name" per line, as stored in TaskList.members. */
    fun encode(members: Map<String, String>): String =
        members.entries.sortedBy { it.key }.joinToString("\n") { (uid, name) -> uid + "=" + name.replace("\n", " ") }

    fun decode(text: String): Map<String, String> = text.lineSequence()
        .mapNotNull { line -> line.indexOf('=').takeIf { it > 0 }?.let { line.substring(0, it) to line.substring(it + 1) } }
        .toMap()

    /** The cloud id of a connection: both uids, in order, so either side finds the same document. */
    fun pairId(a: String, b: String): String = if (a < b) "${a}_$b" else "${b}_$a"

    /** The other side of a connection id, or null. */
    fun otherOf(pairId: String, me: String): String? {
        val parts = pairId.split('_')
        if (parts.size != 2 || me !in parts) return null
        return parts.first { it != me }.takeIf { it.isNotEmpty() } ?: parts[0]
    }

    /** "המקבל שולט": a sender's choice, held to the receiver's ceiling. AUTO counts as NORMAL. */
    fun capAlert(sent: AlertType, ceiling: AlertType): AlertType {
        val rank = listOf(AlertType.GENTLE, AlertType.NORMAL, AlertType.FULL_SCREEN, AlertType.ALARM)
        val s = if (sent == AlertType.AUTO) AlertType.NORMAL else sent
        val c = if (ceiling == AlertType.AUTO) AlertType.NORMAL else ceiling
        return if (rank.indexOf(s) <= rank.indexOf(c)) s else c
    }

    /** The first name, for short lines ("נועה סימנה…"). */
    fun shortName(name: String): String = name.trim().substringBefore(' ').ifBlank { name.trim() }.ifBlank { "מישהו" }

    /** Email as a lookup key. */
    fun emailKey(email: String): String = email.trim().lowercase()

    fun looksLikeEmail(email: String) = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$").matches(email.trim())
}
