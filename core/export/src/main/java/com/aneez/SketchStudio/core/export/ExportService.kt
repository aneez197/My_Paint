package com.aneez.SketchStudio.core.export

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import com.aneez.SketchStudio.core.drawingengine.model.DrawingElement
import com.aneez.SketchStudio.core.drawingengine.model.Layer
import com.aneez.SketchStudio.core.drawingengine.model.ShapeType
import com.aneez.SketchStudio.core.drawingengine.selection.SelectionUtils
import java.io.OutputStream
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ExportService @Inject constructor() {

    /**
     * Renders elements to an Android Canvas. Reused for Bitmap and PDF drawing.
     */
    fun renderToCanvas(
        canvas: Canvas,
        elements: List<DrawingElement>,
        layers: List<Layer>,
        width: Int,
        height: Int
    ) {
        // Clear canvas with white background
        canvas.drawColor(AndroidColor.WHITE)

        for (layer in layers) {
            if (!layer.isVisible) continue

            val layerElements = elements.filter { it.layerId == layer.id }
            val layerAlpha = layer.alpha

            for (element in layerElements) {
                val transform = element.transform
                val bounds = SelectionUtils.getBoundingBox(element)
                val cx = bounds.left + bounds.width / 2f
                val cy = bounds.top + bounds.height / 2f

                canvas.save()
                // Apply transformations
                canvas.translate(transform.translationX, transform.translationY)
                canvas.rotate(transform.rotation, cx, cy)
                canvas.scale(transform.scaleX, transform.scaleY, cx, cy)

                when (element) {
                    is DrawingElement.Path -> {
                        if (element.points.size > 1) {
                            val paint = Paint().apply {
                                color = element.brushProperties.color
                                strokeWidth = element.brushProperties.strokeWidth
                                style = Paint.Style.STROKE
                                strokeCap = Paint.Cap.ROUND
                                strokeJoin = Paint.Join.ROUND
                                alpha = (element.brushProperties.alpha * layerAlpha * 255).toInt()
                                isAntiAlias = true
                            }
                            val path = AndroidPath()
                            val start = element.points.first()
                            path.moveTo(start.x, start.y)
                            for (i in 1 until element.points.size) {
                                val pt = element.points[i]
                                path.lineTo(pt.x, pt.y)
                            }
                            canvas.drawPath(path, paint)
                        }
                    }
                    is DrawingElement.Shape -> {
                        val paint = Paint().apply {
                            color = element.strokeColor
                            strokeWidth = element.strokeWidth
                            style = Paint.Style.STROKE
                            strokeCap = Paint.Cap.ROUND
                            strokeJoin = Paint.Join.ROUND
                            alpha = (layerAlpha * 255).toInt()
                            isAntiAlias = true
                        }
                        
                        // Draw shape based on local coordinates
                        when (element.shapeType) {
                            ShapeType.RECTANGLE -> {
                                canvas.drawRect(0f, 0f, element.width, element.height, paint)
                            }
                            ShapeType.CIRCLE -> {
                                val r = minOf(element.width, element.height) / 2f
                                canvas.drawCircle(element.width / 2f, element.height / 2f, r, paint)
                            }
                            ShapeType.ELLIPSE -> {
                                canvas.drawOval(RectF(0f, 0f, element.width, element.height), paint)
                            }
                            ShapeType.LINE -> {
                                canvas.drawLine(0f, 0f, element.width, element.height, paint)
                            }
                            ShapeType.ARROW -> {
                                canvas.drawLine(0f, 0f, element.width, element.height, paint)
                                // Simplified arrowhead rendering for offscreen canvas
                                val angle = Math.atan2(element.height.toDouble(), element.width.toDouble())
                                val len = 20f
                                val headAngle = Math.PI / 6
                                val x1 = element.width - len * Math.cos(angle - headAngle).toFloat()
                                val y1 = element.height - len * Math.sin(angle - headAngle).toFloat()
                                val x2 = element.width - len * Math.cos(angle + headAngle).toFloat()
                                val y2 = element.height - len * Math.sin(angle + headAngle).toFloat()
                                canvas.drawLine(element.width, element.height, x1, y1, paint)
                                canvas.drawLine(element.width, element.height, x2, y2, paint)
                            }
                            ShapeType.TRIANGLE -> {
                                val triPath = AndroidPath().apply {
                                    moveTo(element.width / 2f, 0f)
                                    lineTo(element.width, element.height)
                                    lineTo(0f, element.height)
                                    close()
                                }
                                canvas.drawPath(triPath, paint)
                            }
                            else -> {
                                // Default polygon fallback for cube/star/polygon
                                val fallbackPath = AndroidPath().apply {
                                    moveTo(0f, 0f)
                                    lineTo(element.width, 0f)
                                    lineTo(element.width, element.height)
                                    lineTo(0f, element.height)
                                    close()
                                }
                                canvas.drawPath(fallbackPath, paint)
                            }
                        }
                    }
                    is DrawingElement.Text -> {
                        val paint = Paint().apply {
                            color = element.color
                            textSize = element.fontSize
                            isFakeBoldText = element.isBold
                            textSkewX = if (element.isItalic) -0.25f else 0f
                            alpha = (layerAlpha * 255).toInt()
                            isAntiAlias = true
                        }
                        // Draw text at origin
                        canvas.drawText(element.text, 0f, element.fontSize, paint)
                    }
                    is DrawingElement.Image -> {
                        val paint = Paint().apply {
                            color = AndroidColor.LTGRAY
                            style = Paint.Style.FILL
                            alpha = (layerAlpha * 128).toInt()
                        }
                        canvas.drawRect(0f, 0f, element.width, element.height, paint)
                        val strokePaint = Paint().apply {
                            color = AndroidColor.DKGRAY
                            style = Paint.Style.STROKE
                            strokeWidth = 2f
                            alpha = (layerAlpha * 255).toInt()
                        }
                        canvas.drawRect(0f, 0f, element.width, element.height, strokePaint)
                    }
                    is DrawingElement.Sticker -> {
                        val paint = Paint().apply {
                            color = AndroidColor.YELLOW
                            style = Paint.Style.FILL
                            alpha = (layerAlpha * 255).toInt()
                        }
                        canvas.drawCircle(element.width / 2f, element.height / 2f, element.width / 2f, paint)
                    }
                }
                canvas.restore()
            }
        }
    }

    /**
     * Exports elements to a high-resolution [Bitmap].
     */
    fun exportToBitmap(
        elements: List<DrawingElement>,
        layers: List<Layer>,
        width: Int = 1920,
        height: Int = 1080
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        renderToCanvas(canvas, elements, layers, width, height)
        return bitmap
    }

    /**
     * Exports elements to a vector PDF page.
     */
    fun exportToPdf(
        elements: List<DrawingElement>,
        layers: List<Layer>,
        width: Int = 1920,
        height: Int = 1080,
        outputStream: OutputStream
    ) {
        val pdfDocument = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(width, height, 1).create()
        val page = pdfDocument.startPage(pageInfo)

        renderToCanvas(page.canvas, elements, layers, width, height)

        pdfDocument.finishPage(page)
        pdfDocument.writeTo(outputStream)
        pdfDocument.close()
    }

    /**
     * Generates a standard SVG string from the vector drawing.
     */
    fun exportToSvg(
        elements: List<DrawingElement>,
        layers: List<Layer>,
        width: Int = 1920,
        height: Int = 1080
    ): String {
        val sb = StringBuilder()
        sb.append("<?xml version=\"1.0\" encoding=\"utf-8\"?>\n")
        sb.append("<svg width=\"$width\" height=\"$height\" viewBox=\"0 0 $width $height\" xmlns=\"http://www.w3.org/2000/svg\">\n")
        
        // Add white background
        sb.append("  <rect width=\"$width\" height=\"$height\" fill=\"#FFFFFF\" />\n")

        for (layer in layers) {
            if (!layer.isVisible) continue

            val layerElements = elements.filter { it.layerId == layer.id }
            val layerAlpha = layer.alpha

            for (element in layerElements) {
                val transform = element.transform
                val bounds = SelectionUtils.getBoundingBox(element)
                val cx = bounds.left + bounds.width / 2f
                val cy = bounds.top + bounds.height / 2f

                // Formulate transform attribute
                val transformAttr = "transform=\"translate(${transform.translationX}, ${transform.translationY}) rotate(${transform.rotation}, $cx, $cy) scale(${transform.scaleX}, ${transform.scaleY})\""

                when (element) {
                    is DrawingElement.Path -> {
                        if (element.points.size > 1) {
                            val pathData = StringBuilder()
                            val start = element.points.first()
                            pathData.append("M ${start.x} ${start.y}")
                            for (i in 1 until element.points.size) {
                                val pt = element.points[i]
                                pathData.append(" L ${pt.x} ${pt.y}")
                            }
                            
                            val hexColor = String.format("#%06X", (0xFFFFFF and element.brushProperties.color))
                            val opacity = element.brushProperties.alpha * layerAlpha

                            sb.append("  <path d=\"$pathData\" stroke=\"$hexColor\" stroke-width=\"${element.brushProperties.strokeWidth}\" fill=\"none\" stroke-linecap=\"round\" stroke-linejoin=\"round\" opacity=\"$opacity\" $transformAttr />\n")
                        }
                    }
                    is DrawingElement.Shape -> {
                        val strokeHex = String.format("#%06X", (0xFFFFFF and element.strokeColor))
                        val fillHex = element.fillColor?.let { String.format("#%06X", (0xFFFFFF and it)) } ?: "none"
                        
                        when (element.shapeType) {
                            ShapeType.RECTANGLE -> {
                                sb.append("  <rect x=\"0\" y=\"0\" width=\"${element.width}\" height=\"${element.height}\" stroke=\"$strokeHex\" stroke-width=\"${element.strokeWidth}\" fill=\"$fillHex\" opacity=\"$layerAlpha\" $transformAttr />\n")
                            }
                            ShapeType.CIRCLE -> {
                                val r = minOf(element.width, element.height) / 2f
                                sb.append("  <circle cx=\"${element.width / 2f}\" cy=\"${element.height / 2f}\" r=\"$r\" stroke=\"$strokeHex\" stroke-width=\"${element.strokeWidth}\" fill=\"$fillHex\" opacity=\"$layerAlpha\" $transformAttr />\n")
                            }
                            ShapeType.ELLIPSE -> {
                                sb.append("  <ellipse cx=\"${element.width / 2f}\" cy=\"${element.height / 2f}\" rx=\"${element.width / 2f}\" ry=\"${element.height / 2f}\" stroke=\"$strokeHex\" stroke-width=\"${element.strokeWidth}\" fill=\"$fillHex\" opacity=\"$layerAlpha\" $transformAttr />\n")
                            }
                            ShapeType.LINE -> {
                                sb.append("  <line x1=\"0\" y1=\"0\" x2=\"${element.width}\" y2=\"${element.height}\" stroke=\"$strokeHex\" stroke-width=\"${element.strokeWidth}\" opacity=\"$layerAlpha\" $transformAttr />\n")
                            }
                            else -> {
                                // Fallback rectangle for complex shapes in SVG
                                sb.append("  <rect x=\"0\" y=\"0\" width=\"${element.width}\" height=\"${element.height}\" stroke=\"$strokeHex\" stroke-width=\"${element.strokeWidth}\" fill=\"none\" opacity=\"$layerAlpha\" $transformAttr />\n")
                            }
                        }
                    }
                    is DrawingElement.Text -> {
                        val textHex = String.format("#%06X", (0xFFFFFF and element.color))
                        val fontStyle = if (element.isItalic) "font-style=\"italic\"" else ""
                        val fontWeight = if (element.isBold) "font-weight=\"bold\"" else ""
                        sb.append("  <text x=\"0\" y=\"${element.fontSize}\" font-size=\"${element.fontSize}\" fill=\"$textHex\" $fontStyle $fontWeight opacity=\"$layerAlpha\" $transformAttr>${element.text}</text>\n")
                    }
                    else -> {}
                }
            }
        }

        sb.append("</svg>\n")
        return sb.toString()
    }
}
