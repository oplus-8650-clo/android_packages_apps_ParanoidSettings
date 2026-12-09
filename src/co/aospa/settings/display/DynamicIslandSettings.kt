/*
 * SPDX-FileCopyrightText: 2026 The Paranoid Android Project
 * SPDX-License-Identifier: Apache-2.0
 */

package co.aospa.settings.display

import android.content.Context
import android.provider.Settings.Secure
import com.android.settings.R
import com.android.settings.core.TogglePreferenceController
import com.android.settings.dashboard.DashboardFragment
import com.android.settings.search.BaseSearchIndexProvider
import com.android.settingslib.search.SearchIndexable

@SearchIndexable
class DynamicIslandSettings : DashboardFragment() {
    override fun getPreferenceScreenResId() = R.xml.dynamic_island_settings

    override fun getLogTag() = "DynamicIslandSettings"

    override fun getMetricsCategory() = -1

    companion object {
        @JvmField
        val SEARCH_INDEX_DATA_PROVIDER = BaseSearchIndexProvider(R.xml.dynamic_island_settings)
    }
}

class DynamicIslandPreferenceController(context: Context, key: String) :
    TogglePreferenceController(context, key) {
    override fun getAvailabilityStatus() = AVAILABLE

    override fun isChecked(): Boolean {
        val default =
            when (preferenceKey) {
                Secure.STATUS_BAR_SHOW_DYNAMIC_ISLAND,
                Secure.DYNAMIC_ISLAND_LANDSCAPE -> 0
                else -> 1
            }
        return Secure.getInt(mContext.contentResolver, preferenceKey, default) != 0
    }

    override fun setChecked(isChecked: Boolean) =
        Secure.putInt(mContext.contentResolver, preferenceKey, if (isChecked) 1 else 0)

    override fun getSliceHighlightMenuRes() = R.string.menu_key_notifications
}
