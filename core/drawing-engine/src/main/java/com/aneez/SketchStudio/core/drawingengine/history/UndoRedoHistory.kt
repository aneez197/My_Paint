package com.aneez.SketchStudio.core.drawingengine.history

import com.aneez.SketchStudio.core.drawingengine.model.DrawingElement
import com.aneez.SketchStudio.core.drawingengine.model.Layer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Stack

/**
 * Manages the undo/redo stacks and maintains the active canvas state reactively.
 */
class UndoRedoHistory {
    private val undoStack = Stack<CanvasCommand>()
    private val redoStack = Stack<CanvasCommand>()

    private val _elements = MutableStateFlow<List<DrawingElement>>(emptyList())
    val elements: StateFlow<List<DrawingElement>> = _elements.asStateFlow()

    private val _layers = MutableStateFlow<List<Layer>>(emptyList())
    val layers: StateFlow<List<Layer>> = _layers.asStateFlow()

    private val _canUndo = MutableStateFlow(false)
    val canUndo: StateFlow<Boolean> = _canUndo.asStateFlow()

    private val _canRedo = MutableStateFlow(false)
    val canRedo: StateFlow<Boolean> = _canRedo.asStateFlow()

    /**
     * Initializes the history with a starting state. Useful when loading projects.
     */
    fun setInitialState(initialElements: List<DrawingElement>, initialLayers: List<Layer>) {
        _elements.value = initialElements
        _layers.value = initialLayers
        undoStack.clear()
        redoStack.clear()
        updateCanUndoRedo()
    }

    /**
     * Executes a new command, appends it to the undo stack, and clears the redo stack.
     */
    fun executeCommand(command: CanvasCommand) {
        val (newElements, newLayers) = command.execute(_elements.value, _layers.value)
        _elements.value = newElements
        _layers.value = newLayers
        undoStack.push(command)
        redoStack.clear()
        updateCanUndoRedo()
    }

    /**
     * Undoes the last command. Returns true if successful.
     */
    fun undo(): Boolean {
        if (undoStack.isEmpty()) return false
        val command = undoStack.pop()
        val (newElements, newLayers) = command.undo(_elements.value, _layers.value)
        _elements.value = newElements
        _layers.value = newLayers
        redoStack.push(command)
        updateCanUndoRedo()
        return true
    }

    /**
     * Redoes the last undone command. Returns true if successful.
     */
    fun redo(): Boolean {
        if (redoStack.isEmpty()) return false
        val command = redoStack.pop()
        val (newElements, newLayers) = command.execute(_elements.value, _layers.value)
        _elements.value = newElements
        _layers.value = newLayers
        undoStack.push(command)
        updateCanUndoRedo()
        return true
    }

    /**
     * Clears all history.
     */
    fun clear() {
        undoStack.clear()
        redoStack.clear()
        _elements.value = emptyList()
        _layers.value = emptyList()
        updateCanUndoRedo()
    }

    private fun updateCanUndoRedo() {
        _canUndo.value = undoStack.isNotEmpty()
        _canRedo.value = redoStack.isNotEmpty()
    }
}
