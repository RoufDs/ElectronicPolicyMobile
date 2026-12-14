package org.tlife.electronicpolicy

import org.tlife.electronicpolicy.core.navigation.ExternalLinkLauncher
import platform.Foundation.NSURL
import platform.UIKit.UIApplication

/** Opens `https:` links in Safari and `tel:` links in the dialer. */
internal object IosExternalLinkLauncher : ExternalLinkLauncher {
    override fun open(url: String) {
        val target = NSURL.URLWithString(url) ?: return
        val application = UIApplication.sharedApplication
        if (application.canOpenURL(target)) {
            application.openURL(target, options = emptyMap<Any?, Any?>(), completionHandler = null)
        }
    }
}
