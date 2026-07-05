package com.aneez.SketchStudio.core.drawingengine.snapping

import com.aneez.SketchStudio.core.drawingengine.model.Point
import kotlin.math.round

/**
 * Handles snapping logic for points (on grid) and rotations (to degree multiples).
 */
object SnappingEngine {

    /**
     * Snaps a point to the nearest grid intersection if snapping is enabled.
     */
    fun snapPoint(
        point: Point,
        gridSize: Float,
        isEnabled: Boolean
    ): Point {
        if (!isEnabled || gridSize <= 0f) return point
        val snappedX = round(point.x / gridSize) * gridSize
        val snappedY = round(point.y / gridSize) * gridSize
        return Point(snappedX, snappedY)
    }

    /**
     * Snaps rotation to increments of [snapIntervalDegrees] (e.g. 15 or 45 degrees) if enabled.
     */
    fun snapRotation(
        rotation: Float,
        snapIntervalDegrees: Float = 15f,
        isEnabled: Boolean
    ): Float {
        if (!isEnabled || snapIntervalDegrees <= 0f) return rotation
        val normalized = (rotation % 360 + 360) % 360
        val snapped = round(normalized / snapIntervalDegrees) * snapIntervalDegrees
        return if (snapped >= 360f) 0f else snapped
    }
}
