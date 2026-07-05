package com.aneez.SketchStudio.core.storage.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room database entity representing a drawing project.
 */
@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey val id: String,
    val name: String,
    val createdAt: Long,
    val lastModifiedAt: Long,
    val elementsJson: String, // Serialized List<DrawingElement>
    val layersJson: String,   // Serialized List<Layer>
    val previewPath: String? = null
)
