package org.tlife.electronicpolicy.core.security.biometric

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG

/**
 * Tries, in order: the biometric enrolment screen (API 30+), the fingerprint enrolment screen (API 28-29),
 * then the general security settings. Uses the application context, so each intent is a new task.
 */
internal class AndroidDeviceSettingsLauncher(
    private val context: Context,
) : DeviceSettingsLauncher {
    override fun openBiometricSettings(): Boolean = candidates().any(::start)

    private fun candidates(): List<Intent> =
        buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                add(
                    Intent(Settings.ACTION_BIOMETRIC_ENROLL).putExtra(
                        Settings.EXTRA_BIOMETRIC_AUTHENTICATORS_ALLOWED,
                        BIOMETRIC_STRONG,
                    ),
                )
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                @Suppress("DEPRECATION")
                add(Intent(Settings.ACTION_FINGERPRINT_ENROLL))
            }
            add(Intent(Settings.ACTION_SECURITY_SETTINGS))
        }

    private fun start(intent: Intent): Boolean =
        try {
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: SecurityException) {
            false
        }
}
