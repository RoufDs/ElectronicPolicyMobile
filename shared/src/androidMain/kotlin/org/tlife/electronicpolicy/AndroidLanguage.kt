package org.tlife.electronicpolicy

import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import org.tlife.electronicpolicy.core.resources.AppLanguage
import org.tlife.electronicpolicy.core.resources.LanguageApplier
import java.util.Locale

private const val PREFS = "tlife_language"
private const val KEY = "code"

/**
 * Applies the in-app language to a freshly created activity (call from `attachBaseContext`). The code is kept in
 * plain preferences because it is read before anything async is possible and is not sensitive.
 */
fun Context.withSavedLanguage(): Context {
    val code = getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null) ?: return this
    val locale = Locale(code)
    Locale.setDefault(locale)
    val configuration = Configuration(resources.configuration).apply { setLocale(locale) }
    return createConfigurationContext(configuration)
}

/** Remembers the choice and recreates the visible activity so every string is re-read in the new language. */
internal class AndroidLanguageApplier(private val app: Application) :
    LanguageApplier,
    Application.ActivityLifecycleCallbacks {
    private var top: Activity? = null

    override fun apply(language: AppLanguage) {
        app
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY, language.code)
            .apply()
        Locale.setDefault(Locale(language.code))
        top?.recreate()
    }

    override fun onActivityResumed(activity: Activity) {
        top = activity
    }

    override fun onActivityPaused(activity: Activity) {
        if (top === activity) top = null
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit

    override fun onActivityStarted(activity: Activity) = Unit

    override fun onActivityStopped(activity: Activity) = Unit

    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit

    override fun onActivityDestroyed(activity: Activity) = Unit
}
