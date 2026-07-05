package com.aneez.SketchStudio.core.drawingengine.geometry

import androidx.compose.ui.graphics.Path
import com.aneez.SketchStudio.core.drawingengine.model.Point
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

object GeometryUtils {

    /**
     * Creates a Compose [Path] for a given shape type and dimensions.
     */
    fun createShapePath(
        shapeType: com.aneez.SketchStudio.core.drawingengine.model.ShapeType,
        width: Float,
        height: Float,
        sides: Int = 5
    ): Path {
        val path = Path()
        when (shapeType) {
            com.aneez.SketchStudio.core.drawingengine.model.ShapeType.RECTANGLE -> {
                path.addRect(androidx.compose.ui.geometry.Rect(0f, 0f, width, height))
            }
            com.aneez.SketchStudio.core.drawingengine.model.ShapeType.CIRCLE -> {
                val radius = minOf(width, height) / 2f
                path.addOval(androidx.compose.ui.geometry.Rect(width / 2f - radius, height / 2f - radius, width / 2f + radius, height / 2f + radius))
            }
            com.aneez.SketchStudio.core.drawingengine.model.ShapeType.ELLIPSE -> {
                path.addOval(androidx.compose.ui.geometry.Rect(0f, 0f, width, height))
            }
            com.aneez.SketchStudio.core.drawingengine.model.ShapeType.LINE -> {
                path.moveTo(0f, 0f)
                path.lineTo(width, height)
            }
            com.aneez.SketchStudio.core.drawingengine.model.ShapeType.ARROW -> {
                addArrowPath(path, 0f, 0f, width, height)
            }
            com.aneez.SketchStudio.core.drawingengine.model.ShapeType.TRIANGLE -> {
                path.moveTo(width / 2f, 0f)
                path.lineTo(width, height)
                path.lineTo(0f, height)
                path.close()
            }
            com.aneez.SketchStudio.core.drawingengine.model.ShapeType.POLYGON -> {
                addPolygonPath(path, width, height, sides)
            }
            com.aneez.SketchStudio.core.drawingengine.model.ShapeType.STAR -> {
                addStarPath(path, width, height, sides)
            }
            com.aneez.SketchStudio.core.drawingengine.model.ShapeType.CUBE -> {
                addCubePath(path, width, height)
            }
        }
        return path
    }

    private fun addArrowPath(path: Path, sx: Float, sy: Float, ex: Float, ey: Float) {
        path.moveTo(sx, sy)
        path.lineTo(ex, ey)

        // Arrow head logic
        val angle = atan2(ey - sy, ex - sx)
        val arrowLength = 24f
        val arrowAngle = PI / 6 // 30 degrees

        val x1 = ex - arrowLength * cos(angle - arrowAngle).toFloat()
        val y1 = ey - arrowLength * sin(angle - arrowAngle).toFloat()
        val x2 = ex - arrowLength * cos(angle + arrowAngle).toFloat()
        val y2 = ey - arrowLength * sin(angle + arrowAngle).toFloat()

        path.moveTo(ex, ey)
        path.lineTo(x1, y1)
        path.moveTo(ex, ey)
        path.lineTo(x2, y2)
    }

    private fun addPolygonPath(path: Path, width: Float, height: Float, sides: Int) {
        if (sides < 3) return
        val cx = width / 2f
        val cy = height / 2f
        val rx = width / 2f
        val ry = height / 2f

        for (i in 0 until sides) {
            val angle = -PI / 2 + (2 * PI * i) / sides
            val x = cx + rx * cos(angle).toFloat()
            val y = cy + ry * sin(angle).toFloat()
            if (i == 0) {
                path.moveTo(x, y)
            } else {
                path.lineTo(x, y)
            }
        }
        path.close()
    }

    private fun addStarPath(path: Path, width: Float, height: Float, pointsCount: Int) {
        if (pointsCount < 3) return
        val cx = width / 2f
        val cy = height / 2f
        val rxOuter = width / 2f
        val ryOuter = height / 2f
        val rxInner = rxOuter * 0.4f
        val ryInner = ryOuter * 0.4f

        val totalPoints = pointsCount * 2
        for (i in 0 until totalPoints) {
            val angle = -PI / 2 + (2 * PI * i) / totalPoints
            val isEven = i % 2 == 0
            val rx = if (isEven) rxOuter else rxInner
            val ry = if (isEven) ryOuter else ryInner
            val x = cx + rx * cos(angle).toFloat()
            val y = cy + ry * sin(angle).toFloat()
            if (i == 0) {
                path.moveTo(x, y)
            } else {
                path.lineTo(x, y)
            }
        }
        path.close()
    }

    private fun addCubePath(path: Path, width: Float, height: Float) {
        // Draw standard 3D wireframe projection of a cube
        val offset = minOf(width, height) * 0.25f
        val w = width - offset
        val h = height - offset

        // Front Face
        path.addRect(androidx.compose.ui.geometry.Rect(0f, offset, w, height))

        // Back Face
        path.addRect(androidx.compose.ui.geometry.Rect(offset, 0f, width, h))

        // Connect corners
        path.moveTo(0f, offset)
        path.lineTo(offset, 0f)

        path.moveTo(w, offset)
        path.lineTo(width, 0f)

        path.moveTo(0f, height)
        path.lineTo(offset, h)

        path.moveTo(w, height)
        path.lineTo(width, h)
    }

    /**
     * Helper to compute the bounding box of a collection of points.
     */
    fun getPointsBoundingBox(points: List<Point>): androidx.compose.ui.geometry.Rect {
        if (points.isEmpty()) return androidx.compose.ui.geometry.Rect.Zero
        var minX = Float.MAX_VALUE
        var minY = Float.MAX_VALUE
        var maxX = Float.MIN_VALUE
        var maxY = Float.MIN_VALUE
        for (pt in points) {
            if (pt.x < minX) minX = pt.x
            if (pt.y < minY) minY = pt.y
            if (pt.x > maxX) maxX = pt.x
            if (pt.y > maxY) maxY = pt.y
        }
        return androidx.compose.ui.geometry.Rect(minX, minY, maxX, maxY)
    }
}
