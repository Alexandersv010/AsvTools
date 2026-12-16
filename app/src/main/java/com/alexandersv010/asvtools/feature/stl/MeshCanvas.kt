package com.alexandersv010.asvtools.feature.stl

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.theme.Radius
import com.alexandersv010.asvtools.core.theme.Spacing
import com.alexandersv010.asvtools.feature.printers.gcode.FilamentMaterial
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin

/** Color del modelo según el material del perfil. */
fun materialColor(material: FilamentMaterial): Color = when (material) {
    FilamentMaterial.PLA -> Color(0xFF3B82F6)
    FilamentMaterial.PETG -> Color(0xFF22C55E)
    FilamentMaterial.ABS -> Color(0xFFF97316)
    FilamentMaterial.TPU -> Color(0xFFA855F7)
    FilamentMaterial.ASA -> Color(0xFFEAB308)
    FilamentMaterial.NYLON -> Color(0xFFCBD5E1)
    FilamentMaterial.PC -> Color(0xFF06B6D4)
    FilamentMaterial.HIPS -> Color(0xFFF43F5E)
}

private data class Projected(val x: Float, val y: Float, val depth: Float)

/**
 * Visor 3D ligero en Canvas: proyección ortográfica con giro, zoom y encuadre.
 * Para modelos muy grandes pinta una muestra de triángulos; las medidas y
 * operaciones siempre usan la malla completa.
 */
