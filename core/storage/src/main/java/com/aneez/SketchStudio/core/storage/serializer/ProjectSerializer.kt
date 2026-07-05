package com.aneez.SketchStudio.core.storage.serializer

import com.aneez.SketchStudio.core.drawingengine.model.DrawingElement
import com.aneez.SketchStudio.core.drawingengine.model.Layer
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Handles JSON serialization and deserialization for DrawingElements and Layers.
 */
object ProjectSerializer {

    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = false
        coerceInputValues = true
    }

    /**
     * Serializes a list of [DrawingElement] to a JSON string.
     */
    fun serializeElements(elements: List<DrawingElement>): String {
        return json.encodeToString(elements)
    }

    /**
     * Deserializes a JSON string into a list of [DrawingElement].
     */
    fun deserializeElements(jsonString: String): List<DrawingElement> {
        if (jsonString.isBlank()) return emptyList()
        return try {
            json.decodeFromString(jsonString)
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    /**
     * Serializes a list of [Layer] to a JSON string.
     */
    fun serializeLayers(layers: List<Layer>): String {
        return json.encodeToString(layers)
    }

    /**
     * Deserializes a JSON string into a list of [Layer].
     */
    fun deserializeLayers(jsonString: String): List<Layer> {
        if (jsonString.isBlank()) return emptyList()
        return try {
            json.decodeFromString(jsonString)
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }
}
