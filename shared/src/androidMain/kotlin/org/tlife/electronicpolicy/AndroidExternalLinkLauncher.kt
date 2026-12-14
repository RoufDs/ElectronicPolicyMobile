package org.tlife.electronicpolicy

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import org.tlife.electronicpolicy.core.navigation.ExternalLinkLauncher

/** Opens `https:` links in the browser and `tel:` links in the dialer (the user still has to press call). */
internal class AndroidExternalLinkLauncher(private val context: Context) : ExternalLinkLauncher {
    override fun open(url: String) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        // A device without a browser or dialer (e.g. a tablet) simply does nothing.
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            return
        }
    }
}
