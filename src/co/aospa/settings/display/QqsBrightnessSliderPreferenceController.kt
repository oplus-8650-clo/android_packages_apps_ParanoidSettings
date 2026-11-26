/*
 * SPDX-FileCopyrightText: 2026 The Paranoid Android Project
 * SPDX-License-Identifier: Apache-2.0
 */

package co.aospa.settings.display

import android.content.Context
import android.provider.Settings
import com.android.settings.R
import com.android.settings.core.TogglePreferenceController

class QqsBrightnessSliderPreferenceController(context: Context, key: String) :
    TogglePreferenceController(context, key) {

    override fun getAvailabilityStatus() = AVAILABLE

    override fun isChecked() =
        Settings.Secure.getInt(mContext.contentResolver, Settings.Secure.QQS_BRIGHTNESS_SLIDER, 1) ==
            1

    override fun setChecked(isChecked: Boolean) =
        Settings.Secure.putInt(
            mContext.contentResolver,
            Settings.Secure.QQS_BRIGHTNESS_SLIDER,
            if (isChecked) 1 else 0,
        )

    override fun getSliceHighlightMenuRes() = R.string.menu_key_display
}
