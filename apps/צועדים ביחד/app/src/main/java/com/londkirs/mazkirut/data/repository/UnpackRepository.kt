package com.londkirs.mazkirut.data.repository

import android.content.Context
import com.londkirs.mazkirut.ai.AiException
import com.londkirs.mazkirut.ai.Gemini
import com.londkirs.mazkirut.app
import com.londkirs.mazkirut.data.model.DrawerItem
import com.londkirs.mazkirut.data.model.Draft
import com.londkirs.mazkirut.data.model.Habit
import com.londkirs.mazkirut.data.model.ListKind
import com.londkirs.mazkirut.data.model.Miss
import com.londkirs.mazkirut.data.model.Project
import com.londkirs.mazkirut.data.model.Series
import com.londkirs.mazkirut.data.model.Task
import com.londkirs.mazkirut.util.DayClock
import com.londkirs.mazkirut.util.ItemType
import com.londkirs.mazkirut.util.Unpack
import com.londkirs.mazkirut.util.UnpackItem
import com.londkirs.mazkirut.util.withRule
import kotlinx.coroutines.flow.first
import java.time.LocalDateTime

/** What happened with one "לפרוק". */
data class UnpackResult(
    val transcript: String,
    val saved: List<UnpackItem>,
    val toReview: Int,
    /** Understood on the phone, without Gemini. */
    val offline: Boolean,
    /** Why Gemini was not used, if it was meant to be. */
    val note: String? = null,
)

/** Turns free speech or text into tasks, shopping, drawer notes, habits and projects. */
class UnpackRepository(private val context: Context) {
    private val app get() = context.app
    private val dao get() = app.database.captureDao()

    val drafts = dao.observeDrafts()
    val misses = dao.observeMisses()

    private fun words(): List<String> = app.settings.value.personalWords.split(',', '\n').map { it.trim() }.filter { it.isNotEmpty() }

    /** With a Gemini key the model understands; otherwise (or if it fails) the phone does. */
    suspend fun process(text: String, wav: ByteArray? = null): UnpackResult {
        val now = LocalDateTime.now()
        val today = DayClock.logicalToday(now, app.settings.value.dayEndsHour)
        var note: String? = null
        var transcript = text
        val items: List<UnpackItem> = if (Gemini.hasKey(context)) {
            try {
                val (t, list) = Unpack.parse(geminiCall(text, wav, now, today))
                if (t.isNotBlank()) transcript = t
                list
            } catch (e: Exception) {
                note = (e as? AiException)?.message ?: "Gemini לא ענה כמו שצריך"
                null
            } ?: Unpack.offline(text, now)
        } else Unpack.offline(text, now)
        val offline = note != null || !Gemini.hasKey(context)
        val saved = mutableListOf<UnpackItem>()
        var review = 0
        for (item in items) {
            if (item.autoSave) { apply(item); saved += item }
            else { dao.insertDraft(Draft.of(item, transcript)); review++ }
        }
        return UnpackResult(transcript, saved, review, offline, note)
    }

    private suspend fun geminiCall(text: String, wav: ByteArray?, now: LocalDateTime, today: java.time.LocalDate): String {
        val hint = words().takeIf { it.isNotEmpty() }?.let { "\n\nשמות ומילים שחוזרים אצלי; מילה שנשמעת דומה היא כנראה אחת מהן: " + it.joinToString(", ") }.orEmpty()
        val parts = buildList {
            if (wav != null) add(org.json.JSONObject().put("inlineData", org.json.JSONObject().put("mimeType", "audio/wav").put("data", android.util.Base64.encodeToString(wav, android.util.Base64.NO_WRAP))))
            add(Gemini.textPart(if (wav != null) "תמלל את ההקלטה וחלץ ממנה פריטים.$hint" else "זה מה שהמשתמש כתב או אמר (אולי בתמלול אוטומטי עם טעויות שמיעה; הבן לפי ההקשר):\n\n$text$hint"))
        }
        return Gemini.generate(context, Gemini.request(Unpack.systemPrompt(now, today), listOf(Gemini.userTurn(*parts.toTypedArray())), Unpack.schema()))
    }

    /** Saves one item where it belongs. */
    suspend fun apply(item: UnpackItem) {
        val s = app.settings.value
        val today = DayClock.logicalToday(LocalDateTime.now(), s.dayEndsHour).toEpochDay()
        when (item.type) {
            ItemType.TASK, ItemType.EVENT -> app.repository.save(
                Task(
                    title = item.title, note = item.details, priority = item.priority,
                    dueDate = item.dueDate ?: item.dueTime?.let { today }, dueTime = item.dueTime, reminderOn = item.dueTime != null,
                    alertType = s.defaultAlertType.name, remindBeforeMin = s.defaultRemindBeforeMin,
                )
            )
            ItemType.REPEAT -> {
                val rule = item.rule(today)
                app.repository.saveSeries(
                    Series(title = item.title, note = item.details, priority = item.priority, alertType = s.defaultAlertType.name, kind = rule.kind.name, startDay = rule.startDay)
                        .withRule(rule)
                )
            }
            ItemType.HABIT -> app.goals.saveHabit(Habit(title = item.title, timeMinutes = item.dueTime))
            ItemType.PROJECT -> app.goals.saveProject(Project(title = item.title, goal = item.details, targetDay = item.dueDate))
            ItemType.SHOPPING -> {
                val lists = app.database.taskDao().observeLists().first()
                val listId = lists.firstOrNull { it.listKind == ListKind.SHOPPING }?.id ?: app.repository.addList("קניות", ListKind.SHOPPING)
                val parsed = com.londkirs.mazkirut.util.QuickParse.shopping(item.title)
                app.repository.save(Task(title = parsed.title, quantity = parsed.quantity, listId = listId, note = item.details))
            }
            ItemType.PERSON, ItemType.INFO, ItemType.NOTE -> app.database.drawerDao().insert(
                DrawerItem(
                    section = item.drawerSection.name,
                    text = listOf(item.title, item.details).filter { it.isNotBlank() }.joinToString(" · "),
                    person = item.person, amount = item.amount,
                )
            )
        }
    }

    suspend fun approve(draft: Draft, edited: UnpackItem = draft.toItem()) {
        apply(edited)
        dao.deleteDraft(draft.id)
    }

    suspend fun approveAll(drafts: List<Draft>) = drafts.forEach { approve(it) }
    suspend fun drop(draft: Draft) = dao.deleteDraft(draft.id)
    suspend fun update(draft: Draft) = dao.updateDraft(draft)

    /** "הבין לא נכון": logged with what was said, then the draft goes. */
    suspend fun misunderstood(draft: Draft, meant: String = "") {
        dao.insertMiss(Miss(kind = "UNDERSTOOD", got = "${draft.source} → ${draft.title}", meant = meant))
        dao.deleteDraft(draft.id)
    }

    /** "שמע לא נכון": the word that came out, and the right one; the right one joins the personal words. */
    suspend fun misheard(got: String, meant: String) {
        dao.insertMiss(Miss(kind = "HEARD", got = got, meant = meant))
        val m = meant.trim()
        if (m.isNotEmpty() && m !in words()) app.settings.update { it.copy(personalWords = (words() + m).joinToString(", ")) }
    }

    suspend fun deleteMiss(miss: Miss) = dao.deleteMiss(miss.id)
}
