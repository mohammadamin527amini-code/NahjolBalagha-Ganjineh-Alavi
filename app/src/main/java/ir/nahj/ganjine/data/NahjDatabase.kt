package ir.nahj.ganjine.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(
    tableName = "passages",
    indices = [Index(value = ["category", "number"], unique = true), Index("title")]
)
data class PassageEntity(
    @PrimaryKey val id: String,
    val category: String,
    val number: Int,
    val title: String,
    val arabic: String,
    val persian: String,
    val arabicAudioPath: String? = null,
    val persianAudioPath: String? = null,
    val sourceEdition: String = "",
    val rightsNote: String = ""
)

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey val passageId: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Dao
interface PassageDao {
    @Query("SELECT * FROM passages ORDER BY CASE category WHEN 'خطبه‌ها' THEN 0 WHEN 'نامه‌ها' THEN 1 ELSE 2 END, number")
    fun observeAll(): Flow<List<PassageEntity>>

    @Query("""SELECT * FROM passages
        WHERE title LIKE '%' || :q || '%'
        OR arabic LIKE '%' || :q || '%'
        OR persian LIKE '%' || :q || '%'
        ORDER BY category, number""")
    fun search(q: String): Flow<List<PassageEntity>>

    @Query("SELECT * FROM passages WHERE category = :category ORDER BY number")
    fun byCategory(category: String): Flow<List<PassageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<PassageEntity>)

    @Query("SELECT COUNT(*) FROM passages")
    suspend fun count(): Int
}

@Dao
interface BookmarkDao {
    @Query("SELECT * FROM bookmarks ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<BookmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun add(item: BookmarkEntity)

    @Query("DELETE FROM bookmarks WHERE passageId = :id")
    suspend fun remove(id: String)

    @Query("SELECT EXISTS(SELECT 1 FROM bookmarks WHERE passageId = :id)")
    suspend fun contains(id: String): Boolean
}

@Database(
    entities = [PassageEntity::class, BookmarkEntity::class],
    version = 1,
    exportSchema = true
)
abstract class NahjDatabase : RoomDatabase() {
    abstract fun passageDao(): PassageDao
    abstract fun bookmarkDao(): BookmarkDao
}
