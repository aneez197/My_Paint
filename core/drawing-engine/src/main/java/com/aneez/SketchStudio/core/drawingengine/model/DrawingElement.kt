package com.aneez.SketchStudio.core.drawingengine.model

import kotlinx.serialization.Serializable

@Serializable
data class Point(val x: Float, val y: Float)

@Serializable
data class ElementTransform(
    val translationX: Float = 0f,
    val translationY: Float = 0f,
    val scaleX: Float = 1f,
    val scaleY: Float = 1f,
    val rotation: Float = 0f
)

@Serializable
enum class ShapeType {
    RECTANGLE,
    CIRCLE,
    ELLIPSE,
    LINE,
    ARROW,
    TRIANGLE,
    POLYGON,
    STAR,
    CUBE
}

@Serializable
sealed interface DrawingElement {
    val id: String
    val layerId: String
    val isLocked: Boolean
    val transform: ElementTransform

    fun copyWithTransform(transform: ElementTransform): DrawingElement
    fun copyWithLocked(isLocked: Boolean): DrawingElement
    fun copyWithLayer(layerId: String): DrawingElement

    @Serializable
    data class Path(
        override val id: String,
        override val layerId: String,
        override val isLocked: Boolean = false,
        override val transform: ElementTransform = ElementTransform(),
        val points: List<Point>,
        val brushProperties: BrushProperties
    ) : DrawingElement {
        override fun copyWithTransform(transform: ElementTransform) = copy(transform = transform)
        override fun copyWithLocked(isLocked: Boolean) = copy(isLocked = isLocked)
        override fun copyWithLayer(layerId: String) = copy(layerId = layerId)
    }

    @Serializable
    data class Shape(
        override val id: String,
        override val layerId: String,
        override val isLocked: Boolean = false,
        override val transform: ElementTransform = ElementTransform(),
        val shapeType: ShapeType,
        val width: Float,
        val height: Float,
        val strokeWidth: Float = 4f,
        val strokeColor: Int = 0xFF000000.toInt(),
        val fillColor: Int? = null,
        val sides: Int = 5 // used for Polygon/Star points
    ) : DrawingElement {
        override fun copyWithTransform(transform: ElementTransform) = copy(transform = transform)
        override fun copyWithLocked(isLocked: Boolean) = copy(isLocked = isLocked)
        override fun copyWithLayer(layerId: String) = copy(layerId = layerId)
    }

    @Serializable
    data class Text(
        override val id: String,
        override val layerId: String,
        override val isLocked: Boolean = false,
        override val transform: ElementTransform = ElementTransform(),
        val text: String,
        val fontSize: Float = 24f,
        val color: Int = 0xFF000000.toInt(),
        val isBold: Boolean = false,
        val isItalic: Boolean = false
    ) : DrawingElement {
        override fun copyWithTransform(transform: ElementTransform) = copy(transform = transform)
        override fun copyWithLocked(isLocked: Boolean) = copy(isLocked = isLocked)
        override fun copyWithLayer(layerId: String) = copy(layerId = layerId)
    }

    @Serializable
    data class Image(
        override val id: String,
        override val layerId: String,
        override val isLocked: Boolean = false,
        override val transform: ElementTransform = ElementTransform(),
        val uriString: String,
        val width: Float,
        val height: Float
    ) : DrawingElement {
        override fun copyWithTransform(transform: ElementTransform) = copy(transform = transform)
        override fun copyWithLocked(isLocked: Boolean) = copy(isLocked = isLocked)
        override fun copyWithLayer(layerId: String) = copy(layerId = layerId)
    }

    @Serializable
    data class Sticker(
        override val id: String,
        override val layerId: String,
        override val isLocked: Boolean = false,
        override val transform: ElementTransform = ElementTransform(),
        val stickerId: String, // e.g. "smile", "heart"
        val width: Float,
        val height: Float
    ) : DrawingElement {
        override fun copyWithTransform(transform: ElementTransform) = copy(transform = transform)
        override fun copyWithLocked(isLocked: Boolean) = copy(isLocked = isLocked)
        override fun copyWithLayer(layerId: String) = copy(layerId = layerId)
    }
}
