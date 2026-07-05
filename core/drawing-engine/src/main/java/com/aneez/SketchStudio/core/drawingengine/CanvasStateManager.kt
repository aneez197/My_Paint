package com.aneez.SketchStudio.core.drawingengine

import com.aneez.SketchStudio.core.drawingengine.gesture.ViewportState
import com.aneez.SketchStudio.core.drawingengine.history.*
import com.aneez.SketchStudio.core.drawingengine.model.*
import com.aneez.SketchStudio.core.drawingengine.selection.SelectionUtils
import com.aneez.SketchStudio.core.drawingengine.snapping.SnappingEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

enum class Tool {
    DRAW,
    SHAPE,
    SELECT,
    TEXT,
    ERASE
}

/**
 * Main coordinator managing drawing session state, touch flows, selection, and viewports.
 */
class CanvasStateManager {

    val history = UndoRedoHistory()

    private val _viewportState = MutableStateFlow(ViewportState())
    val viewportState: StateFlow<ViewportState> = _viewportState.asStateFlow()

    private val _currentTool = MutableStateFlow(Tool.DRAW)
    val currentTool: StateFlow<Tool> = _currentTool.asStateFlow()

    private val _activeBrush = MutableStateFlow(BrushProperties())
    val activeBrush: StateFlow<BrushProperties> = _activeBrush.asStateFlow()

    private val _activeShapeType = MutableStateFlow(ShapeType.RECTANGLE)
    val activeShapeType: StateFlow<ShapeType> = _activeShapeType.asStateFlow()

    private val _activeLayerId = MutableStateFlow("")
    val activeLayerId: StateFlow<String> = _activeLayerId.asStateFlow()

    private val _selectedElementId = MutableStateFlow<String?>(null)
    val selectedElementId: StateFlow<String?> = _selectedElementId.asStateFlow()

    // Transient drawing/creating states
    private val _activePathPoints = MutableStateFlow<List<Point>>(emptyList())
    val activePathPoints: StateFlow<List<Point>> = _activePathPoints.asStateFlow()

    private val _shapeStartPoint = MutableStateFlow<Point?>(null)
    val shapeStartPoint: StateFlow<Point?> = _shapeStartPoint.asStateFlow()

    private val _shapeEndPoint = MutableStateFlow<Point?>(null)
    val shapeEndPoint: StateFlow<Point?> = _shapeEndPoint.asStateFlow()

    // Config options
    private val _gridSize = MutableStateFlow(40f)
    val gridSize: StateFlow<Float> = _gridSize.asStateFlow()

    private val _isGridEnabled = MutableStateFlow(false)
    val isGridEnabled: StateFlow<Boolean> = _isGridEnabled.asStateFlow()

    private val _isSnappingEnabled = MutableStateFlow(false)
    val isSnappingEnabled: StateFlow<Boolean> = _isSnappingEnabled.asStateFlow()

    // Drag-selection offsets
    private var selectionDragStartPoint: Point? = null
    private var selectionInitialTransform: ElementTransform = ElementTransform()

    init {
        // Initialize with default layer
        val defaultLayerId = UUID.randomUUID().toString()
        val defaultLayer = Layer(defaultLayerId, "Layer 1")
        history.setInitialState(emptyList(), listOf(defaultLayer))
        _activeLayerId.value = defaultLayerId
    }

    fun setTool(tool: Tool) {
        _currentTool.value = tool
        _selectedElementId.value = null // clear selection on tool change
    }

    fun setBrushProperties(props: BrushProperties) {
        _activeBrush.value = props
    }

    fun setShapeType(type: ShapeType) {
        _activeShapeType.value = type
    }

    fun setActiveLayer(layerId: String) {
        _activeLayerId.value = layerId
    }

    fun setGridOptions(enabled: Boolean, size: Float) {
        _isGridEnabled.value = enabled
        _gridSize.value = size
    }

    fun setSnappingEnabled(enabled: Boolean) {
        _isSnappingEnabled.value = enabled
    }

