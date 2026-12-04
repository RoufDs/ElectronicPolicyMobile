package org.tlife.electronicpolicy.core.designsystem.component

import androidx.compose.runtime.Composable

// iOS: the status-bar style belongs to the hosting UIViewController (preferredStatusBarStyle).
// TODO: wire it from iosApp once the iOS shell is styled; the system default is used meanwhile.
@Composable
actual fun StatusBarIcons(light: Boolean) = Unit
