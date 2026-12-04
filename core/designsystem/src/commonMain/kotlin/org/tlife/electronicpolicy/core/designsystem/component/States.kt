package org.tlife.electronicpolicy.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeSpacing
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeTheme
import org.tlife.electronicpolicy.core.resources.Res
import org.tlife.electronicpolicy.core.resources.action_retry
import org.tlife.electronicpolicy.core.resources.error_reference
import org.tlife.electronicpolicy.core.resources.state_loading

private const val ERROR_BACKGROUND_ALPHA = 0.08f

/**
 * Error message with the backend's correlationId as "รหัสอ้างอิง" (so the customer can quote it to
 * the Call Center) and an optional retry.
 */
@Composable
fun ErrorPanel(
    message: String,
    modifier: Modifier = Modifier,
    reference: String? = null,
    onRetry: (() -> Unit)? = null,
) {
    val colors = TLifeTheme.colors
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .background(colors.bad.copy(alpha = ERROR_BACKGROUND_ALPHA), TLifeTheme.shapes.input)
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(text = message, style = TLifeTheme.typography.label, color = colors.bad)
        if (reference != null) {
            Text(
                text = stringResource(Res.string.error_reference, reference),
                style = TLifeTheme.typography.caption,
                color = colors.textSecondary,
            )
        }
        if (onRetry != null) {
            TextActionButton(text = stringResource(Res.string.action_retry), onClick = onRetry, color = colors.primary)
        }
    }
}

@Composable
fun FullScreenLoading(modifier: Modifier = Modifier) {
    val description = stringResource(Res.string.state_loading)
    Box(
        modifier =
            modifier
                .fillMaxSize()
                .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator(color = TLifeTheme.colors.brand)
    }
}

/** Centered message + optional action, for empty and blocking error states. */
@Composable
fun ScreenMessage(
    message: String,
    modifier: Modifier = Modifier,
    reference: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val colors = TLifeTheme.colors
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .padding(TLifeSpacing.xl),
        verticalArrangement = Arrangement.spacedBy(TLifeSpacing.md, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = message, style = TLifeTheme.typography.bodyLarge, color = colors.text, textAlign = TextAlign.Center)
        if (reference != null) {
            Text(
                text = stringResource(Res.string.error_reference, reference),
                style = TLifeTheme.typography.caption,
                color = colors.textSecondary,
            )
        }
        if (actionLabel != null && onAction != null) {
            PrimaryButton(text = actionLabel, onClick = onAction)
        }
    }
}

/** Snackbar host styled with theme tokens. */
@Composable
fun TLifeSnackbarHost(hostState: SnackbarHostState, modifier: Modifier = Modifier) {
    val colors = TLifeTheme.colors
    SnackbarHost(hostState = hostState, modifier = modifier) { data ->
        Snackbar(snackbarData = data, containerColor = colors.text, contentColor = colors.surface)
    }
}
