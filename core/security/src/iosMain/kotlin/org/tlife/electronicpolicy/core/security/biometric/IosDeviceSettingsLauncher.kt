package org.tlife.electronicpolicy.core.security.biometric

import platform.Foundation.NSURL
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationOpenSettingsURLString

/** iOS has no public deep link to Face ID / Touch ID setup; this opens the app's page in Settings. */
internal class IosDeviceSettingsLauncher : DeviceSettingsLauncher {
    override fun openBiometricSettings(): Boolean {
        val url = NSURL.URLWithString(UIApplicationOpenSettingsURLString) ?: return false
        val application = UIApplication.sharedApplication
        if (!application.canOpenURL(url)) return false
        application.openURL(url, options = emptyMap<Any?, Any?>(), completionHandler = null)
        return true
    }
}
