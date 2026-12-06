package com.inyourhand

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.core.graphics.drawable.toBitmap
import android.content.ComponentName
import android.content.pm.PackageManager
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private const val INNER_RADIUS = 0.46f
private const val LABEL_RADIUS = 0.73f

@Composable
internal fun AppIcon(app: LaunchableApp, size: Dp) {
    val context = LocalContext.current
    val icon = remember(context, app.packageName, app.className) {
        try {
            context.packageManager.getActivityIcon(ComponentName(app.packageName, app.className))
                .toBitmap(96, 96).asImageBitmap()
        } catch (_: PackageManager.NameNotFoundException) { null }
          catch (_: RuntimeException) { null }
    }
    if (icon != null) Image(icon, contentDescription = null, modifier = Modifier.size(size))
}

/** Returns the segment under a point in root coordinates, or null outside the ring. */
internal fun arcSegmentAt(bounds: Rect, right: Boolean, x: Float, y: Float): Int? {
    val radius = minOf(bounds.width, bounds.height / 2f)
    if (radius <= 0f) return null
    val centerX = if (right) bounds.right else bounds.left
    val centerY = bounds.center.y
    val dx = if (right) x - centerX else centerX - x
    val dy = y - centerY
    val distance = hypot(dx, dy)
    if (dx > 0f || distance < radius * INNER_RADIUS || distance > radius) return null
    val angle = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
    val fromTop = if (angle < 0) -90f - angle else 270f - angle
    return (fromTop / 45f).toInt().coerceIn(0, 3)
}

/** A four-option semicircular menu; buttons also expose ordinary accessibility actions. */
@Composable
internal fun SuggestionArc(
    apps: List<LaunchableApp>,
    right: Boolean,
    modifier: Modifier = Modifier,
    onSelect: (LaunchableApp) -> Unit
) {
    BoxWithConstraints(modifier) {
        val radius = minOf(maxWidth, maxHeight / 2)
        val width = radius
        val height = radius * 2
        Canvas(Modifier.size(width, height)) {
            val r = size.width
            val center = Offset(if (right) r else 0f, r)
            val ringColor = Color(0xFFE6F1EE)
            val lineColor = Color(0xFF405E59)
            val start = if (right) 90f else -90f
            // Draw the ring at its true inner and outer radii, with segment dividers.
            val midRadius = r * (1f + INNER_RADIUS) / 2f
            drawArc(ringColor, start, 180f, false,
                Offset(center.x - midRadius, center.y - midRadius), Size(2 * midRadius, 2 * midRadius),
                style = Stroke(r * (1f - INNER_RADIUS)))
            listOf(r, r * INNER_RADIUS).forEach { edge ->
                drawArc(lineColor, start, 180f, false, Offset(center.x - edge, center.y - edge),
                    Size(edge * 2, edge * 2), style = Stroke(2.dp.toPx()))
            }
            for (i in 0..4) {
                val degrees = if (right) 270f - i * 45f else 270f + i * 45f
                val angle = Math.toRadians(degrees.toDouble())
                fun point(distance: Float) = Offset(center.x + cos(angle).toFloat() * distance, center.y + sin(angle).toFloat() * distance)
                drawLine(lineColor, point(r * INNER_RADIUS), point(r), 2.dp.toPx())
            }
        }
        apps.take(4).forEachIndexed { index, app ->
            val degrees = if (right) 247.5 - index * 45 else 292.5 + index * 45
            val angle = Math.toRadians(degrees)
            val centerX = if (right) radius else 0.dp
            val x = centerX + radius * (LABEL_RADIUS * cos(angle).toFloat())
            val y = radius + radius * (LABEL_RADIUS * sin(angle).toFloat())
            val buttonWidth = minOf(104.dp, width)
            val buttonHeight = 64.dp
            val left = (x - buttonWidth / 2).coerceIn(0.dp, width - buttonWidth)
            val top = (y - buttonHeight / 2).coerceIn(0.dp, height - buttonHeight)
            Column(Modifier.absoluteOffset(left, top).size(buttonWidth, buttonHeight)
                .semantics(mergeDescendants = true) {
                    role = Role.Button
                    onClick { onSelect(app); true }
                }, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                AppIcon(app, 26.dp)
                Text(app.label, modifier = Modifier.padding(horizontal = 4.dp),
                    style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center,
                    maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
