package com.aneez.SketchStudio.core.drawingengine.history

import com.aneez.SketchStudio.core.drawingengine.model.DrawingElement
import com.aneez.SketchStudio.core.drawingengine.model.Layer

/**
 * Interface representing a Command for the Undo/Redo framework.
 */
interface CanvasCommand {
    /**
     * Executes the command, transforming the current state.
     * Returns a pair of modified (elements, layers).
     */
    fun execute(
        elements: List<DrawingElement>,
        layers: List<Layer>
    ): Pair<List<DrawingElement>, List<Layer>>

    /**
     * Reverts the command, restoring the previous state.
     * Returns a pair of restored (elements, layers).
     */
    fun undo(
        elements: List<DrawingElement>,
        layers: List<Layer>
    ): Pair<List<DrawingElement>, List<Layer>>
}

class AddElementCommand(val element: DrawingElement) : CanvasCommand {
    override fun execute(elements: List<DrawingElement>, layers: List<Layer>): Pair<List<DrawingElement>, List<Layer>> {
        return Pair(elements + element, layers)
    }

    override fun undo(elements: List<DrawingElement>, layers: List<Layer>): Pair<List<DrawingElement>, List<Layer>> {
        return Pair(elements.filter { it.id != element.id }, layers)
    }
}

class RemoveElementsCommand(val removedElements: List<DrawingElement>) : CanvasCommand {
    private val idsToRemove = removedElements.map { it.id }.toSet()

    override fun execute(elements: List<DrawingElement>, layers: List<Layer>): Pair<List<DrawingElement>, List<Layer>> {
        return Pair(elements.filter { it.id !in idsToRemove }, layers)
    }

    override fun undo(elements: List<DrawingElement>, layers: List<Layer>): Pair<List<DrawingElement>, List<Layer>> {
        return Pair(elements + removedElements, layers)
    }
}

class ModifyElementsCommand(
    val oldElements: List<DrawingElement>,
    val newElements: List<DrawingElement>
) : CanvasCommand {
    private val oldMap = oldElements.associateBy { it.id }
    private val newMap = newElements.associateBy { it.id }

    override fun execute(elements: List<DrawingElement>, layers: List<Layer>): Pair<List<DrawingElement>, List<Layer>> {
        val updated = elements.map { current ->
            newMap[current.id] ?: current
        }
        return Pair(updated, layers)
    }

    override fun undo(elements: List<DrawingElement>, layers: List<Layer>): Pair<List<DrawingElement>, List<Layer>> {
        val updated = elements.map { current ->
            oldMap[current.id] ?: current
        }
        return Pair(updated, layers)
    }
}

class AddLayerCommand(val layer: Layer) : CanvasCommand {
    override fun execute(elements: List<DrawingElement>, layers: List<Layer>): Pair<List<DrawingElement>, List<Layer>> {
        return Pair(elements, layers + layer)
    }

    override fun undo(elements: List<DrawingElement>, layers: List<Layer>): Pair<List<DrawingElement>, List<Layer>> {
        return Pair(
            elements.filter { it.layerId != layer.id },
            layers.filter { it.id != layer.id }
        )
    }
}

class RemoveLayerCommand(
    val layer: Layer,
    val elementsInLayer: List<DrawingElement>
) : CanvasCommand {
    override fun execute(elements: List<DrawingElement>, layers: List<Layer>): Pair<List<DrawingElement>, List<Layer>> {
        return Pair(
            elements.filter { it.layerId != layer.id },
            layers.filter { it.id != layer.id }
        )
    }

    override fun undo(elements: List<DrawingElement>, layers: List<Layer>): Pair<List<DrawingElement>, List<Layer>> {
        return Pair(elements + elementsInLayer, layers + layer)
    }
}

class ModifyLayerCommand(
    val oldLayer: Layer,
    val newLayer: Layer
) : CanvasCommand {
    override fun execute(elements: List<DrawingElement>, layers: List<Layer>): Pair<List<DrawingElement>, List<Layer>> {
        val updated = layers.map { if (it.id == oldLayer.id) newLayer else it }
        return Pair(elements, updated)
    }

    override fun undo(elements: List<DrawingElement>, layers: List<Layer>): Pair<List<DrawingElement>, List<Layer>> {
        val updated = layers.map { if (it.id == oldLayer.id) oldLayer else it }
        return Pair(elements, updated)
    }
}

class ReorderLayersCommand(
    val oldLayers: List<Layer>,
    val newLayers: List<Layer>
) : CanvasCommand {
    override fun execute(elements: List<DrawingElement>, layers: List<Layer>): Pair<List<DrawingElement>, List<Layer>> {
        return Pair(elements, newLayers)
    }

    override fun undo(elements: List<DrawingElement>, layers: List<Layer>): Pair<List<DrawingElement>, List<Layer>> {
        return Pair(elements, oldLayers)
    }
}
