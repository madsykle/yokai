package eu.kanade.tachiyomi.ui.setting.controllers

import androidx.preference.PreferenceScreen
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.ui.setting.SettingsLegacyController
import eu.kanade.tachiyomi.ui.setting.defaultValue
import eu.kanade.tachiyomi.ui.setting.onChange
import eu.kanade.tachiyomi.ui.setting.preferenceCategory
import eu.kanade.tachiyomi.ui.setting.switchPreference
import yokai.i18n.MR
import yokai.presentation.theme.GlassMaterial
import eu.kanade.tachiyomi.ui.setting.titleMRes

class SettingsAppearanceController : SettingsLegacyController() {
    override fun setupPreferenceScreen(screen: PreferenceScreen) = screen.apply {
        titleMRes = MR.strings.appearance
        preferenceCategory {
            title = context.getString(R.string.oboro_material_title)
            val reduceTransparency = switchPreference {
                key = GlassMaterial.REDUCE_TRANSPARENCY
                title = context.getString(R.string.oboro_reduce_transparency)
                summary = context.getString(R.string.oboro_reduce_transparency_summary)
                defaultValue = false
                onChange {
                    activity?.recreate()
                    true
                }
            }
            switchPreference {
                key = GlassMaterial.STRONG_TINT
                title = context.getString(R.string.oboro_strong_tint)
                summary = context.getString(R.string.oboro_strong_tint_summary)
                defaultValue = true
                isEnabled = !reduceTransparency.isChecked
                onChange {
                    activity?.recreate()
                    true
                }
            }
        }
    }
}
