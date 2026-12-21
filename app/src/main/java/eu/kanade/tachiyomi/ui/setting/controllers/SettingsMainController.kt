package eu.kanade.tachiyomi.ui.setting.controllers

import android.app.ActivityManager
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import androidx.core.content.getSystemService
import androidx.preference.PreferenceScreen
import com.bluelinelabs.conductor.Controller
import com.bluelinelabs.conductor.RouterTransaction
import com.bluelinelabs.conductor.changehandler.SimpleSwapChangeHandler
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.ui.main.FloatingSearchInterface
import eu.kanade.tachiyomi.ui.more.AboutController
import eu.kanade.tachiyomi.ui.setting.SettingsLegacyController
import eu.kanade.tachiyomi.ui.setting.controllers.legacy.SettingsAdvancedLegacyController
import eu.kanade.tachiyomi.ui.setting.controllers.legacy.SettingsDataLegacyController
import eu.kanade.tachiyomi.ui.setting.controllers.search.SettingsSearchController
import eu.kanade.tachiyomi.ui.setting.iconRes
import eu.kanade.tachiyomi.ui.setting.iconTint
import eu.kanade.tachiyomi.ui.setting.onClick
import eu.kanade.tachiyomi.ui.setting.onLongClick
import eu.kanade.tachiyomi.ui.setting.preference
import eu.kanade.tachiyomi.ui.setting.preferenceCategory
import eu.kanade.tachiyomi.ui.setting.preferenceLongClickable
import eu.kanade.tachiyomi.util.system.toast
import eu.kanade.tachiyomi.util.view.activityBinding
import eu.kanade.tachiyomi.util.view.fadeTransactionHandler
import eu.kanade.tachiyomi.util.view.openInBrowser
import eu.kanade.tachiyomi.util.view.withFadeTransaction
import yokai.i18n.MR
import yokai.util.lang.getString
import eu.kanade.tachiyomi.ui.setting.titleMRes as titleRes

class SettingsMainController : SettingsLegacyController(), FloatingSearchInterface {

    init {
        setHasOptionsMenu(true)
    }

