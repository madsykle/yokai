package eu.kanade.tachiyomi.ui.recents.options

import android.view.View
import android.view.View.inflate
import android.view.ViewGroup
import androidx.core.view.updateLayoutParams
import eu.kanade.tachiyomi.util.system.dpToPx
import com.google.android.material.tabs.TabLayout
import androidx.annotation.IntRange
import androidx.core.view.isVisible
import dev.icerock.moko.resources.StringResource
import eu.kanade.tachiyomi.R
import yokai.i18n.MR
import yokai.util.lang.getString
import dev.icerock.moko.resources.compose.stringResource
import eu.kanade.tachiyomi.ui.recents.RecentsController
import eu.kanade.tachiyomi.widget.TabbedBottomSheetDialog

class TabbedRecentsOptionsSheet(val controller: RecentsController, @IntRange(from = 0, to = 2) startingTab: Int) :
    TabbedBottomSheetDialog(controller.activity!!) {

    private val generalView = inflate(controller.activity!!, R.layout.recents_general_view, null) as RecentsGeneralView
    private val historyView = inflate(controller.activity!!, R.layout.recents_history_view, null) as RecentsHistoryView
    private val updatesView = inflate(controller.activity!!, R.layout.recents_updates_view, null) as RecentsUpdatesView

    init {
        binding.menu.isVisible = false
        binding.tabs.apply {
            updateLayoutParams<ViewGroup.MarginLayoutParams> {
                marginStart = 16.dpToPx
                marginEnd = 16.dpToPx
                topMargin = 10.dpToPx
            }
            setBackgroundResource(R.drawable.recents_segment_track)
            setSelectedTabIndicator(R.drawable.recents_segment)
            setSelectedTabIndicatorColor(0xFF3A3A3C.toInt())
            setSelectedTabIndicatorGravity(TabLayout.INDICATOR_GRAVITY_CENTER)
            setTabIndicatorFullWidth(true)
            setTabTextColors(0xFFB3B3BA.toInt(), 0xFFFFFFFF.toInt())
        }
        binding.pager.overScrollMode = View.OVER_SCROLL_NEVER
        generalView.controller = controller
        historyView.controller = controller
        updatesView.controller = controller

        binding.tabs.getTabAt(startingTab)?.select()
    }

    override fun dismiss() {
        super.dismiss()
        controller.displaySheet = null
    }

    override fun getTabViews(): List<View> = listOf(
        generalView,
        historyView,
        updatesView,
    )

    override fun getTabTitles(): List<StringResource> = listOf(
        MR.strings.general,
        MR.strings.history,
        MR.strings.updates,
    )
}
