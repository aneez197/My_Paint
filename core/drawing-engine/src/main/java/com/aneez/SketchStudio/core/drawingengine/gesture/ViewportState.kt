package com.aneez.SketchStudio.core.drawingengine.gesture

import com.aneez.SketchStudio.core.drawingengine.model.Point

/**
 * Represents the camera state of the infinite canvas.
 * Holds the zoom level and the pan offsets.
 */
data class ViewportState(
    val panX: Float = 0f,
    val panY: Float = 0f,
    val zoom: Float = 1.0f
) {
    /**
     * Converts a point in screen space (pixels) to canvas space.
     */
    fun toCanvasSpace(screenX: Float, screenY: Float): Point {
        val cx = (screenX - panX) / zoom
        val cy = (screenY - panY) / zoom
        return Point(cx, cy)
    }

    fun toCanvasSpace(screenPoint: Point): Point {
        return toCanvasSpace(screenPoint.x, screenPoint.y)
    }

    /**
     * Converts a point in canvas space to screen space (pixels).
     */
    fun toScreenSpace(canvasX: Float, canvasY: Float): Point {
        val sx = canvasX * zoom + panX
        val sy = canvasY * zoom + panY
        return Point(sx, sy)
    }

    fun toScreenSpace(canvasPoint: Point): Point {
        return toScreenSpace(canvasPoint.x, canvasPoint.y)
    }
}