    fun setViewport(state: ViewportState) {
        _viewportState.value = state
    }

    // Touch Event Handlers
    fun onTouchStart(screenX: Float, screenY: Float) {
        val canvasPt = _viewportState.value.toCanvasSpace(screenX, screenY)

        when (_currentTool.value) {
            Tool.DRAW -> {
                val layer = history.layers.value.find { it.id == _activeLayerId.value }
                if (layer?.isLocked == true) return
                _activePathPoints.value = listOf(canvasPt)
            }
            Tool.SHAPE -> {
                val layer = history.layers.value.find { it.id == _activeLayerId.value }
                if (layer?.isLocked == true) return
                val snapped = SnappingEngine.snapPoint(canvasPt, _gridSize.value, _isSnappingEnabled.value)
                _shapeStartPoint.value = snapped
                _shapeEndPoint.value = snapped
            }
            Tool.SELECT -> {
                // Hit test top-down (z-index ordering)
                val hitElement = history.elements.value.asReversed().firstOrNull { element ->
                    val layer = history.layers.value.find { it.id == element.layerId }
                    val layerActive = layer?.isVisible == true && !layer.isLocked
                    layerActive && SelectionUtils.hitTest(canvasPt, element)
                }

                if (hitElement != null) {
                    _selectedElementId.value = hitElement.id
                    selectionDragStartPoint = canvasPt
                    selectionInitialTransform = hitElement.transform
                } else {
                    _selectedElementId.value = null
                }
            }
            Tool.ERASE -> {
                // Erase element if hit
                val hitElement = history.elements.value.asReversed().firstOrNull { element ->
                    val layer = history.layers.value.find { it.id == element.layerId }
                    val layerActive = layer?.isVisible == true && !layer.isLocked
                    layerActive && SelectionUtils.hitTest(canvasPt, element)
                }
                if (hitElement != null) {
                    history.executeCommand(RemoveElementsCommand(listOf(hitElement)))
                }
            }
            else -> {}
        }
    }

    fun onTouchMove(screenX: Float, screenY: Float) {
        val canvasPt = _viewportState.value.toCanvasSpace(screenX, screenY)

        when (_currentTool.value) {
            Tool.DRAW -> {
                if (_activePathPoints.value.isNotEmpty()) {
                    _activePathPoints.value = _activePathPoints.value + canvasPt
                }
            }
            Tool.SHAPE -> {
                if (_shapeStartPoint.value != null) {
                    val snapped = SnappingEngine.snapPoint(canvasPt, _gridSize.value, _isSnappingEnabled.value)
                    _shapeEndPoint.value = snapped
                }
            }
            Tool.SELECT -> {
                val selectedId = _selectedElementId.value
                val dragStart = selectionDragStartPoint
                if (selectedId != null && dragStart != null) {
                    val dx = canvasPt.x - dragStart.x
                    val dy = canvasPt.y - dragStart.y

                    val element = history.elements.value.find { it.id == selectedId } ?: return
                    val finalTx = selectionInitialTransform.translationX + dx
                    val finalTy = selectionInitialTransform.translationY + dy

                    // Snapping translation to grid
                    val snapX = if (_isSnappingEnabled.value) {
                        Math.round(finalTx / _gridSize.value) * _gridSize.value
                    } else finalTx
                    val snapY = if (_isSnappingEnabled.value) {
                        Math.round(finalTy / _gridSize.value) * _gridSize.value
                    } else finalTy

                    val updatedTransform = element.transform.copy(
                        translationX = snapX,
                        translationY = snapY
                    )

                    // Execute immediate transformation update
                    val updatedElement = element.copyWithTransform(updatedTransform)
                    // Update state flow directly for live drag feedback, execute history command on release
                    val list = history.elements.value.map {
                        if (it.id == selectedId) updatedElement else it
                    }
                    // Since it's live update, we update the state directly but do not commit command yet
                    // In a production app, we write to a transient Flow, but updating elements directly is okay
                    // if we commit a command onTouchEnd.
                    (history.elements as MutableStateFlow).value = list
                }
            }
            else -> {}
        }
    }

