package com.aneez.SketchStudio.core.drawingengine.ui

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.aneez.SketchStudio.core.drawingengine.CanvasStateManager
import com.aneez.SketchStudio.core.drawingengine.Tool
import com.aneez.SketchStudio.core.drawingengine.geometry.GeometryUtils
import com.aneez.SketchStudio.core.drawingengine.gesture.ViewportState
import com.aneez.SketchStudio.core.drawingengine.model.DrawingElement
import com.aneez.SketchStudio.core.drawingengine.model.Point
import com.aneez.SketchStudio.core.drawingengine.selection.SelectionUtils

/**
 * Interactive infinite canvas rendering all layers, strokes, shapes, and handles.
 */
@OptIn(ExperimentalTextApi::class)
@Composable
fun DrawingCanvas(
    stateManager: CanvasStateManager,
    modifier: Modifier = Modifier
) {
    val viewport by stateManager.viewportState.collectAsState()
    val elements by stateManager.history.elements.collectAsState()
    val layers by stateManager.history.layers.collectAsState()
    val tool by stateManager.currentTool.collectAsState()
    val activeBrush by stateManager.activeBrush.collectAsState()
    val activePath by stateManager.activePathPoints.collectAsState()
    val shapeStart by stateManager.shapeStartPoint.collectAsState()
    val shapeEnd by stateManager.shapeEndPoint.collectAsState()
    val activeShapeType by stateManager.activeShapeType.collectAsState()
    val selectedId by stateManager.selectedElementId.collectAsState()
    val gridSize by stateManager.gridSize.collectAsState()
    val isGridEnabled by stateManager.isGridEnabled.collectAsState()

    val textMeasurer = rememberTextMeasurer()

    Box(
        modifier = modifier
            .fillMaxSize()
            // 1. Zoom and Pan Gestures (2-finger)
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    // Zoom/Pan the viewport
                    val newZoom = (viewport.zoom * zoom).coerceIn(0.1f, 10.0f)
                    val newPanX = viewport.panX + pan.x
                    val newPanY = viewport.panY + pan.y
                    stateManager.setViewport(ViewportState(newPanX, newPanY, newZoom))
                }
            }
            // 2. Drawing, Shaping, Selection Touches (1-finger)
            .pointerInput(tool) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        val changes = event.changes

                        if (changes.size == 1) {
                            val change = changes.first()
                            val position = change.position

                            if (change.pressed) {
                                if (change.previousPressed.not()) {
                                    stateManager.onTouchStart(position.x, position.y)
                                    change.consume()
                                } else {
                                    stateManager.onTouchMove(position.x, position.y)
                                    change.consume()
                                }
                            } else if (change.previousPressed) {
                                stateManager.onTouchEnd()
                                change.consume()
                            }
                        }
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Draw background grid lines/dots
            if (isGridEnabled) {
                drawGrid(viewport, gridSize)
            }

            // Render elements in each visible layer
            for (layer in layers) {
                if (!layer.isVisible) continue

                val layerElements = elements.filter { it.layerId == layer.id }
                for (element in layerElements) {
                    drawElement(element, layer.alpha, textMeasurer)
                }
            }

            // Render active drawing state in progress (not yet committed to a layer)
            drawActiveState(tool, activePath, shapeStart, shapeEnd, activeShapeType, activeBrush, textMeasurer)

            // Render selection outline & transformation handles (bounding box overlay)
            if (tool == Tool.SELECT && selectedId != null) {
                val selectedElement = elements.find { it.id == selectedId }
                if (selectedElement != null) {
                    drawSelectionOverlay(selectedElement)
                }
            }
        }
    }
}

