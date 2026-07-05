package com.aneez.SketchStudio.core.storage.repository

import com.aneez.SketchStudio.core.storage.dao.ProjectDao
import com.aneez.SketchStudio.core.storage.entity.ProjectEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * Implementation of [ProjectRepository] using Room database as the source of truth.
 */
class ProjectRepositoryImpl @Inject constructor(
    private val projectDao: ProjectDao
) : ProjectRepository {

    override fun getAllProjects(): Flow<List<ProjectEntity>> {
        return projectDao.getAllProjectsFlow()
    }

    override suspend fun getProjectById(id: String): ProjectEntity? = withContext(Dispatchers.IO) {
        projectDao.getProjectById(id)
    }

    override suspend fun saveProject(project: ProjectEntity) = withContext(Dispatchers.IO) {
        projectDao.insertProject(project)
    }

    override suspend fun deleteProjectById(id: String) = withContext(Dispatchers.IO) {
        projectDao.deleteProjectById(id)
    }
}
