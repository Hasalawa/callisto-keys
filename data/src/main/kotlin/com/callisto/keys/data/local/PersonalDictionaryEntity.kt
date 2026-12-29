package com.callisto.keys.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import com.callisto.keys.core.ai.model.PersonalDictionaryEntry
import kotlinx.coroutines.flow.Flow

@Entity(
    tableName = "personal_dictionary",
    indices = [
        Index(value = ["normalizedWord", "language"], unique = true),
    ],
)
data class PersonalDictionaryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val word: String,
    val language: String,
    val normalizedWord: String,
    val createdAt: Long,
    val usageCount: Int,
    val isUserApproved: Boolean,
) {
    fun toDomain(): PersonalDictionaryEntry = PersonalDictionaryEntry(
        id = id,
        word = word,
        language = language,
        normalizedWord = normalizedWord,
        createdAt = createdAt,
        usageCount = usageCount,
        isUserApproved = isUserApproved,
    )

    companion object {
        fun fromDomain(entry: PersonalDictionaryEntry): PersonalDictionaryEntity =
            PersonalDictionaryEntity(
                id = entry.id,
                word = entry.word,
                language = entry.language,
                normalizedWord = entry.normalizedWord,
                createdAt = entry.createdAt,
                usageCount = entry.usageCount,
                isUserApproved = entry.isUserApproved,
            )
    }
}

@Dao
interface PersonalDictionaryDao {
    @Query("SELECT * FROM personal_dictionary ORDER BY usageCount DESC, createdAt DESC")
    fun observeAll(): Flow<List<PersonalDictionaryEntity>>

    @Query("SELECT * FROM personal_dictionary ORDER BY usageCount DESC, createdAt DESC")
    suspend fun getAll(): List<PersonalDictionaryEntity>

    @Query("SELECT * FROM personal_dictionary WHERE id = :id LIMIT 1")
    suspend fun findById(id: Long): PersonalDictionaryEntity?

    @Query("SELECT * FROM personal_dictionary WHERE normalizedWord = :normalizedWord AND language = :language LIMIT 1")
    suspend fun findByNormalizedAndLanguage(normalizedWord: String, language: String): PersonalDictionaryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: PersonalDictionaryEntity): Long

    @Query("DELETE FROM personal_dictionary WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM personal_dictionary")
    suspend fun deleteAll()

    @Query("UPDATE personal_dictionary SET usageCount = usageCount + 1 WHERE normalizedWord = :normalizedWord AND language = :language")
    suspend fun incrementUsage(normalizedWord: String, language: String)
}
