package com.inyourhand

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp

private val letterExample = listOf(
    Offset(.72f, .2f), Offset(.58f, .12f), Offset(.4f, .15f), Offset(.28f, .31f),
    Offset(.24f, .53f), Offset(.3f, .75f), Offset(.46f, .88f), Offset(.65f, .84f), Offset(.74f, .73f)
)
private val scrubExample = listOf(
    Offset(.15f, .22f), Offset(.85f, .35f), Offset(.15f, .48f), Offset(.85f, .61f), Offset(.15f, .74f)
)

@Composable
internal fun GestureHelp(onDismiss: () -> Unit) {
    var replay by remember { mutableIntStateOf(0) }
    val progress = remember { Animatable(0f) }
    LaunchedEffect(replay) {
        progress.snapTo(0f)
        progress.animateTo(2f, tween(1800, easing = LinearEasing))
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Gesture help") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Draw one letter, then pause. Try cal for Calendar or food for delivery.")
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text("Draw a letter")
                        GestureExample(letterExample, { progress.value })
                    }
                    Column(Modifier.weight(1f)) {
                        Text("Scrub to delete")
                        GestureExample(scrubExample, { progress.value - 1f })
                    }
                }
                Text("To erase the last letter, quickly scrub side to side or tap Delete.")
            }
        },
        dismissButton = { TextButton(onClick = { replay++ }) { Text("Replay") } },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } }
    )
}

@Composable
private fun GestureExample(points: List<Offset>, progress: () -> Float) {
    val ink = MaterialTheme.colorScheme.primary
    Canvas(Modifier.fillMaxWidth().height(64.dp)) {
        val completed = progress().coerceIn(0f, 1f) * (points.size - 1)
        points.zipWithNext().forEachIndexed { index, (a, b) ->
            val fraction = (completed - index).coerceIn(0f, 1f)
            if (fraction > 0f) {
                drawLine(
                    ink, Offset(a.x * size.width, a.y * size.height),
                    Offset((a.x + (b.x - a.x) * fraction) * size.width, (a.y + (b.y - a.y) * fraction) * size.height),
                    strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round
                )
            }
        }
    }
}
