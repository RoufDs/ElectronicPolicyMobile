package org.tlife.electronicpolicy.root.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import org.jetbrains.compose.resources.stringResource
import org.tlife.electronicpolicy.core.designsystem.component.PrimaryButton
import org.tlife.electronicpolicy.core.designsystem.component.TLifeTopBar
import org.tlife.electronicpolicy.core.designsystem.component.TextActionButton
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeSpacing
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeTheme
import org.tlife.electronicpolicy.core.resources.Res
import org.tlife.electronicpolicy.core.resources.placeholder_body
import org.tlife.electronicpolicy.core.resources.placeholder_contact_title
import org.tlife.electronicpolicy.core.resources.placeholder_continue_debug
import org.tlife.electronicpolicy.core.resources.placeholder_main_title
import org.tlife.electronicpolicy.core.resources.placeholder_reset_debug
import org.tlife.electronicpolicy.core.resources.placeholder_unlock_title
import org.tlife.electronicpolicy.root.PlaceholderKind
import org.tlife.electronicpolicy.root.RootComponent

/** Stand-in for screens outside section 1 (Main, Unlock, Contact). Debug builds get shortcuts. */
@Composable
internal fun PlaceholderScreen(child: RootComponent.Child.Placeholder, modifier: Modifier = Modifier) {
    val colors = TLifeTheme.colors
    val title =
        when (child.kind) {
            PlaceholderKind.Main -> Res.string.placeholder_main_title
            PlaceholderKind.Unlock -> Res.string.placeholder_unlock_title
            PlaceholderKind.Contact -> Res.string.placeholder_contact_title
        }
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(colors.background),
    ) {
        TLifeTopBar(title = stringResource(title), onBack = child.onBack)
        Column(
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(TLifeSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(TLifeSpacing.md, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(Res.string.placeholder_body),
                style = TLifeTheme.typography.bodyLarge,
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
            )
            child.onContinue?.let { onContinue ->
                PrimaryButton(text = stringResource(Res.string.placeholder_continue_debug), onClick = onContinue)
            }
            child.onReset?.let { onReset ->
                TextActionButton(text = stringResource(Res.string.placeholder_reset_debug), onClick = onReset)
            }
        }
    }
}
