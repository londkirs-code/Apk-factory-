package com.londkirs.mazkirut.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow
import com.londkirs.mazkirut.R

@Entity(tableName = "list_colors")
data class ListColor(@PrimaryKey val listKey: String, val tone: String)

@Entity(tableName = "category_names")
data class CategoryName(@PrimaryKey val tone: String, val label: String)

@Dao
interface ListColorsDao {
    @Query("SELECT * FROM list_colors") fun assignments(): Flow<List<ListColor>>
    @Query("SELECT * FROM category_names") fun names(): Flow<List<CategoryName>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun assign(value: ListColor)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun rename(value: CategoryName)
}

enum class ListTone(val label: String, val background: Int, val accent: Int, val shape: Int) {
    BLUE("כחול", R.color.list_blue, R.color.dot_blue, R.drawable.list_blue_bg),
    GREEN("ירוק", R.color.list_green, R.color.dot_green, R.drawable.list_green_bg),
    AMBER("זהב", R.color.list_amber, R.color.dot_amber, R.drawable.list_amber_bg),
    ROSE("ורוד", R.color.list_rose, R.color.dot_rose, R.drawable.list_rose_bg),
    PURPLE("סגול", R.color.list_purple, R.color.dot_purple, R.drawable.list_purple_bg),
    TEAL("טורקיז", R.color.list_teal, R.color.dot_teal, R.drawable.list_teal_bg);
}

fun listTone(key: String, assignments: Map<String,String>): ListTone =
    ListTone.entries.firstOrNull { it.name == assignments[key] } ?: when {
        key.startsWith("day/") -> ListTone.AMBER
        key == "inbox" -> ListTone.BLUE
        else -> ListTone.TEAL
    }
