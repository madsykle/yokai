package eu.kanade.tachiyomi.ui.setting

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ArgbEvaluator
import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.graphics.drawable.RippleDrawable
import android.os.Bundle
import android.util.TypedValue
import android.view.ContextThemeWrapper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.view.updatePaddingRelative
import androidx.preference.Preference
import androidx.preference.PreferenceCategory
import androidx.preference.PreferenceController
import androidx.preference.PreferenceGroup
import androidx.preference.PreferenceGroupAdapter
import androidx.preference.PreferenceScreen
import androidx.preference.PreferenceViewHolder
import androidx.recyclerview.widget.RecyclerView
import com.bluelinelabs.conductor.ControllerChangeHandler
import com.bluelinelabs.conductor.ControllerChangeType
import eu.kanade.tachiyomi.R
import yokai.i18n.MR
import yokai.util.lang.getString
import dev.icerock.moko.resources.compose.stringResource
import eu.kanade.tachiyomi.data.preference.PreferencesHelper
import eu.kanade.tachiyomi.data.preference.changesIn
import eu.kanade.tachiyomi.ui.base.controller.BaseControllerPreferenceControllerCommonInterface
import eu.kanade.tachiyomi.ui.main.FloatingSearchInterface
import eu.kanade.tachiyomi.util.system.getResourceColor
import eu.kanade.tachiyomi.util.view.BackHandlerControllerInterface
import eu.kanade.tachiyomi.util.view.backgroundColor
import eu.kanade.tachiyomi.util.view.isControllerVisible
import eu.kanade.tachiyomi.util.view.scrollViewWith
import eu.kanade.tachiyomi.widget.LinearLayoutManagerAccurateOffset
import kotlinx.coroutines.MainScope
import uy.kohesive.injekt.injectLazy
import yokai.domain.base.BasePreferences
import java.util.*

abstract class SettingsLegacyController : PreferenceController(), SettingsControllerInterface, BackHandlerControllerInterface, BaseControllerPreferenceControllerCommonInterface {

