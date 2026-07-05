package com.aneez.SketchStudio.core.storage.repository

import com.aneez.SketchStudio.core.storage.entity.ProjectEntity
import kotlinx.coroutines.flow.Flow

/**
 * Interface defining operations for loading and saving vector projects.
 */
interface ProjectRepository {
    fun getAllProjects(): Flow<List<ProjectEntity>>
    suspend fun getProjectById(id: String): ProjectEntity?
    suspend fun saveProject(project: ProjectEntity)
    suspend fun deleteProjectById(id: String)
}