private fun DrawScope.drawGrid(viewport: ViewportState, gridSize: Float) {
    val zoomGridSize = gridSize * viewport.zoom
    if (zoomGridSize <= 4f) return // Avoid division by zero/performance issues if grid is tiny

    val startX = viewport.panX % zoomGridSize
    val startY = viewport.panY % zoomGridSize

    val color = Color.Gray.copy(alpha = 0.25f)
    val strokeWidth = 1f

    // Vertical lines
    var x = startX
    while (x < size.width) {
        drawLine(color, Offset(x, 0f), Offset(x, size.height), strokeWidth)
        x += zoomGridSize
    }

    // Horizontal lines
    var y = startY
    while (y < size.height) {
        drawLine(color, Offset(0f, y), Offset(size.width, y), strokeWidth)
        y += zoomGridSize
    }
}

private fun DrawScope.drawElement(
    element: DrawingElement,
    layerAlpha: Float,
    textMeasurer: TextMeasurer
) {
    val transform = element.transform
    val boundingBox = SelectionUtils.getBoundingBox(element)

    // Calculate center for rotation/scaling reference
    val cx = boundingBox.left + boundingBox.width / 2f
    val cy = boundingBox.top + boundingBox.height / 2f

    // Draw element with local transformations
    withTransform({
        // 1. Translate
        translate(transform.translationX, transform.translationY)
        // 2. Rotate around center of bounding box
        rotate(transform.rotation, Offset(cx, cy))
        // 3. Scale around center
        scale(transform.scaleX, transform.scaleY, Offset(cx, cy))
    }) {
        when (element) {
            is DrawingElement.Path -> {
                if (element.points.size > 1) {
                    val composePath = Path()
                    val start = element.points.first()
                    composePath.moveTo(start.x, start.y)
                    for (i in 1 until element.points.size) {
                        val pt = element.points[i]
                        composePath.lineTo(pt.x, pt.y)
                    }
                    drawPath(
                        path = composePath,
                        color = Color(element.brushProperties.color),
                        alpha = element.brushProperties.alpha * layerAlpha,
                        style = Stroke(
                            width = element.brushProperties.strokeWidth,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }
            }
            is DrawingElement.Shape -> {
                val composePath = GeometryUtils.createShapePath(
                    element.shapeType,
                    element.width,
                    element.height,
                    element.sides
                )
                // Draw fill
                element.fillColor?.let { fill ->
                    drawPath(
                        path = composePath,
                        color = Color(fill),
                        alpha = layerAlpha
                    )
                }
                // Draw stroke
                drawPath(
                    path = composePath,
                    color = Color(element.strokeColor),
                    alpha = layerAlpha,
                    style = Stroke(
                        width = element.strokeWidth,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }
            is DrawingElement.Text -> {
                val textStyle = TextStyle(
                    color = Color(element.color),
                    fontSize = element.fontSize.sp,
                    fontStyle = if (element.isItalic) FontStyle.Italic else FontStyle.Normal,
                    fontWeight = if (element.isBold) FontWeight.Bold else FontWeight.Normal
                )
                val layoutResult = textMeasurer.measure(
                    text = AnnotatedString(element.text),
                    style = textStyle
                )
                drawText(
                    textLayoutResult = layoutResult,
                    color = Color(element.color),
                    alpha = layerAlpha
                )
            }
            is DrawingElement.Image -> {
                // Placeholder rendering for images inside Canvas to keep export decoupled from Compose image composables
                // In production, we render image bitmap. We render a placeholder box here.
                drawRect(
                    color = Color.LightGray.copy(alpha = 0.5f * layerAlpha),
                    size = Size(element.width, element.height)
                )
                drawRect(
                    color = Color.DarkGray.copy(alpha = layerAlpha),
                    size = Size(element.width, element.height),
                    style = Stroke(width = 2f)
                )
                val textLayout = textMeasurer.measure(
                    text = AnnotatedString("[Image]"),
                    style = TextStyle(fontSize = 14.sp)
                )
                drawText(
                    textLayoutResult = textLayout,
                    topLeft = Offset(element.width / 2f - textLayout.size.width / 2f, element.height / 2f - textLayout.size.height / 2f)
                )
            }
            is DrawingElement.Sticker -> {
                // Sticker rendering (simplified mockup)
                drawOval(
                    color = Color(0xFFF1C40F).copy(alpha = layerAlpha), // Yellow Smile Face
                    size = Size(element.width, element.height)
                )
                val textLayout = textMeasurer.measure(
                    text = AnnotatedString("😊"),
                    style = TextStyle(fontSize = (element.width * 0.5f).sp)
                )
                drawText(
                    textLayoutResult = textLayout,
                    topLeft = Offset(element.width / 2f - textLayout.size.width / 2f, element.height / 2f - textLayout.size.height / 2f)
                )
            }
        }
    }
}

private fun DrawScope.drawActiveState(
    tool: Tool,
    activePath: List<Point>,
    shapeStart: Point?,
    shapeEnd: Point?,
    shapeType: com.aneez.SketchStudio.core.drawingengine.model.ShapeType,
    brush: com.aneez.SketchStudio.core.drawingengine.model.BrushProperties,
    textMeasurer: TextMeasurer
) {
    when (tool) {
        Tool.DRAW -> {
            if (activePath.size > 1) {
                val composePath = Path()
                composePath.moveTo(activePath.first().x, activePath.first().y)
                for (i in 1 until activePath.size) {
                    composePath.lineTo(activePath[i].x, activePath[i].y)
                }
                drawPath(
                    path = composePath,
                    color = Color(brush.color),
                    alpha = brush.alpha,
                    style = Stroke(
                        width = brush.strokeWidth,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }
        }
        Tool.SHAPE -> {
            if (shapeStart != null && shapeEnd != null) {
                val width = Math.abs(shapeEnd.x - shapeStart.x)
                val height = Math.abs(shapeEnd.y - shapeStart.y)
                val left = Math.min(shapeStart.x, shapeEnd.x)
                val top = Math.min(shapeStart.y, shapeEnd.y)

                if (width > 2f || height > 2f) {
                    withTransform({
                        translate(left, top)
                    }) {
                        val previewPath = GeometryUtils.createShapePath(shapeType, width, height)
                        drawPath(
                            path = previewPath,
                            color = Color(brush.color).copy(alpha = 0.5f),
                            style = Stroke(
                                width = brush.strokeWidth,
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }
                }
            }
        }
        else -> {}
    }
}

private fun DrawScope.drawSelectionOverlay(element: DrawingElement) {
    val transform = element.transform
    val bounds = SelectionUtils.getBoundingBox(element)

    val cx = bounds.left + bounds.width / 2f
    val cy = bounds.top + bounds.height / 2f

    withTransform({
        translate(transform.translationX, transform.translationY)
        rotate(transform.rotation, Offset(cx, cy))
        scale(transform.scaleX, transform.scaleY, Offset(cx, cy))
    }) {
        // Draw bounding box border (dashed or thin blue line)
        drawRect(
            color = Color(0xFF3498DB),
            topLeft = Offset(bounds.left, bounds.top),
            size = Size(bounds.width, bounds.height),
            style = Stroke(width = 2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f))
        )

        // Draw handles at corners
        val handleColor = Color(0xFF3498DB)
        val handleRadius = 8f

        drawCircle(handleColor, handleRadius, Offset(bounds.left, bounds.top))
        drawCircle(handleColor, handleRadius, Offset(bounds.right, bounds.top))
        drawCircle(handleColor, handleRadius, Offset(bounds.left, bounds.bottom))
        drawCircle(handleColor, handleRadius, Offset(bounds.right, bounds.bottom))

        // Draw rotation line and handle at top-center
        val rotLineStart = Offset(cx, bounds.top)
        val rotLineEnd = Offset(cx, bounds.top - 40f)
        drawLine(handleColor, rotLineStart, rotLineEnd, 2f)
        drawCircle(Color(0xFF2ECC71), 10f, rotLineEnd) // Green rotate circle handle
    }
}
