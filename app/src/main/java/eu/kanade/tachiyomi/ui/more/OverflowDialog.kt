package eu.kanade.tachiyomi.ui.more

import android.view.LayoutInflater
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import com.google.android.material.bottomsheet.BottomSheetBehavior
import eu.kanade.tachiyomi.BuildConfig
import eu.kanade.tachiyomi.data.preference.PreferencesHelper
import eu.kanade.tachiyomi.databinding.TachiOverflowLayoutBinding
import eu.kanade.tachiyomi.ui.main.MainActivity
import eu.kanade.tachiyomi.ui.recents.RecentsController
import eu.kanade.tachiyomi.util.system.openInBrowser
import eu.kanade.tachiyomi.widget.E2EBottomSheetDialog
import uy.kohesive.injekt.injectLazy

class OverflowDialog(activity: MainActivity, recents: RecentsController? = null) :
    E2EBottomSheetDialog<TachiOverflowLayoutBinding>(activity) {

    private val preferences: PreferencesHelper by injectLazy()

    override fun createBinding(inflater: LayoutInflater) = TachiOverflowLayoutBinding.inflate(inflater)

    init {
        sheetBehavior.skipCollapsed = true
        sheetBehavior.state = BottomSheetBehavior.STATE_EXPANDED
        val base = binding.actions.paddingBottom
        ViewCompat.setOnApplyWindowInsetsListener(binding.actions) { view, insets ->
            view.updatePadding(bottom = base + insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom)
            insets
        }
        binding.closeMenu.setOnClickListener { dismiss() }
        binding.incognitoModeItem.apply {
            isChecked = preferences.incognitoMode().get()
            setOnCheckedChangeListener { _, enabled -> preferences.incognitoMode().set(enabled) }
        }
        binding.incognitoRow.setOnClickListener { binding.incognitoModeItem.toggle() }
        binding.version.text = "v" + BuildConfig.VERSION_NAME.substringBefore("-")
        if (recents != null) {
            binding.recentActions.visibility = android.view.View.VISIBLE
            binding.downloadItem.setOnClickListener {
                dismiss()
                recents.toggleSheet()
            }
            binding.displayItem.setOnClickListener {
                dismiss()
                recents.showDisplayOptions()
            }
        }
        binding.settingsItem.setOnClickListener {
            dismiss()
            activity.showSettings()
        }
        binding.statsItem.setOnClickListener {
            dismiss()
            activity.showStats()
        }
        binding.aboutItem.setOnClickListener {
            dismiss()
            activity.showAbout()
        }
        binding.helpItem.setOnClickListener {
            dismiss()
            activity.openInBrowser("https://tachiyomi.org/docs/guides/troubleshooting/")
        }
    }
}
