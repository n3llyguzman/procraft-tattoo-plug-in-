package io.github.artcraftandroid.procraft.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.artcraftandroid.procraft.tr

// A plugin's own panel (one it draws, or its page) as a window of its own: moved by dragging its title bar (a double
// tap puts it back where it hangs), sized from the grip at its lower right. Its size is the window's, never read back
// from how big it was laid out, so a panel can't shrink itself step by step; the plugin is told the size it shows at
// and draws for it.

/** The smallest a plugin's window is sized to, each way. */
private val SmallestWindow = 120.dp

/** The largest, each way (a drawn panel or page may be at most 2000 points). */
private val LargestWindow = 2000.dp

/** Where a plugin's panel window is and how big, kept while the app runs, so it opens again as it was left. */
@Stable
class PluginWindow(val askedWidth: Dp, val askedHeight: Dp) {
    var width by mutableStateOf(askedWidth)
    var height by mutableStateOf(askedHeight)

    /** How far it was moved from where it hangs, in dp (left and up are less than 0). */
    var moved by mutableStateOf(Offset.Zero)

    fun moveBy(dx: Float, dy: Float) {
        moved = Offset(moved.x + dx, moved.y + dy)
    }

    fun sizeBy(dx: Float, dy: Float) {
        width = (width + dx.dp).coerceIn(SmallestWindow, LargestWindow)
        height = (height + dy.dp).coerceIn(SmallestWindow, LargestWindow)
    }

    fun reset() {
        moved = Offset.Zero
        width = askedWidth
        height = askedHeight
    }
}

private val windows = HashMap<String, PluginWindow>()

/**
 * The window of plugin [plugin]'s panel [id], first shown at the size it asks for ([width] by [height]): the size the
 * panel has as it first shows, before it is laid out. Kept by panel, never by size, as the size the app hands back
 * afterwards is the one it was laid out at.
 */
@Composable
fun rememberPluginWindow(plugin: String, id: String, width: Float, height: Float): PluginWindow {
    val key = "$plugin/$id"
    return remember(key) { windows.getOrPut(key) { PluginWindow(width.dp, height.dp) } }
}

/** [this] moved where its window was dragged to. */
fun Modifier.pluginWindowPlace(window: PluginWindow): Modifier = offset(window.moved.x.dp, window.moved.y.dp)

/** A plugin window's title bar: its [title] and Done ([onDone]); dragged, it moves the window; double tapped, it resets. */
@Composable
fun PluginWindowTitle(title: String, window: PluginWindow, titleColour: Color, doneColour: Color, onDone: () -> Unit) {
    val now by rememberUpdatedState(window)
    Row(
        Modifier.fillMaxWidth().height(52.dp)
            .pointerInput(Unit) { detectTapGestures(onDoubleTap = { now.reset() }) }
            .pointerInput(Unit) {
                detectDragGestures { change, drag ->
                    change.consume()
                    now.moveBy(drag.x / density, drag.y / density)
                }
            }
            .padding(start = 24.dp, end = 24.dp, top = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // a grabber, so it reads as something to hold
        Canvas(Modifier.size(18.dp, 14.dp)) {
            for (i in 0..2) {
                val y = size.height * (0.2f + i * 0.3f)
                drawLine(titleColour.copy(alpha = 0.5f), Offset(0f, y), Offset(size.width, y), strokeWidth = 2.dp.toPx())
            }
        }
        Box(Modifier.padding(start = 10.dp).weight(1f)) {
            Text(title, color = titleColour, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        }
        Text(tr("Done"), color = doneColour, fontSize = 17.sp, maxLines = 1, modifier = Modifier.clickable { onDone() })
    }
}

/** A plugin window's lower edge, its grip at the right: dragged, it sizes the window. */
@Composable
fun PluginWindowGrip(window: PluginWindow, colour: Color) {
    val now by rememberUpdatedState(window)
    Box(Modifier.fillMaxWidth().height(28.dp)) {
        Canvas(
            Modifier.align(Alignment.BottomEnd).padding(end = 6.dp, bottom = 6.dp).size(28.dp)
                .pointerInput(Unit) {
                    detectDragGestures { change, drag ->
                        change.consume()
                        now.sizeBy(drag.x / density, drag.y / density)
                    }
                },
        ) {
            val c = colour.copy(alpha = 0.55f)
            val w = size.width
            for (i in 1..3) {
                val d = w * i / 4f
                drawLine(c, Offset(w - d, w), Offset(w, w - d), strokeWidth = 2.dp.toPx())
            }
        }
    }
}
