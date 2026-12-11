package org.tlife.electronicpolicy

import android.content.Context
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge

class MainActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) {
        // The in-app language (TH/EN) applies before any resource is read.
        super.attachBaseContext(newBase.withSavedLanguage())
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (!BuildConfig.DEBUG) {
            // Keeps citizen ID, OTP and policy data out of screenshots, screen recording and the Recents thumbnail.
            // Debug builds stay capturable for QA screenshots.
            window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        }
        // Once, before setContent: biometric launcher registration + Decompose root.
        val root = createTLifeRoot()
        setContent { App(root) }
    }
}
