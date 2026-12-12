package com.callisto.keys.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import com.callisto.keys.core.language.model.SinhalaDictionaryEntry

@Entity(
    tableName = "sinhala_dictionary",
    indices = [
        Index(value = ["latinInput"]),
        Index(value = ["sinhalaWord"]),
        Index(value = ["latinInput", "sinhalaWord"], unique = true),
    ],
)
data class SinhalaDictionaryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val latinInput: String,
    val sinhalaWord: String,
    val frequency: Int,
    val language: String = "si",
    val isVerified: Boolean = true,
) {
    fun toDomainModel(): SinhalaDictionaryEntry = SinhalaDictionaryEntry(
        id = id,
        latinInput = latinInput,
        sinhalaWord = sinhalaWord,
        frequency = frequency,
        language = language,
        isVerified = isVerified,
    )

    companion object {
        fun fromDomainModel(entry: SinhalaDictionaryEntry): SinhalaDictionaryEntity =
            SinhalaDictionaryEntity(
                id = entry.id,
                latinInput = entry.latinInput.lowercase(),
                sinhalaWord = entry.sinhalaWord,
                frequency = entry.frequency,
                language = entry.language,
                isVerified = entry.isVerified,
            )
    }
}

@Entity(tableName = "dictionary_metadata")
data class DictionaryMetadataEntity(
    @PrimaryKey
    val id: Int = 1,
    val version: Int,
)

@Dao
interface SinhalaDictionaryDao {

    @Query("SELECT * FROM sinhala_dictionary ORDER BY frequency DESC")
    suspend fun getAll(): List<SinhalaDictionaryEntity>

    @Query("SELECT COUNT(*) FROM sinhala_dictionary")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entries: List<SinhalaDictionaryEntity>)

    @Query("SELECT version FROM dictionary_metadata WHERE id = 1")
    suspend fun getDictionaryVersion(): Int?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun setMetadata(metadata: DictionaryMetadataEntity)
}