    fun onTouchEnd() {
        when (_currentTool.value) {
            Tool.DRAW -> {
                if (_activePathPoints.value.size > 1) {
                    val pathElement = DrawingElement.Path(
                        id = UUID.randomUUID().toString(),
                        layerId = _activeLayerId.value,
                        points = _activePathPoints.value,
                        brushProperties = _activeBrush.value
                    )
                    history.executeCommand(AddElementCommand(pathElement))
                }
                _activePathPoints.value = emptyList()
            }
            Tool.SHAPE -> {
                val start = _shapeStartPoint.value
                val end = _shapeEndPoint.value
                if (start != null && end != null) {
                    val width = Math.abs(end.x - start.x)
                    val height = Math.abs(end.y - start.y)
                    if (width > 5f || height > 5f) {
                        val shapeElement = DrawingElement.Shape(
                            id = UUID.randomUUID().toString(),
                            layerId = _activeLayerId.value,
                            shapeType = _activeShapeType.value,
                            width = width,
                            height = height,
                            strokeColor = _activeBrush.value.color,
                            strokeWidth = _activeBrush.value.strokeWidth,
                            transform = ElementTransform(
                                translationX = Math.min(start.x, end.x),
                                translationY = Math.min(start.y, end.y)
                            )
                        )
                        history.executeCommand(AddElementCommand(shapeElement))
                    }
                }
                _shapeStartPoint.value = null
                _shapeEndPoint.value = null
            }
            Tool.SELECT -> {
                val selectedId = _selectedElementId.value
                val dragStart = selectionDragStartPoint
                if (selectedId != null && dragStart != null) {
                    val element = history.elements.value.find { it.id == selectedId }
                    if (element != null) {
                        // Commit the drag movement to history
                        val originalElement = element.copyWithTransform(selectionInitialTransform)
                        history.executeCommand(ModifyElementsCommand(listOf(originalElement), listOf(element)))
                    }
                }
                selectionDragStartPoint = null
            }
            else -> {}
        }
    }

    // Element Transformations
    fun deleteSelected() {
        val selectedId = _selectedElementId.value ?: return
        val element = history.elements.value.find { it.id == selectedId } ?: return
        history.executeCommand(RemoveElementsCommand(listOf(element)))
        _selectedElementId.value = null
    }

    fun duplicateSelected() {
        val selectedId = _selectedElementId.value ?: return
        val element = history.elements.value.find { it.id == selectedId } ?: return
        val duplicated = when (element) {
            is DrawingElement.Path -> element.copy(
                id = UUID.randomUUID().toString(),
                transform = element.transform.copy(
                    translationX = element.transform.translationX + 40f,
                    translationY = element.transform.translationY + 40f
                )
            )
            is DrawingElement.Shape -> element.copy(
                id = UUID.randomUUID().toString(),
                transform = element.transform.copy(
                    translationX = element.transform.translationX + 40f,
                    translationY = element.transform.translationY + 40f
                )
            )
            is DrawingElement.Text -> element.copy(
                id = UUID.randomUUID().toString(),
                transform = element.transform.copy(
                    translationX = element.transform.translationX + 40f,
                    translationY = element.transform.translationY + 40f
                )
            )
            is DrawingElement.Image -> element.copy(
                id = UUID.randomUUID().toString(),
                transform = element.transform.copy(
                    translationX = element.transform.translationX + 40f,
                    translationY = element.transform.translationY + 40f
                )
            )
            is DrawingElement.Sticker -> element.copy(
                id = UUID.randomUUID().toString(),
                transform = element.transform.copy(
                    translationX = element.transform.translationX + 40f,
                    translationY = element.transform.translationY + 40f
                )
            )
        }
        history.executeCommand(AddElementCommand(duplicated))
        _selectedElementId.value = duplicated.id
    }

