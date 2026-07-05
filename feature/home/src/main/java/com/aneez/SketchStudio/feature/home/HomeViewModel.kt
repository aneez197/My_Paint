package com.aneez.SketchStudio.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aneez.SketchStudio.core.storage.entity.ProjectEntity
import com.aneez.SketchStudio.core.storage.repository.ProjectRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repository: ProjectRepository
) : ViewModel() {

    /**
     * Exposes projects sorted by modified date.
     */
    val projectsState: StateFlow<List<ProjectEntity>> = repository.getAllProjects()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    /**
     * Creates a new blank project and callbacks with its generated ID.
     */
    fun createNewProject(name: String, onCreated: (String) -> Unit) {
        viewModelScope.launch {
            val projectId = UUID.randomUUID().toString()
            val now = System.currentTimeMillis()
            val newProject = ProjectEntity(
                id = projectId,
                name = name.ifBlank { "Untitled Project" },
                createdAt = now,
                lastModifiedAt = now,
                elementsJson = "[]",
                layersJson = "[]",
                previewPath = null
            )
            repository.saveProject(newProject)
            onCreated(projectId)
        }
    }

    /**
     * Deletes a project by ID.
     */
    fun deleteProject(id: String) {
        viewModelScope.launch {
            repository.deleteProjectById(id)
        }
    }
}
