package io.github.gamug.evangeliza.ui.reader

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme
import kotlin.math.max
import kotlin.math.roundToInt

private val TARGET = Dp(value = 48f)
private val RADIUS = Dp(value = 12f)
private val SHADOW = Dp(value = 6f)
private val GAP = Dp(value = 8f)

// The handles hang under the last line of the selection; a toolbar below it clears them.
private val HANDLE_ROOM = Dp(value = 36f)

/** One button of the selection toolbar. */
class ToolbarAction(val label: String, val onClick: () -> Unit)

/** The room, in pixels, around the toolbar: to the selection above or below it, and to the window sides. */
internal class ToolbarGaps(val above: Float, val below: Float, val side: Float)

/**
 * Where the top left corner of a toolbar of [size] goes, in the window: centred over the
 * [selection], 8 dp above it, below it when there is no room above [viewportTop], and at the top
 * of the reading area when there is room neither above nor below.
 */
internal fun toolbarPosition(
    selection: Rect,
    size: IntSize,
    window: IntSize,
    viewportTop: Float,
    gaps: ToolbarGaps
): IntOffset {
    val right = max(gaps.side, window.width - size.width - gaps.side)
    val x = (selection.center.x - size.width / 2f).coerceIn(gaps.side, right)
    val above = selection.top - gaps.above - size.height
    val lowest = max(0f, window.height - size.height.toFloat())
    val below = selection.bottom + gaps.below
    val y = when {
        above >= viewportTop -> above
        below <= lowest -> below
        else -> viewportTop + gaps.above
    }
    return IntOffset(x.roundToInt(), y.coerceIn(0f, lowest).roundToInt())
}

private class ToolbarPositioner(
    private val selection: Rect,
    private val viewportTop: Float,
    private val gaps: ToolbarGaps
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize
    ): IntOffset = toolbarPosition(
        selection = selection.translate(
            Offset(anchorBounds.left.toFloat(), anchorBounds.top.toFloat())
        ),
        size = popupContentSize,
        window = windowSize,
        viewportTop = viewportTop,
        gaps = gaps
    )
}

/**
 * The floating toolbar over a free selection. [selection] is in the coordinates of the box that
 * holds the toolbar; [viewportTop] is the top of the reading area in the window.
 */
@Composable
internal fun SelectionToolbar(selection: Rect, viewportTop: Float, actions: List<ToolbarAction>) {
    val density = LocalDensity.current
    val positioner = remember(selection, viewportTop, density) {
        val gaps = density.run {
            ToolbarGaps(above = GAP.toPx(), below = (GAP + HANDLE_ROOM).toPx(), side = GAP.toPx())
        }
        ToolbarPositioner(selection, viewportTop, gaps)
    }
    Popup(popupPositionProvider = positioner, properties = PopupProperties(focusable = false)) {
        ToolbarBody(actions)
    }
}

@Composable
private fun ToolbarBody(actions: List<ToolbarAction>) {
    val colors = EvangelizaTheme.colors
    Surface(
        shape = RoundedCornerShape(RADIUS),
        color = colors.surface,
        shadowElevation = SHADOW
    ) {
        Row {
            actions.forEach { action ->
                TextButton(
                    onClick = action.onClick,
                    modifier = Modifier.heightIn(min = TARGET).widthIn(min = TARGET),
                    colors = ButtonDefaults.textButtonColors(contentColor = colors.ink)
                ) {
                    Text(text = action.label, style = EvangelizaTheme.textStyles.body)
                }
            }
        }
    }
}
