package com.aneez.SketchStudio.core.drawingengine.selection

import androidx.compose.ui.geometry.Rect
import com.aneez.SketchStudio.core.drawingengine.model.DrawingElement
import com.aneez.SketchStudio.core.drawingengine.model.Point
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Utility functions for bounding box calculations and vector hit-testing.
 */
object SelectionUtils {

    /**
     * Checks if a point is within a threshold distance of any point along a path.
     */
    fun isPointNearPath(point: Point, pathPoints: List<Point>, maxDistance: Float = 35f): Boolean {
        if (pathPoints.isEmpty()) return false
        
        // Optimisation: Quick check bounding box first
        var minX = Float.MAX_VALUE
        var minY = Float.MAX_VALUE
        var maxX = Float.MIN_VALUE
        var maxY = Float.MIN_VALUE
        for (pt in pathPoints) {
            if (pt.x < minX) minX = pt.x
            if (pt.y < minY) minY = pt.y
            if (pt.x > maxX) maxX = pt.x
            if (pt.y > maxY) maxY = pt.y
        }
        if (point.x < minX - maxDistance || point.x > maxX + maxDistance ||
            point.y < minY - maxDistance || point.y > maxY + maxDistance) {
            return false
        }

        // Detailed distance check
        for (p in pathPoints) {
            val dist = hypot(point.x - p.x, point.y - p.y)
            if (dist <= maxDistance) return true
        }
        return false
    }

    /**
     * Checks if a point is inside a rectangle bounds.
     */
    fun isPointInRect(point: Point, left: Float, top: Float, right: Float, bottom: Float): Boolean {
        return point.x in left..right && point.y in top..bottom
    }

    /**
     * Gets the untransformed local bounding box of a drawing element.
     */
    fun getBoundingBox(element: DrawingElement): Rect {
        return when (element) {
            is DrawingElement.Path -> {
                if (element.points.isEmpty()) return Rect.Zero
                var minX = Float.MAX_VALUE
                var minY = Float.MAX_VALUE
                var maxX = Float.MIN_VALUE
                var maxY = Float.MIN_VALUE
                for (p in element.points) {
                    if (p.x < minX) minX = p.x
                    if (p.y < minY) minY = p.y
                    if (p.x > maxX) maxX = p.x
                    if (p.y > maxY) maxY = p.y
                }
                Rect(minX, minY, maxX, maxY)
            }
            is DrawingElement.Shape -> {
                Rect(0f, 0f, element.width, element.height)
            }
            is DrawingElement.Text -> {
                val approxWidth = maxOf(element.text.length * element.fontSize * 0.55f, 60f)
                val approxHeight = element.fontSize * 1.3f
                Rect(0f, 0f, approxWidth, approxHeight)
            }
            is DrawingElement.Image -> {
                Rect(0f, 0f, element.width, element.height)
            }
            is DrawingElement.Sticker -> {
                Rect(0f, 0f, element.width, element.height)
            }
        }
    }

    /**
     * Hit tests a canvas-space point against an element, considering its transformations.
     */
    fun hitTest(point: Point, element: DrawingElement): Boolean {
        if (element.isLocked) return false

        val transform = element.transform

        // Apply inverse translation
        var px = point.x - transform.translationX
        var py = point.y - transform.translationY

        // Apply inverse rotation
        if (transform.rotation != 0f) {
            val angleRad = -Math.toRadians(transform.rotation.toDouble())
            val cosR = cos(angleRad).toFloat()
            val sinR = sin(angleRad).toFloat()
            val rx = px * cosR - py * sinR
            val ry = px * sinR + py * cosR
            px = rx
            py = ry
        }

        // Apply inverse scale
        val sx = if (transform.scaleX == 0f) 1f else transform.scaleX
        val sy = if (transform.scaleY == 0f) 1f else transform.scaleY
        px /= sx
        py /= sy

        val localPoint = Point(px, py)

        return when (element) {
            is DrawingElement.Path -> {
                isPointNearPath(localPoint, element.points)
            }
            else -> {
                val bounds = getBoundingBox(element)
                isPointInRect(localPoint, bounds.left, bounds.top, bounds.right, bounds.bottom)
            }
        }
    }
}
