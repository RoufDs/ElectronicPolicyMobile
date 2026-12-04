package org.tlife.electronicpolicy.core.designsystem.component

import androidx.compose.runtime.Composable

/**
 * Sets the status-bar icon color for the screen entering composition: [light] icons on dark
 * backgrounds (the hero top bar, dark theme), dark icons on light ones. Applied when the screen
 * enters, so the screen on top of the navigation stack wins.
 */
@Composable
expect fun StatusBarIcons(light: Boolean)