@Composable
fun MeshViewerCard(
    preview: PreviewMesh?,
    bounds: MeshBounds?,
    viewMode: StlViewMode,
    showGrid: Boolean,
    showAxes: Boolean,
    material: FilamentMaterial,
    frameRequest: Int,
    onChangeMode: (StlViewMode) -> Unit,
    onFrame: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var yaw by remember { mutableFloatStateOf(30f) }
    var pitch by remember { mutableFloatStateOf(20f) }
    var zoom by remember { mutableFloatStateOf(1f) }
    LaunchedEffect(frameRequest) {
        yaw = 30f
        pitch = 20f
        zoom = 1f
    }
    val baseColor = materialColor(material)

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(Radius.group),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Spacing.sm),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            val surfaceColor = MaterialTheme.colorScheme.surfaceContainerLowest
            val gridColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp)
                    .clip(RoundedCornerShape(Radius.medium))
                    .background(surfaceColor),
                contentAlignment = Alignment.Center,
            ) {
                if (preview == null || bounds == null || preview.triangleCount == 0) {
                    Text(
                        text = stringResource(id = R.string.stl_preview_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(300.dp)
                            .pointerInput(Unit) {
                                detectTransformGestures { _, pan, gestureZoom, _ ->
                                    yaw = (yaw + pan.x * 0.35f) % 360f
                                    pitch = (pitch + pan.y * 0.35f).coerceIn(-89f, 89f)
                                    zoom = (zoom * gestureZoom).coerceIn(0.2f, 10f)
                                }
                            },
                    ) {
                        val centerX = bounds.centerX.toDouble()
                        val centerY = bounds.centerY.toDouble()
                        val centerZ = bounds.centerZ.toDouble()
                        val extent = max(
                            max(bounds.sizeX.toDouble(), bounds.sizeY.toDouble()),
                            max(bounds.sizeZ.toDouble(), 1.0),
                        )
                        val scale = minOf(size.width, size.height) * 0.78 / extent * zoom
                        val yawRad = Math.toRadians(yaw.toDouble())
                        val pitchRad = Math.toRadians(pitch.toDouble())
                        val cosYaw = cos(yawRad)
                        val sinYaw = sin(yawRad)
                        val cosPitch = cos(pitchRad)
                        val sinPitch = sin(pitchRad)

                        fun project(x: Double, y: Double, z: Double): Projected {
                            val dx = x - centerX
                            val dy = y - centerY
                            val dz = z - centerZ
                            val x1 = dx * cosYaw - dy * sinYaw
                            val y1 = dx * sinYaw + dy * cosYaw
                            val z1 = dz
                            val screenUp = z1 * cosPitch + y1 * sinPitch
                            val depth = y1 * cosPitch - z1 * sinPitch
                            return Projected(
                                x = (size.width / 2.0 + x1 * scale).toFloat(),
                                y = (size.height / 2.0 - screenUp * scale).toFloat(),
                                depth = depth.toFloat(),
                            )
                        }

                        val span = max(max(bounds.sizeX.toDouble(), bounds.sizeY.toDouble()), extent) * 0.62
                        val gridHalf = if (span > 0.0) span else 10.0
                        val baseZ = bounds.minZ.toDouble()
                        if (showGrid) {
                            val divisions = 8
                            val step = (gridHalf * 2.0) / divisions
                            for (i in 0..divisions) {
                                val offset = -gridHalf + i * step
                                val a = project(centerX - gridHalf, centerY + offset, baseZ)
                                val b = project(centerX + gridHalf, centerY + offset, baseZ)
                                drawLine(gridColor, Offset(a.x, a.y), Offset(b.x, b.y), strokeWidth = 1f)
                                val c = project(centerX + offset, centerY - gridHalf, baseZ)
                                val d = project(centerX + offset, centerY + gridHalf, baseZ)
                                drawLine(gridColor, Offset(c.x, c.y), Offset(d.x, d.y), strokeWidth = 1f)
                            }
                        }
                        if (showAxes) {
                            val originX = centerX - gridHalf
                            val originY = centerY - gridHalf
                            val origin = project(originX, originY, baseZ)
                            val xEnd = project(originX + gridHalf, originY, baseZ)
                            val yEnd = project(originX, originY + gridHalf, baseZ)
                            val zEnd = project(originX, originY, baseZ + gridHalf)
                            drawLine(Color(0xFFE53935), Offset(origin.x, origin.y), Offset(xEnd.x, xEnd.y), strokeWidth = 2.5f)
                            drawLine(Color(0xFF43A047), Offset(origin.x, origin.y), Offset(yEnd.x, yEnd.y), strokeWidth = 2.5f)
                            drawLine(Color(0xFF1E88E5), Offset(origin.x, origin.y), Offset(zEnd.x, zEnd.y), strokeWidth = 2.5f)
                        }

                        val positions = preview.positions
                        val triangles = preview.triangleCount
                        val px = FloatArray(triangles * 3)
                        val py = FloatArray(triangles * 3)
                        val depth = FloatArray(triangles)
                        val shade = FloatArray(triangles)
                        for (t in 0 until triangles) {
                            val base = t * 9
                            val p0 = project(positions[base].toDouble(), positions[base + 1].toDouble(), positions[base + 2].toDouble())
                            val p1 = project(positions[base + 3].toDouble(), positions[base + 4].toDouble(), positions[base + 5].toDouble())
                            val p2 = project(positions[base + 6].toDouble(), positions[base + 7].toDouble(), positions[base + 8].toDouble())
                            px[t * 3] = p0.x
                            py[t * 3] = p0.y
                            px[t * 3 + 1] = p1.x
                            py[t * 3 + 1] = p1.y
                            px[t * 3 + 2] = p2.x
                            py[t * 3 + 2] = p2.y
                            depth[t] = (p0.depth + p1.depth + p2.depth) / 3f
                            val e1x = (p1.x - p0.x).toDouble()
                            val e1y = (p1.y - p0.y).toDouble()
                            val e2x = (p2.x - p0.x).toDouble()
                            val e2y = (p2.y - p0.y).toDouble()
                            val len1 = hypot(e1x, e1y)
                            val len2 = hypot(e2x, e2y)
                            val sinAngle = if (len1 > 0.0 && len2 > 0.0) {
                                abs(e1x * e2y - e1y * e2x) / (len1 * len2)
                            } else {
                                1.0
                            }
                            shade[t] = (0.42 + 0.58 * sinAngle).toFloat()
                        }

                        if (viewMode == StlViewMode.WIREFRAME) {
                            val wireColor = baseColor.copy(alpha = 0.85f)
                            for (t in 0 until triangles) {
                                val a = t * 3
                                val b = a + 1
                                val c = a + 2
                                drawLine(wireColor, Offset(px[a], py[a]), Offset(px[b], py[b]), strokeWidth = 1.2f)
                                drawLine(wireColor, Offset(px[b], py[b]), Offset(px[c], py[c]), strokeWidth = 1.2f)
                                drawLine(wireColor, Offset(px[c], py[c]), Offset(px[a], py[a]), strokeWidth = 1.2f)
                            }
                        } else {
                            val order = Array(triangles) { index -> index }
                            order.sortByDescending { index -> depth[index] }
                            val path = Path()
                            for (index in order) {
                                val a = index * 3
                                val b = a + 1
                                val c = a + 2
                                val light = shade[index].coerceIn(0f, 1f)
                                val color = Color(
                                    red = baseColor.red * light,
                                    green = baseColor.green * light,
                                    blue = baseColor.blue * light,
                                    alpha = 1f,
                                )
                                path.reset()
                                path.moveTo(px[a], py[a])
                                path.lineTo(px[b], py[b])
                                path.lineTo(px[c], py[c])
                                path.close()
                                drawPath(path = path, color = color)
                            }
                        }
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                FilterChip(
                    selected = viewMode == StlViewMode.SOLID,
                    onClick = { onChangeMode(StlViewMode.SOLID) },
                    label = { Text(text = stringResource(id = R.string.stl_view_solid)) },
                )
                FilterChip(
                    selected = viewMode == StlViewMode.WIREFRAME,
                    onClick = { onChangeMode(StlViewMode.WIREFRAME) },
                    label = { Text(text = stringResource(id = R.string.stl_view_wireframe)) },
                )
                TextButton(onClick = onFrame) {
                    Text(text = stringResource(id = R.string.stl_view_frame))
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.xs),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .background(baseColor, CircleShape),
                )
                Text(
                    text = stringResource(id = R.string.stl_view_color, material.label),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (preview != null && preview.sourceTriangles > preview.triangleCount) {
                Text(
                    text = stringResource(
                        id = R.string.stl_preview_simplified,
                        preview.triangleCount,
                        preview.sourceTriangles,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = Spacing.xs),
                )
            }
            androidx.compose.foundation.layout.Spacer(modifier = Modifier.width(Spacing.xs))
        }
    }
}
