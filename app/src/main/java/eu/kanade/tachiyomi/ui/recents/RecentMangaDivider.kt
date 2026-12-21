package eu.kanade.tachiyomi.ui.recents

import android.graphics.Rect
import android.view.View
import androidx.recyclerview.widget.RecyclerView
import eu.kanade.tachiyomi.util.system.dpToPx

/** Inset only the swipeable entries. Section titles and footer actions use the full width. */
class RecentMangaDivider : RecyclerView.ItemDecoration() {
    private val gutter = 16.dpToPx
    private val gap = 3.dpToPx

    override fun getItemOffsets(outRect: Rect, view: View, parent: RecyclerView, state: RecyclerView.State) {
        if (parent.getChildViewHolder(view) is RecentMangaHolder) {
            outRect.set(gutter, gap, gutter, gap)
        } else {
            outRect.setEmpty()
        }
    }
}
