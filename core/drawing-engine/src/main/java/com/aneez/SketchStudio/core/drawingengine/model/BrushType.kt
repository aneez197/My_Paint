package com.aneez.SketchStudio.core.drawingengine.model

import kotlinx.serialization.Serializable

/**
 * Represents the styling shape or pattern of the active stroke tool.
 */
@Serializable
enum class BrushType {
    PEN,
    MARKER,
    CALLIGRAPHY,
    HIGHLIGHTER,
    ERASER
}