    fun rotateSelected(degrees: Float) {
        val selectedId = _selectedElementId.value ?: return
        val element = history.elements.value.find { it.id == selectedId } ?: return
        val snappedRotation = SnappingEngine.snapRotation(degrees, 15f, _isSnappingEnabled.value)
        val updated = element.copyWithTransform(element.transform.copy(rotation = snappedRotation))
        history.executeCommand(ModifyElementsCommand(listOf(element), listOf(updated)))
    }

    fun toggleLockSelected() {
        val selectedId = _selectedElementId.value ?: return
        val element = history.elements.value.find { it.id == selectedId } ?: return
        val updated = element.copyWithLocked(!element.isLocked)
        history.executeCommand(ModifyElementsCommand(listOf(element), listOf(updated)))
        _selectedElementId.value = null // clear selection once locked to prevent accidental moves
    }

    fun insertText(text: String, screenX: Float, screenY: Float) {
        val canvasPt = _viewportState.value.toCanvasSpace(screenX, screenY)
        val textElement = DrawingElement.Text(
            id = UUID.randomUUID().toString(),
            layerId = _activeLayerId.value,
            text = text,
            color = _activeBrush.value.color,
            fontSize = 32f,
            transform = ElementTransform(translationX = canvasPt.x, translationY = canvasPt.y)
        )
        history.executeCommand(AddElementCommand(textElement))
    }

    fun insertImage(uriString: String, screenX: Float, screenY: Float) {
        val canvasPt = _viewportState.value.toCanvasSpace(screenX, screenY)
        val imageElement = DrawingElement.Image(
            id = UUID.randomUUID().toString(),
            layerId = _activeLayerId.value,
            uriString = uriString,
            width = 300f,
            height = 300f,
            transform = ElementTransform(translationX = canvasPt.x, translationY = canvasPt.y)
        )
        history.executeCommand(AddElementCommand(imageElement))
    }

    fun insertSticker(stickerId: String, screenX: Float, screenY: Float) {
        val canvasPt = _viewportState.value.toCanvasSpace(screenX, screenY)
        val stickerElement = DrawingElement.Sticker(
            id = UUID.randomUUID().toString(),
            layerId = _activeLayerId.value,
            stickerId = stickerId,
            width = 150f,
            height = 150f,
            transform = ElementTransform(translationX = canvasPt.x, translationY = canvasPt.y)
        )
        history.executeCommand(AddElementCommand(stickerElement))
    }

    // Layers Operations
    fun addNewLayer(name: String) {
        val newLayer = Layer(UUID.randomUUID().toString(), name)
        history.executeCommand(AddLayerCommand(newLayer))
        _activeLayerId.value = newLayer.id
    }

    fun deleteLayer(layerId: String) {
        // Must keep at least one layer
        if (history.layers.value.size <= 1) return
        val layer = history.layers.value.find { it.id == layerId } ?: return
        val elementsInLayer = history.elements.value.filter { it.layerId == layerId }
        history.executeCommand(RemoveLayerCommand(layer, elementsInLayer))

        // Set active layer to another existing layer
        if (_activeLayerId.value == layerId) {
            _activeLayerId.value = history.layers.value.firstOrNull { it.id != layerId }?.id ?: ""
        }
        _selectedElementId.value = null
    }

    fun toggleLayerVisibility(layerId: String) {
        val layer = history.layers.value.find { it.id == layerId } ?: return
        val updated = layer.copy(isVisible = !layer.isVisible)
        history.executeCommand(ModifyLayerCommand(layer, updated))
    }

    fun toggleLayerLock(layerId: String) {
        val layer = history.layers.value.find { it.id == layerId } ?: return
        val updated = layer.copy(isLocked = !layer.isLocked)
        history.executeCommand(ModifyLayerCommand(layer, updated))
    }

    fun updateLayerAlpha(layerId: String, alpha: Float) {
        val layer = history.layers.value.find { it.id == layerId } ?: return
        val updated = layer.copy(alpha = alpha)
        history.executeCommand(ModifyLayerCommand(layer, updated))
    }
}
