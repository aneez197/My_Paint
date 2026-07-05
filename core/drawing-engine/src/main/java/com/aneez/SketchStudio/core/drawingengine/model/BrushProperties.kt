package com.aneez.SketchStudio.core.drawingengine.model

import kotlinx.serialization.Serializable

/**
 * Configuration parameters for the active drawing brush stroke.
 */
@Serializable
data class BrushProperties(
    val brushType: BrushType = BrushType.PEN,
    val strokeWidth: Float = 8f,
    val color: Int = 0xFF000000.toInt(),
    val alpha: Float = 1.0f
)
