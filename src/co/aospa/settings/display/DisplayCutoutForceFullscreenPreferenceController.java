/*
 * SPDX-License-Identifier: Apache-2.0
 */

package co.aospa.settings.display;

import android.content.Context;

import com.android.internal.util.crdroid.cutout.CutoutFullscreenController;
import com.android.settings.core.BasePreferenceController;

public class DisplayCutoutForceFullscreenPreferenceController extends BasePreferenceController {
    private static CutoutFullscreenController sController;

    public DisplayCutoutForceFullscreenPreferenceController(Context context, String key) {
        super(context, key);
    }

    // The framework controller registers a process-lifetime settings observer.
    static synchronized CutoutFullscreenController getController(Context context) {
        if (sController == null) {
            sController = new CutoutFullscreenController(context.getApplicationContext());
        }
        return sController;
    }

    @Override
    public int getAvailabilityStatus() {
        return getController(mContext).isSupported() ? AVAILABLE : UNSUPPORTED_ON_DEVICE;
    }
}
