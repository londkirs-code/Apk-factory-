package com.londkirs.barcodia.ui

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.londkirs.barcodia.core.BarcodeStyle
import com.londkirs.barcodia.core.ContentTemplate
import com.londkirs.barcodia.core.ScanEngine
import com.londkirs.barcodia.core.ScanHit
import com.londkirs.barcodia.data.AppSettings
import com.londkirs.barcodia.data.HistoryStore
import com.londkirs.barcodia.data.SettingsStore
import com.londkirs.barcodia.model.BarcodeCategory
import com.londkirs.barcodia.model.BarcodeType
import com.londkirs.barcodia.model.HistoryItem
import com.londkirs.barcodia.model.ItemSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicLong

enum class Tab(val label: String) { SCAN("סריקה"), CREATE("יצירה"), HISTORY("היסטוריה"), GUIDE("מדריך") }

sealed class Overlay {
    data class Result(val item: HistoryItem, val fresh: Boolean = false) : Overlay()
    data object Settings : Overlay()
    data class TypeInfo(val type: BarcodeType) : Overlay()
    data class ImageResults(val hits: List<ScanHit>) : Overlay()
    data object Batch : Overlay()
    data class Display(val item: HistoryItem) : Overlay()
    data object Onboarding : Overlay()
    data object About : Overlay()
}

data class CreatorState(
    val template: ContentTemplate = ContentTemplate.TEXT,
    val type: BarcodeType = BarcodeType.QR_CODE,
    val values: Map<String, String> = ContentTemplate.defaults(ContentTemplate.TEXT),
    val style: BarcodeStyle = BarcodeStyle(),
)

class AppViewModel(app: Application) : AndroidViewModel(app) {
    val settingsStore = SettingsStore(app)
    val history = HistoryStore(app, viewModelScope)

    var tab by mutableStateOf(Tab.SCAN)
    val overlays = mutableStateListOf<Overlay>()
    var creator by mutableStateOf(CreatorState())
        private set

    /** Codes collected in continuous (batch) mode during this session. */
    val batch = mutableStateListOf<HistoryItem>()
    var continuous by mutableStateOf(settingsStore.settings.value.continuousDefault)

    var message by mutableStateOf<String?>(null)
    var busy by mutableStateOf(false)

    private val ids = AtomicLong(System.currentTimeMillis() * 1000)

    /** The camera permission is requested automatically only once per app session. */
    var cameraAutoAsked = false

    /** Set by the widget's "scan from image" button; the scan screen opens the photo picker. */
    var requestGallery by mutableStateOf(false)

    init {
        if (!settingsStore.settings.value.onboardingDone) overlays.add(Overlay.Onboarding)
        history.onChanged = { com.londkirs.barcodia.widget.WidgetUpdater.updateAll(app) }
    }

    /** Opens a stored code in full-screen display mode once the history has been loaded (used by the widget). */
    fun showItemWhenLoaded(id: Long) {
        viewModelScope.launch {
            history.loaded.first { it }
            val item = history.find(id) ?: return@launch
            overlays.clear()
            overlays.add(Overlay.Display(item))
        }
    }

    /** Opening straight into scanning (widget, tile, shortcut) skips the intro. */
    fun openScanner(fromGallery: Boolean = false) {
        if (!settings.onboardingDone) settingsStore.update { it.copy(onboardingDone = true) }
        overlays.clear()
        tab = Tab.SCAN
        if (fromGallery) requestGallery = true
    }

    val settings: AppSettings get() = settingsStore.settings.value

    fun push(o: Overlay) { overlays.add(o) }

    fun pop(): Boolean {
        if (overlays.isEmpty()) return false
        overlays.removeAt(overlays.lastIndex)
        return true
    }

    fun popTo(predicate: (Overlay) -> Boolean) {
        while (overlays.isNotEmpty() && !predicate(overlays.last())) overlays.removeAt(overlays.lastIndex)
    }

    fun finishOnboarding() {
        settingsStore.update { it.copy(onboardingDone = true) }
        overlays.removeAll { it is Overlay.Onboarding }
    }

    fun toast(msg: String) { message = msg }

    private fun newItem(hit: ScanHit, source: ItemSource) = HistoryItem(
        id = ids.incrementAndGet(),
        timestamp = System.currentTimeMillis(),
        source = source,
        type = hit.type,
        text = hit.text,
        ecLevel = hit.ecLevel,
        byteCount = hit.byteCount,
        isBinary = hit.isBinary,
    )

    /** Records a scan. Returns the stored (or transient) history item. */
    fun recordScan(hit: ScanHit): HistoryItem {
        val item = newItem(hit, ItemSource.SCANNED)
        if (settings.saveHistory) history.add(item)
        return item
    }

    fun onLiveScan(hit: ScanHit) {
        if (continuous) {
            if (batch.none { it.text == hit.text && it.type == hit.type }) {
                batch.add(0, recordScan(hit))
            }
        } else {
            push(Overlay.Result(recordScan(hit), fresh = true))
        }
    }

