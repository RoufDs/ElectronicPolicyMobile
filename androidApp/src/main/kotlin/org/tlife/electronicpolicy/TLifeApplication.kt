package org.tlife.electronicpolicy

import android.app.Application
import org.tlife.electronicpolicy.core.common.config.AppConfig

class TLifeApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        startTLife(
            AppConfig(
                isDebug = BuildConfig.DEBUG,
                // Debug builds talk to the in-app mock backend until API Core is available.
                useMockBackend = BuildConfig.DEBUG,
                baseUrl = BuildConfig.API_BASE_URL,
                versionName = BuildConfig.VERSION_NAME,
            ),
        )
    }
}
