package blbl.cat3399.core.ui

import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.recyclerview.widget.StaggeredGridLayoutManager

/**
 * First adapter position currently visible in the given RecyclerView.
 *
 * Falls back to 0 when the layout manager is not laid out yet, so callers keep a sane target.
 */
internal fun firstVisibleAdapterPosition(recyclerView: RecyclerView): Int {
    val lm = recyclerView.layoutManager ?: return 0
    val pos =
        when (lm) {
            is StaggeredGridLayoutManager ->
                lm.findFirstVisibleItemPositions(null).minOrNull() ?: RecyclerView.NO_POSITION
            is LinearLayoutManager -> lm.findFirstVisibleItemPosition()
            else -> RecyclerView.NO_POSITION
        }
    return if (pos >= 0) pos else 0
}

private fun lastVisibleAdapterPosition(recyclerView: RecyclerView): Int {
    val lm = recyclerView.layoutManager ?: return RecyclerView.NO_POSITION
    return when (lm) {
        is StaggeredGridLayoutManager ->
            lm.findLastVisibleItemPositions(null).maxOrNull() ?: RecyclerView.NO_POSITION
        is LinearLayoutManager -> lm.findLastVisibleItemPosition()
        else -> RecyclerView.NO_POSITION
    }
}

/**
 * Focus target when entering the content list from the sidebar (DPAD_RIGHT) or from the tab
 * strip (DPAD_DOWN).
 *
 * Instead of always jumping to adapter position 0 (which scrolls the list back to the top), stay
 * on a cell that is already on screen: use the last focused cell if it is still visible, otherwise
 * the first currently visible cell.
 */
internal fun resolveNearestVisibleFocusPosition(
    recyclerView: RecyclerView,
    lastFocusedPosition: Int?,
    itemCount: Int,
): Int {
    if (itemCount <= 0) return 0
    val first = firstVisibleAdapterPosition(recyclerView).coerceIn(0, itemCount - 1)
    val last = lastVisibleAdapterPosition(recyclerView)
    if (lastFocusedPosition != null && last >= 0 && lastFocusedPosition in first..last) {
        return lastFocusedPosition.coerceIn(0, itemCount - 1)
    }
    return first
}