    fun scanImage(uri: Uri) {
        viewModelScope.launch {
            busy = true
            val hits = withContext(Dispatchers.Default) {
                val bmp = ScanEngine.loadBitmap(getApplication(), uri) ?: return@withContext null
                ScanEngine(settings.enabledFormats, true, forImages = true).read(bmp)
            }
            busy = false
            when {
                hits == null -> toast("לא הצלחנו לפתוח את התמונה")
                hits.isEmpty() -> toast("לא נמצא ברקוד בתמונה. נסו תמונה חדה יותר, קרובה יותר או מוארת יותר")
                hits.size == 1 -> push(Overlay.Result(recordScan(hits[0]), fresh = true))
                else -> push(Overlay.ImageResults(hits))
            }
        }
    }

    fun findItem(id: Long): HistoryItem? = history.find(id)

    fun toggleFavorite(item: HistoryItem): HistoryItem {
        val current = history.find(item.id)
        return if (current == null) {
            val added = item.copy(favorite = true)
            history.add(added)
            added
        } else {
            val updated = current.copy(favorite = !current.favorite)
            history.replace(updated)
            updated
        }
    }

    fun setNote(item: HistoryItem, note: String) {
        val current = history.find(item.id)
        if (current == null) history.add(item.copy(note = note)) else history.replace(current.copy(note = note))
    }

    fun delete(item: HistoryItem) {
        history.remove(item.id)
        batch.removeAll { it.id == item.id }
    }

    // ---------------- creator ----------------

    /** Values typed into each template, so switching templates never loses work. */
    private val templateMemory = HashMap<ContentTemplate, Map<String, String>>()

    fun setTemplate(t: ContentTemplate) {
        if (t == creator.template) return
        val prev = creator.template
        val keep = creator.values
        templateMemory[prev] = keep
        var values = templateMemory[t] ?: ContentTemplate.defaults(t)
        // Carry the free text between the "text" and "number" templates.
        if (t == ContentTemplate.TEXT && prev == ContentTemplate.NUMBER && !keep["value"].isNullOrBlank()) {
            values = values + ("text" to keep["value"].orEmpty())
        } else if (t == ContentTemplate.NUMBER && prev == ContentTemplate.TEXT && !keep["text"].isNullOrBlank()) {
            values = values + ("value" to keep["text"].orEmpty().trim())
        }
        var type = creator.type
        if (t.matrixOnly && type.category == BarcodeCategory.LINEAR) type = BarcodeType.QR_CODE
        if (t == ContentTemplate.NUMBER && type.category != BarcodeCategory.LINEAR) type = BarcodeType.CODE_128
        creator = creator.copy(template = t, type = type, values = values)
    }

    fun setType(type: BarcodeType) {
        var t = creator.template
        var values = creator.values
        if (type.category == BarcodeCategory.LINEAR && t.matrixOnly) {
            t = ContentTemplate.NUMBER
            values = ContentTemplate.defaults(t)
        } else if (type.category == BarcodeCategory.LINEAR && t == ContentTemplate.TEXT) {
            t = ContentTemplate.NUMBER
            values = mapOf("value" to creator.values["text"].orEmpty().trim())
        }
        if (type.category == BarcodeCategory.LINEAR && values["value"].isNullOrBlank()) {
            values = values + ("value" to type.example)
        }
        creator = creator.copy(type = type, template = t, values = values)
    }

    fun setValue(key: String, value: String) {
        creator = creator.copy(values = creator.values + (key to value))
    }

    fun setStyle(style: BarcodeStyle) {
        creator = creator.copy(style = style)
    }

    fun resetCreator() {
        templateMemory.clear()
        creator = CreatorState(style = creator.style)
    }

    /** Opens the creator pre-filled with an existing code (from history or a share intent). */
    fun editInCreator(text: String, type: BarcodeType?) {
        val target = type?.takeIf { it.canCreate } ?: BarcodeType.QR_CODE
        val template = if (target.category == BarcodeCategory.LINEAR) ContentTemplate.NUMBER else ContentTemplate.TEXT
        val key = if (template == ContentTemplate.NUMBER) "value" else "text"
        creator = creator.copy(template = template, type = target, values = mapOf(key to text))
        overlays.clear()
        tab = Tab.CREATE
    }

    fun saveCreated(content: String): HistoryItem {
        val item = HistoryItem(
            id = ids.incrementAndGet(),
            timestamp = System.currentTimeMillis(),
            source = ItemSource.CREATED,
            type = creator.type,
            text = content,
            ecLevel = if (creator.type == BarcodeType.QR_CODE) creator.style.ecLevel.name else "",
            byteCount = content.toByteArray(Charsets.UTF_8).size,
        )
        if (settings.saveHistory) history.add(item)
        return item
    }
}
