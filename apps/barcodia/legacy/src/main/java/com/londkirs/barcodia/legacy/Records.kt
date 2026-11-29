package com.londkirs.barcodia.legacy

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.io.Writer

data class Entry(val id: Long, val text: String, val format: String, val created: Boolean, val fav: Boolean, val note: String)

private inline fun <T> android.database.Cursor.read(block: (android.database.Cursor) -> T): T =
    try { block(this) } finally { close() }

class Records(context: Context): SQLiteOpenHelper(context, "barcodes.db", null, 1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE codes (_id INTEGER PRIMARY KEY, value TEXT NOT NULL, format TEXT NOT NULL, created INTEGER NOT NULL, favorite INTEGER NOT NULL DEFAULT 0, note TEXT NOT NULL DEFAULT '')")
    }
    override fun onUpgrade(db: SQLiteDatabase, old: Int, new: Int) {}
    fun add(text: String, format: String, created: Boolean): Entry {
        val values = ContentValues().apply { put("value", text); put("format", format); put("created", created) }
        return Entry(writableDatabase.insertOrThrow("codes", null, values),text,format,created,false,"")
    }
    fun get(id: Long): Entry? = readableDatabase.rawQuery("SELECT * FROM codes WHERE _id=?",arrayOf(id.toString())).read { if(it.moveToFirst()) Entry(it.getLong(0),it.getString(1),it.getString(2),it.getInt(3)!=0,it.getInt(4)!=0,it.getString(5)) else null }
    fun update(e: Entry) {
        val values = ContentValues().apply { put("favorite",e.fav); put("note", e.note) }
        writableDatabase.update("codes", values, "_id=?", arrayOf(e.id.toString()))
    }
    fun remove(id: Long) { writableDatabase.delete("codes", "_id=?", arrayOf(id.toString())) }
    fun entries(query: String = "", favorites: Boolean = false, limit: Int = 100, source:Int = -1): List<Entry> {
        val pattern = "%" + query.replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%"
        val result = ArrayList<Entry>()
        readableDatabase.rawQuery("SELECT * FROM codes WHERE (value LIKE ? ESCAPE '!' OR note LIKE ? ESCAPE '!') AND favorite>=? AND (?='-1' OR created=?) ORDER BY _id DESC LIMIT ?", arrayOf(pattern,pattern,if(favorites) "1" else "0",source.toString(),source.toString(),limit.toString())).read {
            while (it.moveToNext()) result.add(Entry(it.getLong(0),it.getString(1),it.getString(2),it.getInt(3)!=0,it.getInt(4)!=0,it.getString(5)))
        }
        return result
    }
    fun export(out: Writer, ids: Set<Long>?) {
        fun field(value: String): String {
            val safe = if (value.trimStart().firstOrNull() in listOf('=','+','-','@')) "'" + value else value
            return "\"" + safe.replace("\"", "\"\"") + "\""
        }
        out.write("\uFEFFסוג,תוכן,הערה\r\n")
        readableDatabase.rawQuery("SELECT _id,format,value,note FROM codes ORDER BY _id DESC", null).read {
            while (it.moveToNext()) if (ids == null || it.getLong(0) in ids) {
                out.write((1..3).joinToString(",") { index -> field(it.getString(index)) } + "\r\n")
            }
        }
    }
}
