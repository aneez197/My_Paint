package com.aneez.SketchStudio.core.drawingengine

import com.aneez.SketchStudio.core.drawingengine.history.AddElementCommand
import com.aneez.SketchStudio.core.drawingengine.history.UndoRedoHistory
import com.aneez.SketchStudio.core.drawingengine.model.BrushProperties
import com.aneez.SketchStudio.core.drawingengine.model.DrawingElement
import com.aneez.SketchStudio.core.drawingengine.model.Layer
import org.junit.Assert.*
import org.junit.Test

/**
 * Unit tests for the custom Undo/Redo command execution engine.
 */
class UndoRedoHistoryTest {

    @Test
    fun testExecuteCommandAndUndoRedo() {
        val history = UndoRedoHistory()
        val defaultLayer = Layer("layer1", "Layer 1")
        history.setInitialState(emptyList(), listOf(defaultLayer))

        // Initial state assertions
        assertFalse(history.canUndo.value)
        assertFalse(history.canRedo.value)

        val stroke = DrawingElement.Path(
            id = "stroke1",
            layerId = "layer1",
            points = emptyList(),
            brushProperties = BrushProperties()
        )

        // Execute Command
        history.executeCommand(AddElementCommand(stroke))

        assertTrue(history.canUndo.value)
        assertFalse(history.canRedo.value)
        assertEquals(1, history.elements.value.size)
        assertEquals("stroke1", history.elements.value.first().id)

        // Undo operation
        val undoSuccess = history.undo()
        assertTrue(undoSuccess)
        assertFalse(history.canUndo.value)
        assertTrue(history.canRedo.value)
        assertTrue(history.elements.value.isEmpty())

        // Redo operation
        val redoSuccess = history.redo()
        assertTrue(redoSuccess)
        assertTrue(history.canUndo.value)
        assertFalse(history.canRedo.value)
        assertEquals(1, history.elements.value.size)
        assertEquals("stroke1", history.elements.value.first().id)
    }
}
