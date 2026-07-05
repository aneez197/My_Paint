package com.aneez.SketchStudio.feature.editor

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aneez.SketchStudio.core.drawingengine.CanvasStateManager
import com.aneez.SketchStudio.core.export.ExportService
import com.aneez.SketchStudio.core.storage.entity.ProjectEntity
import com.aneez.SketchStudio.core.storage.repository.ProjectRepository
import com.aneez.SketchStudio.core.storage.serializer.ProjectSerializer
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject

@OptIn(FlowPreview::class)
@HiltViewModel
class EditorViewModel @Inject constructor(
    private val repository: ProjectRepository,
    private val exportService: ExportService
) : ViewModel() {

    val stateManager = CanvasStateManager()

    private val _projectName = MutableStateFlow("Loading Project...")
    val projectName: StateFlow<String> = _projectName.asStateFlow()

    private var currentProjectId: String? = null
    private var isLoaded = false

    /**
     * Initializes project state by loading it from the database.
     */
    fun loadProject(projectId: String) {
        if (isLoaded) return
        currentProjectId = projectId
        viewModelScope.launch {
            val project = repository.getProjectById(projectId)
            if (project != null) {
                _projectName.value = project.name
                val elements = ProjectSerializer.deserializeElements(project.elementsJson)
                val layers = ProjectSerializer.deserializeLayers(project.layersJson)
                
                if (layers.isNotEmpty()) {
                    stateManager.history.setInitialState(elements, layers)
                    stateManager.setActiveLayer(layers.first().id)
                }
            }
            isLoaded = true
            setupAutosave()
        }
    }

    /**
     * Debounced background autosave listening to changes in elements and layers.
     */
    private fun setupAutosave() {
        val id = currentProjectId ?: return

        combine(
            stateManager.history.elements,
            stateManager.history.layers
        ) { elements, layers ->
            Pair(elements, layers)
        }
            .drop(1) // Skip initial loading state emission
            .debounce(1000) // Debounce for 1 second of user drawing inactivity
        .onEach { (elements, layers) ->
            val elementsJson = ProjectSerializer.serializeElements(elements)
            val layersJson = ProjectSerializer.serializeLayers(layers)
            
            val currentProject = repository.getProjectById(id)
            if (currentProject != null) {
                val updated = currentProject.copy(
                    elementsJson = elementsJson,
                    layersJson = layersJson,
                    lastModifiedAt = System.currentTimeMillis()
                )
                repository.saveProject(updated)
            }
        }
        .launchIn(viewModelScope)
    }

    /**
     * Updates the project name in the database.
     */
    fun renameProject(newName: String) {
        val id = currentProjectId ?: return
        _projectName.value = newName
        viewModelScope.launch {
            val project = repository.getProjectById(id)
            if (project != null) {
                repository.saveProject(project.copy(name = newName, lastModifiedAt = System.currentTimeMillis()))
            }
        }
    }

    /**
     * Renders vector canvas to PNG and triggers Android Share Intent.
     */
    fun shareAsPng(context: Context) {
        val elements = stateManager.history.elements.value
        val layers = stateManager.history.layers.value
        viewModelScope.launch {
            val bitmap = exportService.exportToBitmap(elements, layers)
            val file = File(context.cacheDir, "sketch_${System.currentTimeMillis()}.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, out)
            }
            shareFile(context, file, "image/png")
        }
    }

    /**
     * Renders vector canvas to PDF and triggers Android Share Intent.
     */
    fun shareAsPdf(context: Context) {
        val elements = stateManager.history.elements.value
        val layers = stateManager.history.layers.value
        viewModelScope.launch {
            val file = File(context.cacheDir, "document_${System.currentTimeMillis()}.pdf")
            FileOutputStream(file).use { out ->
                exportService.exportToPdf(elements, layers, outputStream = out)
            }
            shareFile(context, file, "application/pdf")
        }
    }

    /**
     * Generates SVG XML markup and triggers Android Share Intent.
     */
    fun shareAsSvg(context: Context) {
        val elements = stateManager.history.elements.value
        val layers = stateManager.history.layers.value
        viewModelScope.launch {
            val svgContent = exportService.exportToSvg(elements, layers)
            val file = File(context.cacheDir, "vector_${System.currentTimeMillis()}.svg")
            file.writeText(svgContent)
            shareFile(context, file, "image/svg+xml")
        }
    }

    /**
     * Exports raw project model JSON for import/backup and triggers Share Intent.
     */
    fun shareAsJson(context: Context) {
        val elements = stateManager.history.elements.value
        val layers = stateManager.history.layers.value
        viewModelScope.launch {
            val id = currentProjectId ?: return@launch
            val project = repository.getProjectById(id) ?: return@launch
            val file = File(context.cacheDir, "project_${project.name.replace(" ", "_")}.json")
            val serialized = ProjectSerializer.serializeElements(elements) + "\n---\n" + ProjectSerializer.serializeLayers(layers)
            file.writeText(serialized)
            shareFile(context, file, "application/json")
        }
    }

    private fun shareFile(context: Context, file: File, mimeType: String) {
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share Export"))
    }
}
