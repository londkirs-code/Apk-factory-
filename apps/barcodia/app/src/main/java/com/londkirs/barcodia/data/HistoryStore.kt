package com.londkirs.barcodia.data

import android.content.Context
import com.londkirs.barcodia.model.HistoryItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONArray
import java.io.File

/** Local-only history persisted as a JSON file in the app's private storage. */
class HistoryStore(private val context: Context, private val scope: CoroutineScope) {
    private val file = File(context.filesDir, "history.json")
    private val mutex = Mutex()
    private val _items = MutableStateFlow<List<HistoryItem>>(emptyList())
    val items: StateFlow<List<HistoryItem>> = _items.asStateFlow()
    private val _loaded = MutableStateFlow(false)
    val loaded: StateFlow<Boolean> = _loaded.asStateFlow()

    /** Called on a background thread after every write (used to refresh home-screen widgets). */
    var onChanged: (() -> Unit)? = null

    init {
        scope.launch(Dispatchers.IO) {
            val loaded = runCatching {
                if (!file.exists()) emptyList() else {
                    val arr = JSONArray(file.readText())
                    (0 until arr.length()).mapNotNull { HistoryItem.fromJson(arr.getJSONObject(it)) }
                }
            }.getOrDefault(emptyList())
            _items.value = loaded.sortedByDescending { it.timestamp }
            _loaded.value = true
        }
    }

    private fun persist(list: List<HistoryItem>) {
        scope.launch(Dispatchers.IO) {
            mutex.withLock {
                val arr = JSONArray()
                list.forEach { arr.put(it.toJson()) }
                val tmp = File(file.parentFile, "history.json.tmp")
                tmp.writeText(arr.toString())
                if (!tmp.renameTo(file)) {
                    file.writeText(arr.toString())
                    tmp.delete()
                }
            }
            runCatching { onChanged?.invoke() }
        }
    }

    private fun update(transform: (List<HistoryItem>) -> List<HistoryItem>) {
        val next = transform(_items.value)
        _items.value = next
        persist(next)
    }

    /** Adds an item and returns the stored entry (a repeated scan of the same code refreshes the previous one). */
    fun add(item: HistoryItem): HistoryItem {
        var stored = item
        update { list ->
            val first = list.firstOrNull()
            if (first != null && first.text == item.text && first.type == item.type &&
                first.source == item.source && item.timestamp - first.timestamp < 60_000
            ) {
                stored = first.copy(timestamp = item.timestamp)
                listOf(stored) + list.drop(1)
            } else listOf(item) + list
        }
        return stored
    }

    fun find(id: Long): HistoryItem? = _items.value.firstOrNull { it.id == id }

    fun replace(item: HistoryItem) = update { list -> list.map { if (it.id == item.id) item else it } }

    fun remove(id: Long) {
        update { list -> list.filterNot { it.id == id } }
        scope.launch(Dispatchers.IO) { com.londkirs.barcodia.core.PhotoStore.delete(context, id) }
    }

    fun restore(item: HistoryItem) = update { list -> (list + item).sortedByDescending { it.timestamp } }

    fun clear(keepFavorites: Boolean) {
        val removed = _items.value.filter { !(keepFavorites && it.favorite) }.map { it.id }
        update { list -> if (keepFavorites) list.filter { it.favorite } else emptyList() }
        scope.launch(Dispatchers.IO) { removed.forEach { com.londkirs.barcodia.core.PhotoStore.delete(context, it) } }
    }
}