    override fun setupPreferenceScreen(screen: PreferenceScreen) = with(screen) {
        titleRes = MR.strings.settings

        preferenceCategory {
            layoutResource = R.layout.oboro_section_title
            title = context.getString(R.string.oboro_settings_personalize)

            preference {
                iconRes = R.drawable.ic_tune_24dp
                iconTint = 0xFFA5A5AC.toInt()
                layoutResource = R.layout.oboro_setting_row
                widgetLayoutResource = R.layout.oboro_disclosure
                titleRes = MR.strings.general
                summary = context.getString(R.string.oboro_settings_general_summary)
                onClick { navigateTo(SettingsGeneralController()) }
            }
            preference {
                iconRes = R.drawable.ic_appearance_outline_24dp
                iconTint = 0xFFB49AFF.toInt()
                layoutResource = R.layout.oboro_setting_row
                widgetLayoutResource = R.layout.oboro_disclosure
                titleRes = MR.strings.appearance
                summary = context.getString(R.string.oboro_settings_appearance_summary)
                onClick { navigateTo(SettingsAppearanceController()) }
            }
        }
        preferenceCategory {
            layoutResource = R.layout.oboro_section_title
            title = context.getString(R.string.oboro_settings_reading)

            preference {
                iconRes = R.drawable.ic_library_outline_24dp
                iconTint = 0xFFFF9F42.toInt()
                layoutResource = R.layout.oboro_setting_row
                widgetLayoutResource = R.layout.oboro_disclosure
                titleRes = MR.strings.library
                summary = context.getString(R.string.oboro_settings_library_summary)
                onClick { navigateTo(SettingsLibraryController()) }
            }
            preference {
                iconRes = R.drawable.ic_read_outline_24dp
                iconTint = 0xFF64D2FF.toInt()
                layoutResource = R.layout.oboro_setting_row
                widgetLayoutResource = R.layout.oboro_disclosure
                titleRes = MR.strings.reader
                summary = context.getString(R.string.oboro_settings_reader_summary)
                onClick { navigateTo(SettingsReaderController()) }
            }
            preference {
                iconRes = R.drawable.ic_file_download_24dp
                iconTint = 0xFF40DB83.toInt()
                layoutResource = R.layout.oboro_setting_row
                widgetLayoutResource = R.layout.oboro_disclosure
                titleRes = MR.strings.downloads
                summary = context.getString(R.string.oboro_settings_downloads_summary)
                onClick { navigateTo(SettingsDownloadController()) }
            }
            preference {
                iconRes = R.drawable.ic_browse_outline_24dp
                iconTint = 0xFF409CFF.toInt()
                layoutResource = R.layout.oboro_setting_row
                widgetLayoutResource = R.layout.oboro_disclosure
                titleRes = MR.strings.browse
                summary = context.getString(R.string.oboro_settings_browse_summary)
                onClick { navigateTo(SettingsBrowseController()) }
            }
            preference {
                iconRes = R.drawable.ic_sync_24dp
                iconTint = 0xFFFF789D.toInt()
                layoutResource = R.layout.oboro_setting_row
                widgetLayoutResource = R.layout.oboro_disclosure
                titleRes = MR.strings.tracking
                summary = context.getString(R.string.oboro_settings_tracking_summary)
                onClick { navigateTo(SettingsTrackingController()) }
            }
        }
        preferenceCategory {
            layoutResource = R.layout.oboro_section_title
            title = context.getString(R.string.oboro_settings_app_data)

            preferenceLongClickable {
                iconRes = R.drawable.ic_storage_24dp
                iconTint = 0xFF66D4CE.toInt()
                layoutResource = R.layout.oboro_setting_row
                widgetLayoutResource = R.layout.oboro_disclosure
                titleRes = MR.strings.data_and_storage
                summary = context.getString(R.string.oboro_settings_data_summary)
                onClick { navigateTo(SettingsDataController()) }
                onLongClick {
                    navigateTo(SettingsDataLegacyController())
                    context.toast("You're entering legacy version of 'Data and storage'")
                }
            }
            preference {
                iconRes = R.drawable.ic_security_24dp
                iconTint = 0xFF48D879.toInt()
                layoutResource = R.layout.oboro_setting_row
                widgetLayoutResource = R.layout.oboro_disclosure
                titleRes = MR.strings.security
                summary = context.getString(R.string.oboro_settings_security_summary)
                onClick { navigateTo(SettingsSecurityController()) }
            }
            preferenceLongClickable {
                iconRes = R.drawable.ic_code_24dp
                iconTint = 0xFFB49AFF.toInt()
                layoutResource = R.layout.oboro_setting_row
                widgetLayoutResource = R.layout.oboro_disclosure
                titleRes = MR.strings.advanced
                summary = context.getString(R.string.oboro_settings_advanced_summary)
                onClick { navigateTo(SettingsAdvancedLegacyController()) }
                onLongClick {
                    navigateTo(SettingsAdvancedController())
                    context.toast("You're entering experimental version of 'Advanced'")
                }
            }
            preference {
                iconRes = R.drawable.ic_info_outline_24dp
                iconTint = 0xFF409CFF.toInt()
                layoutResource = R.layout.oboro_setting_row
                widgetLayoutResource = R.layout.oboro_disclosure
                titleRes = MR.strings.about
                summary = context.getString(R.string.oboro_settings_about_summary)
                onClick { navigateTo(AboutController()) }
            }
        }
        this
    }
    override fun onCreateOptionsMenu(menu: Menu, inflater: MenuInflater) {
        inflater.inflate(R.menu.settings_main, menu)
        // Change hint to show global search.
        activityBinding?.searchToolbar?.searchQueryHint = applicationContext?.getString(MR.strings.search_settings)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.action_help -> openInBrowser(URL_HELP)
        }
        return super.onOptionsItemSelected(item)
    }

    override fun onActionViewExpand(item: MenuItem?) {
        val isLowRam = activity?.getSystemService<ActivityManager>()?.isLowRamDevice == true
        router.pushController(
            RouterTransaction.with(SettingsSearchController())
                .pushChangeHandler(SimpleSwapChangeHandler(removesFromViewOnPush = isLowRam))
                .popChangeHandler(fadeTransactionHandler()),
        )
    }

    private fun navigateTo(controller: Controller) {
        router.pushController(controller.withFadeTransaction())
    }

    private companion object {
        private const val URL_HELP = "https://tachiyomi.org/docs/guides/troubleshooting/"
    }
}