    var preferenceKey: String? = null
    val basePreferences: BasePreferences by injectLazy()
    val preferences: PreferencesHelper by injectLazy()
    val viewScope = MainScope()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        listView.layoutManager = LinearLayoutManagerAccurateOffset(view.context)
        val gutter = view.resources.getDimensionPixelSize(R.dimen.oboro_gutter)
        listView.updatePaddingRelative(start = gutter, end = gutter)
        setDivider(null)
    }

    @SuppressLint("RestrictedApi")
    override fun onCreateAdapter(preferenceScreen: PreferenceScreen): RecyclerView.Adapter<*> =
        object : PreferenceGroupAdapter(preferenceScreen) {
            override fun onBindViewHolder(holder: PreferenceViewHolder, position: Int) {
                super.onBindViewHolder(holder, position)
                val preference = getItem(position) ?: return
                val row = holder.itemView
                val resources = row.resources
                val gutter = resources.getDimensionPixelSize(R.dimen.oboro_gutter)
                val category = preference is PreferenceCategory
                row.minimumHeight = if (category) 0 else resources.getDimensionPixelSize(R.dimen.oboro_touch_target)
                val compact = preference.layoutResource == R.layout.oboro_option_row
                val vertical = if (compact) gutter * 3 / 8 else gutter * 5 / 8
                row.updatePaddingRelative(
                    start = gutter,
                    end = gutter,
                    top = if (category) gutter else vertical,
                    bottom = if (category) gutter / 2 else vertical,
                )
                (holder.findViewById(android.R.id.title) as? TextView)?.apply {
                    isSingleLine = false
                    if (category) {
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                        setTextColor(context.getResourceColor(android.R.attr.textColorSecondary))
                    }
                }
                holder.isDividerAllowedAbove = false
                holder.isDividerAllowedBelow = false
                if (category) {
                    row.background = null
                    return
                }
                val previous = if (position > 0) getItem(position - 1) else null
                val next = if (position + 1 < itemCount) getItem(position + 1) else null
                val first = previous == null || previous is PreferenceCategory || previous.parent != preference.parent
                val last = next == null || next is PreferenceCategory || next.parent != preference.parent
                val radius = resources.getDimension(R.dimen.oboro_panel_radius)
                val corners = floatArrayOf(
                    if (first) radius else 0f, if (first) radius else 0f,
                    if (first) radius else 0f, if (first) radius else 0f,
                    if (last) radius else 0f, if (last) radius else 0f,
                    if (last) radius else 0f, if (last) radius else 0f,
                )
                val surface = GradientDrawable().apply {
                    setColor(row.context.getResourceColor(R.attr.colorSurface))
                    cornerRadii = corners
                }
                val content = if (last) surface else LayerDrawable(
                    arrayOf(surface, ColorDrawable(row.context.getColor(R.color.divider))),
                ).apply {
                    setLayerHeight(1, (resources.displayMetrics.density / 2).toInt().coerceAtLeast(1))
                    setLayerGravity(1, android.view.Gravity.BOTTOM)
                    val start = if (preference.layoutResource == R.layout.oboro_setting_row) gutter * 15 / 4 else gutter
                    val rtl = row.layoutDirection == View.LAYOUT_DIRECTION_RTL
                    setLayerInset(1, if (rtl) gutter else start, 0, if (rtl) start else gutter, 0)
                }
                row.background = RippleDrawable(
                    ColorStateList.valueOf(row.context.getResourceColor(R.attr.colorControlHighlight)),
                    content,
                    GradientDrawable().apply {
                        setColor(Color.WHITE)
                        cornerRadii = corners
                    },
                )
            }
        }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup, savedInstanceState: Bundle?): View {
        val view = super.onCreateView(inflater, container, savedInstanceState)
        view.backgroundColor = view.context.getResourceColor(R.attr.background)
        scrollViewWith(listView, padBottom = true)
        return view
    }

    override fun onAttach(view: View) {
        super.onAttach(view)

        preferenceKey?.let { prefKey ->
            val adapter = listView.adapter
            scrollToPreference(prefKey)

            listView.post {
                if (adapter is PreferenceGroup.PreferencePositionCallback) {
                    val pos = adapter.getPreferenceAdapterPosition(prefKey)
                    listView.findViewHolderForAdapterPosition(pos)?.let {
                        animatePreferenceHighlight(it.itemView)
                    }
                    preferenceKey = null
                }
            }
        }
    }

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        val screen = preferenceManager.createPreferenceScreen(getThemedContext())
        preferenceScreen = screen
        setupPreferenceScreen(screen)
        val standardLayout = Preference(screen.context).layoutResource
        fun compactRows(group: PreferenceGroup) {
            for (index in 0 until group.preferenceCount) {
                val option = group.getPreference(index)
                if (option is PreferenceCategory) {
                    option.layoutResource = R.layout.oboro_section_title
                } else if (option.layoutResource == standardLayout && option !is androidx.preference.DropDownPreference) {
                    option.layoutResource = R.layout.oboro_option_row
                }
                if (option is PreferenceGroup) compactRows(option)
            }
        }
        compactRows(screen)
    }

    abstract fun setupPreferenceScreen(screen: PreferenceScreen): PreferenceScreen

    private fun getThemedContext(): Context {
        val tv = TypedValue()
        activity!!.theme.resolveAttribute(R.attr.preferenceTheme, tv, true)
        return ContextThemeWrapper(activity, tv.resourceId)
    }

    private fun animatePreferenceHighlight(view: View) {
        val foreground = view.foreground
        val highlight = ColorDrawable(Color.TRANSPARENT)
        view.foreground = highlight
        ValueAnimator
            .ofObject(ArgbEvaluator(), Color.TRANSPARENT, view.context.getResourceColor(R.attr.colorControlHighlight))
            .apply {
                duration = 500L
                repeatCount = 3
                repeatMode = ValueAnimator.REVERSE
                addUpdateListener { animator -> highlight.color = animator.animatedValue as Int }
                addListener(object : AnimatorListenerAdapter() {
                    override fun onAnimationEnd(animation: Animator) {
                        if (view.foreground === highlight) view.foreground = foreground
                    }
                })
                start()
            }
    }

    override fun getTitle(): String? = __getTitle() ?: preferenceScreen?.title?.toString()

    override fun getSearchTitle(): String? {
        return if (this is FloatingSearchInterface) {
            searchTitle(preferenceScreen?.title?.toString()?.lowercase(Locale.ROOT))
        } else {
            null
        }
    }

    fun setTitle() = __setTitle()

    override fun onChangeStarted(handler: ControllerChangeHandler, type: ControllerChangeType) {
        if (type.isEnter && isControllerVisible) {
            setTitle()
        } else if (type.isEnter) {
            view?.alpha = 0f
        }
        setHasOptionsMenu(type.isEnter && isControllerVisible)
        super.onChangeStarted(handler, type)
    }

    inline fun <T> Preference.visibleIf(preference: eu.kanade.tachiyomi.core.preference.Preference<T>, crossinline block: (T) -> Boolean) {
        preference.changesIn(viewScope) { isVisible = block(it) }
    }
}
