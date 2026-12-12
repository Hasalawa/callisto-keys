package com.callisto.keys.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        SinhalaDictionaryEntity::class,
        DictionaryMetadataEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class CallistoDatabase : RoomDatabase() {
    abstract fun sinhalaDictionaryDao(): SinhalaDictionaryDao
}
