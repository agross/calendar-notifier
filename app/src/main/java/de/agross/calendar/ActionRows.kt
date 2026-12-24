package de.agross.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlin.math.abs

@Composable
internal fun ActionRows(actions: List<AlertChoice>, edit: (Int) -> Unit, update: (List<AlertChoice>) -> Unit) {
    val centers = remember(actions) { FloatArray(actions.size) }
    val requester = remember { BringIntoViewRequester() }
    var listTop by remember { mutableFloatStateOf(0f) }
    var listHeight by remember { mutableFloatStateOf(0f) }
    var dragging by remember { mutableStateOf<AlertChoice?>(null) }
    var pointerY by remember { mutableFloatStateOf(0f) }
    var target by remember { mutableIntStateOf(0) }
    val margin = with(LocalDensity.current) { 56.dp.toPx() }

    // Keep the pointer fixed in window coordinates while the settings page scrolls beneath it.
    fun localY() = pointerY - listTop
    fun destination(): Int {
        val y = localY()
        return centers.indices.minBy { abs(centers[it] - y) }
    }
    LaunchedEffect(dragging) {
        if (dragging == null) return@LaunchedEffect
        snapshotFlow { localY().coerceIn(0f, listHeight) }.collect { y ->
            target = destination()
            requester.bringIntoView(Rect(0f, (y - margin).coerceAtLeast(0f), 1f,
                (y + margin).coerceAtMost(listHeight)))
        }
    }
    Column(Modifier.bringIntoViewRequester(requester).onGloballyPositioned {
        listTop = it.positionInWindow().y
        listHeight = it.size.height.toFloat()
    }) {
        actions.forEachIndexed { index, action -> key(action) {
            val value = when {
                action.minutes > 0 -> "+${action.minutes}"
                action.minutes < 0 -> action.minutes.toString()
                else -> ""
            }
            var swipe by remember { mutableFloatStateOf(0f) }
            Box(Modifier.fillMaxWidth().clipToBounds().onPlaced {
                centers[index] = it.positionInParent().y + it.size.height / 2f
            }.pointerInput(actions) {
                detectHorizontalDragGestures(
                    onDragCancel = { swipe = 0f },
                    onDragEnd = {
                        if (abs(swipe) >= size.width * 0.4f) update(actions - action)
                        swipe = 0f
                    }
                ) { change, amount ->
                    change.consume()
                    swipe += amount
                }
            }) {
                if (swipe != 0f) Box(Modifier.matchParentSize().background(MaterialTheme.colorScheme.errorContainer)
                    .padding(horizontal = 12.dp), contentAlignment = if (swipe > 0) Alignment.CenterStart else Alignment.CenterEnd) {
                    Icon(Icons.Default.Delete, "Remove", tint = MaterialTheme.colorScheme.onErrorContainer)
                }
                val colors = MaterialTheme.colorScheme
                Row(Modifier.graphicsLayer { translationX = swipe }
                    .background(if (dragging == action) colors.primaryContainer else colors.surfaceContainer),
                    verticalAlignment = Alignment.CenterVertically) {
                    val palette = action.palette.forSurface(colors.surface)
                    Icon(Icons.Default.DragHandle, "Move ${action.label} $value".trimEnd(),
                        Modifier.size(48.dp).pointerInput(actions) {
                            detectVerticalDragGestures(
                                onDragStart = {
                                    pointerY = listTop + centers[index]
                                    target = index
                                    dragging = action
                                },
                                onDragCancel = { dragging = null },
                                onDragEnd = {
                                    val to = destination()
                                    dragging = null
                                    if (to != index) update(actions.toMutableList().apply { add(to, removeAt(index)) })
                                }
                            ) { change, amount ->
                                change.consume()
                                pointerY += amount
                            }
                        }.padding(6.dp).background(palette.fill, CircleShape)
                            .then(palette.outline?.let { Modifier.border(it, CircleShape) } ?: Modifier)
                            .padding(6.dp), tint = palette.ink)
                    val width = action.width.takeUnless { it == ActionWidth.AUTO }?.label.orEmpty()
                    Line(action.label, listOf(value, width).filter { it.isNotEmpty() }.joinToString(" · ")) { edit(index) }
                }
                if (dragging != null && target == index && dragging != action) {
                    val edge = if (index < actions.indexOf(dragging)) Alignment.TopCenter else Alignment.BottomCenter
                    Box(Modifier.align(edge).fillMaxWidth().height(3.dp).background(colors.primary))
                }
            }
        } }
    }
}
