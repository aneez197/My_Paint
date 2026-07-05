package com.aneez.SketchStudio.core.storage.db

import androidx.room.Database
import androidx.room.RoomDatabase
import com.aneez.SketchStudio.core.storage.dao.ProjectDao
import com.aneez.SketchStudio.core.storage.entity.ProjectEntity

/**
 * Room database implementation for storing local vector drawing projects.
 */
@Database(entities = [ProjectEntity::class], version = 1, exportSchema = false)
abstract class SketchStudioDatabase : RoomDatabase() {
    abstract fun projectDao(): ProjectDao
}
