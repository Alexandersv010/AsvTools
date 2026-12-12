package com.alexandersv010.asvtools.feature.system.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.util.LruCache
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathNode
import androidx.compose.ui.graphics.vector.VectorGroup
import androidx.compose.ui.graphics.vector.VectorNode
import androidx.compose.ui.graphics.vector.VectorPath

/**
 * Pinta un icono del catálogo en un bitmap, para `RemoteViews`.
 *
 * El hub define sus iconos como `ImageVector` de Compose. El escritorio no
 * entiende esa clase, así que aquí se recorren sus trazos y se dibujan con
 * `android.graphics`. Se cachea el resultado por icono y color: el widget no
 * repinta lo mismo en cada actualización.
 */
object WidgetIconRenderer {

    private val cache = LruCache<String, Bitmap>(32)

    /** Icono cuadrado de [sizePx] píxeles, con el color indicado. */
    fun bitmap(vector: ImageVector, sizePx: Int, color: Int): Bitmap {
        val key = "${vector.name}:${sizePx}:$color"
        cache.get(key)?.let { cached -> return cached }

        val size = sizePx.coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val width = vector.viewportWidth.takeIf { it > 0f } ?: vector.defaultWidth.value
        val height = vector.viewportHeight.takeIf { it > 0f } ?: vector.defaultHeight.value
        if (width > 0f && height > 0f) {
            canvas.scale(size / width, size / height)
        }
        drawGroup(canvas, vector.root, color)
        cache.put(key, bitmap)
        return bitmap
    }

    private fun drawGroup(canvas: Canvas, group: VectorGroup, color: Int) {
        val save = canvas.save()
        if (group.translationX != 0f || group.translationY != 0f) {
            canvas.translate(group.translationX, group.translationY)
        }
        if (group.rotation != 0f) {
            canvas.rotate(group.rotation, group.pivotX, group.pivotY)
        }
        if (group.scaleX != 1f || group.scaleY != 1f) {
            canvas.scale(group.scaleX, group.scaleY, group.pivotX, group.pivotY)
        }
        group.forEach { child -> drawNode(canvas, child, color) }
        canvas.restoreToCount(save)
    }

    private fun drawNode(canvas: Canvas, node: VectorNode, color: Int) {
        when (node) {
            is VectorGroup -> drawGroup(canvas, node, color)
            is VectorPath -> drawPath(canvas, node, color)
        }
    }

    private fun drawPath(canvas: Canvas, vector: VectorPath, color: Int) {
        val path = Path()
        var currentX = 0f
        var currentY = 0f
        var lastControlX = 0f
        var lastControlY = 0f

        vector.pathData.forEach { node ->
            when (node) {
                is PathNode.MoveTo -> {
                    path.moveTo(node.x, node.y)
                    currentX = node.x
                    currentY = node.y
                }
                is PathNode.RelativeMoveTo -> {
                    path.rMoveTo(node.dx, node.dy)
                    currentX += node.dx
                    currentY += node.dy
                }
                is PathNode.LineTo -> {
                    path.lineTo(node.x, node.y)
                    currentX = node.x
                    currentY = node.y
                }
                is PathNode.RelativeLineTo -> {
                    path.rLineTo(node.dx, node.dy)
                    currentX += node.dx
                    currentY += node.dy
                }
                is PathNode.HorizontalTo -> {
                    path.lineTo(node.x, currentY)
                    currentX = node.x
                }
                is PathNode.RelativeHorizontalTo -> {
                    path.rLineTo(node.dx, 0f)
                    currentX += node.dx
                }
                is PathNode.VerticalTo -> {
                    path.lineTo(currentX, node.y)
                    currentY = node.y
                }
                is PathNode.RelativeVerticalTo -> {
                    path.rLineTo(0f, node.dy)
                    currentY += node.dy
                }
                is PathNode.CurveTo -> {
                    path.cubicTo(node.x1, node.y1, node.x2, node.y2, node.x3, node.y3)
                    lastControlX = node.x2
                    lastControlY = node.y2
                    currentX = node.x3
                    currentY = node.y3
                }
                is PathNode.RelativeCurveTo -> {
                    path.rCubicTo(node.dx1, node.dy1, node.dx2, node.dy2, node.dx3, node.dy3)
                    lastControlX = currentX + node.dx2
                    lastControlY = currentY + node.dy2
                    currentX += node.dx3
                    currentY += node.dy3
                }
                is PathNode.ReflectiveCurveTo -> {
                    val controlX = 2f * currentX - lastControlX
                    val controlY = 2f * currentY - lastControlY
                    path.cubicTo(controlX, controlY, node.x1, node.y1, node.x2, node.y2)
                    lastControlX = node.x1
                    lastControlY = node.y1
                    currentX = node.x2
                    currentY = node.y2
                }
                is PathNode.RelativeReflectiveCurveTo -> {
                    val controlX = 2f * currentX - lastControlX
                    val controlY = 2f * currentY - lastControlY
                    path.rCubicTo(
                        controlX - currentX,
                        controlY - currentY,
                        node.dx1,
                        node.dy1,
                        node.dx2,
                        node.dy2,
                    )
                    lastControlX = currentX + node.dx1
                    lastControlY = currentY + node.dy1
                    currentX += node.dx2
                    currentY += node.dy2
                }
                is PathNode.QuadTo -> {
                    path.quadTo(node.x1, node.y1, node.x2, node.y2)
                    lastControlX = node.x1
                    lastControlY = node.y1
                    currentX = node.x2
                    currentY = node.y2
                }
                is PathNode.RelativeQuadTo -> {
                    path.rQuadTo(node.dx1, node.dy1, node.dx2, node.dy2)
                    lastControlX = currentX + node.dx1
                    lastControlY = currentY + node.dy1
                    currentX += node.dx2
                    currentY += node.dy2
                }
                is PathNode.ReflectiveQuadTo -> {
                    path.quadTo(2f * currentX - lastControlX, 2f * currentY - lastControlY, node.x, node.y)
                    lastControlX = 2f * currentX - lastControlX
                    lastControlY = 2f * currentY - lastControlY
                    currentX = node.x
                    currentY = node.y
                }
                is PathNode.RelativeReflectiveQuadTo -> {
                    val controlX = 2f * currentX - lastControlX
                    val controlY = 2f * currentY - lastControlY
                    path.rQuadTo(controlX - currentX, controlY - currentY, node.dx, node.dy)
                    lastControlX = controlX
                    lastControlY = controlY
                    currentX += node.dx
                    currentY += node.dy
                }
                is PathNode.ArcTo -> {
                    // Los iconos del catálogo no usan arcos; se enlaza el punto
                    // final para no romper el trazo.
                    path.lineTo(node.arcStartX, node.arcStartY)
                    currentX = node.arcStartX
                    currentY = node.arcStartY
                }
                is PathNode.RelativeArcTo -> {
                    path.rLineTo(node.arcStartDx, node.arcStartDy)
                    currentX += node.arcStartDx
                    currentY += node.arcStartDy
                }
                is PathNode.Close -> path.close()
            }
        }

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.FILL
        }
        canvas.drawPath(path, paint)
    }
}
