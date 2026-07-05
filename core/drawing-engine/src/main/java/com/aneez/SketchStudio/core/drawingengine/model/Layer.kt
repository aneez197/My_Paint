package com.aneez.SketchStudio.core.drawingengine.model

import kotlinx.serialization.Serializable

/**
 * Represents a drawing layer in SketchStudio.
 */
@Serializable
data class Layer(
    val id: String,
    val name: String,
    val isVisible: Boolean = true,
    val isLocked: Boolean = false,
    val alpha: Float = 1.0f
)
