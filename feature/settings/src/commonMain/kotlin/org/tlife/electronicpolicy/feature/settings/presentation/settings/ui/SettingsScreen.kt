package org.tlife.electronicpolicy.feature.settings.presentation.settings.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import org.tlife.electronicpolicy.core.designsystem.component.CenterModal
import org.tlife.electronicpolicy.core.designsystem.component.ModalTitle
import org.tlife.electronicpolicy.core.designsystem.component.OutlinedPillButton
import org.tlife.electronicpolicy.core.designsystem.component.PrimaryButton
import org.tlife.electronicpolicy.core.designsystem.component.ScreenMessage
import org.tlife.electronicpolicy.core.designsystem.component.SectionTitle
import org.tlife.electronicpolicy.core.designsystem.component.SegmentedControl
import org.tlife.electronicpolicy.core.designsystem.component.Skeleton
import org.tlife.electronicpolicy.core.designsystem.component.TLifeCard
import org.tlife.electronicpolicy.core.designsystem.component.TLifeSnackbarHost
import org.tlife.electronicpolicy.core.designsystem.component.TLifeTopBar
import org.tlife.electronicpolicy.core.designsystem.component.TextActionButton
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeSpacing
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeTheme
import org.tlife.electronicpolicy.core.resources.AppLanguage
import org.tlife.electronicpolicy.core.resources.Res
import org.tlife.electronicpolicy.core.resources.action_cancel
import org.tlife.electronicpolicy.core.resources.action_retry
import org.tlife.electronicpolicy.core.resources.settings_biometric
import org.tlife.electronicpolicy.core.resources.settings_biometric_need_body
import org.tlife.electronicpolicy.core.resources.settings_biometric_need_title
import org.tlife.electronicpolicy.core.resources.settings_biometric_open_settings
import org.tlife.electronicpolicy.core.resources.settings_biometric_sub
import org.tlife.electronicpolicy.core.resources.settings_cancel_account
import org.tlife.electronicpolicy.core.resources.settings_change_pin
import org.tlife.electronicpolicy.core.resources.settings_language
import org.tlife.electronicpolicy.core.resources.settings_logout
import org.tlife.electronicpolicy.core.resources.settings_logout_body
import org.tlife.electronicpolicy.core.resources.settings_logout_title
import org.tlife.electronicpolicy.core.resources.settings_marketing
import org.tlife.electronicpolicy.core.resources.settings_marketing_sub
import org.tlife.electronicpolicy.core.resources.settings_notif_change
import org.tlife.electronicpolicy.core.resources.settings_notif_claim
import org.tlife.electronicpolicy.core.resources.settings_notif_news
import org.tlife.electronicpolicy.core.resources.settings_notif_pay
import org.tlife.electronicpolicy.core.resources.settings_notif_security
import org.tlife.electronicpolicy.core.resources.settings_notif_security_locked
import org.tlife.electronicpolicy.core.resources.settings_profile_link
import org.tlife.electronicpolicy.core.resources.settings_profile_note
import org.tlife.electronicpolicy.core.resources.settings_section_consent
import org.tlife.electronicpolicy.core.resources.settings_section_general
import org.tlife.electronicpolicy.core.resources.settings_section_notifications
import org.tlife.electronicpolicy.core.resources.settings_section_security
import org.tlife.electronicpolicy.core.resources.settings_terms
import org.tlife.electronicpolicy.core.resources.settings_terms_accepted
import org.tlife.electronicpolicy.core.resources.settings_title
import org.tlife.electronicpolicy.core.resources.settings_version
import org.tlife.electronicpolicy.core.resources.settings_version_demo
import org.tlife.electronicpolicy.core.resources.settings_version_value
import org.tlife.electronicpolicy.feature.settings.domain.model.NotificationKind
import org.tlife.electronicpolicy.feature.settings.presentation.settings.SettingsComponent
import org.tlife.electronicpolicy.feature.settings.presentation.settings.SettingsStore

private const val SKELETON_CARDS = 3
private val SKELETON_HEIGHT = 120.dp
private val LANGUAGE_WIDTH = 104.dp

@Composable
fun SettingsContent(component: SettingsComponent, modifier: Modifier = Modifier) {
    val state by component.state.collectAsState()
    val language by component.language.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(component) {
        component.failuresFlow.collect { snackbarHostState.showSnackbar(getString(it.message)) }
    }
    Box(modifier = modifier.fillMaxSize()) {
        SettingsScreen(
            state = state,
            language = language,
            versionText = versionText(component.versionName, component.isDemo),
            onIntent = component::onIntent,
            onLanguage = component::onLanguage,
            onBack = component::onBack,
        )
        TLifeSnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 96.dp),
        )
    }
}

@Composable
private fun versionText(versionName: String, isDemo: Boolean): String =
    if (isDemo) {
        stringResource(Res.string.settings_version_demo, versionName)
    } else {
        stringResource(Res.string.settings_version_value, versionName)
    }

/** Loading = skeleton cards; error = message with reference and retry; there is no empty state (the profile exists). */
@Composable
internal fun SettingsScreen(
    state: SettingsStore.State,
    language: AppLanguage,
    versionText: String,
    onIntent: (SettingsStore.Intent) -> Unit,
    onLanguage: (AppLanguage) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize().background(TLifeTheme.colors.background)) {
        TLifeTopBar(title = stringResource(Res.string.settings_title), onBack = onBack)
        val error = state.error
        when {
            state.showSkeleton -> {
                Column(
                    Modifier.fillMaxWidth().padding(TLifeSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(TLifeSpacing.md),
                ) {
                    repeat(SKELETON_CARDS) { Skeleton(Modifier.fillMaxWidth().height(SKELETON_HEIGHT)) }
                }
            }

            error != null && !state.loaded -> {
                ScreenMessage(
                    message = stringResource(error.message),
                    reference = error.reference,
                    actionLabel = if (error.retryable) stringResource(Res.string.action_retry) else null,
                    onAction = { onIntent(SettingsStore.Intent.Retry) },
                )
            }

            else -> {
                SettingsBody(state, language, versionText, onIntent, onLanguage)
            }
        }
    }
}

@Composable
private fun SettingsBody(
    state: SettingsStore.State,
    language: AppLanguage,
    versionText: String,
    onIntent: (SettingsStore.Intent) -> Unit,
    onLanguage: (AppLanguage) -> Unit,
) {
    var confirmLogout by remember { mutableStateOf(false) }
    if (state.biometric.showSettingsDialog) BiometricSettingsDialog(onIntent)
    if (confirmLogout) {
        LogoutDialog(
            onDismiss = { confirmLogout = false },
            onConfirm = {
                confirmLogout = false
                onIntent(SettingsStore.Intent.Logout)
            },
        )
    }
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = TLifeSpacing.lg, end = TLifeSpacing.lg, bottom = TLifeSpacing.xl),
    ) {
        Spacer(Modifier.height(TLifeSpacing.lg))
        ProfileCard(state.profile, onOpenChangeInfo = { onIntent(SettingsStore.Intent.OpenChangeInfo) })
        SectionTitle(stringResource(Res.string.settings_section_security))
        SecurityCard(state.biometric, onIntent)
        SectionTitle(stringResource(Res.string.settings_section_notifications))
        NotificationsCard(state, onIntent)
        SectionTitle(stringResource(Res.string.settings_section_consent))
        ConsentCard(state, onIntent)
        SectionTitle(stringResource(Res.string.settings_section_general))
        GeneralCard(language, versionText, onIntent, onLanguage)
        Spacer(Modifier.height(TLifeSpacing.xl))
        OutlinedPillButton(
            text = stringResource(Res.string.settings_logout),
            onClick = { confirmLogout = true },
        )
    }
}

@Composable
private fun ProfileCard(profile: SettingsStore.ProfileUi, onOpenChangeInfo: () -> Unit) {
    val colors = TLifeTheme.colors
    TLifeCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ProfileAvatar(profile.initial)
            Column(Modifier.weight(1f)) {
                Text(text = profile.name, style = TLifeTheme.typography.titleSmall, color = colors.text)
                Text(text = profile.contact, style = TLifeTheme.typography.caption, color = colors.textSecondary)
            }
        }
        Text(
            text = stringResource(Res.string.settings_profile_note),
            style = TLifeTheme.typography.caption,
            color = colors.textSecondary,
            modifier = Modifier.padding(top = TLifeSpacing.md),
        )
        TextActionButton(
            text = stringResource(Res.string.settings_profile_link),
            onClick = onOpenChangeInfo,
            color = colors.primary,
        )
    }
}

@Composable
private fun SecurityCard(biometric: SettingsStore.BiometricUi, onIntent: (SettingsStore.Intent) -> Unit) {
    TLifeCard {
        NavigationRow(
            title = stringResource(Res.string.settings_change_pin),
            onClick = { onIntent(SettingsStore.Intent.OpenChangePin) },
        )
        // A device without any biometric feature never shows the row.
        if (biometric.visible) {
            RowDivider()
            SwitchRow(
                title = stringResource(Res.string.settings_biometric),
                subtitle = stringResource(Res.string.settings_biometric_sub),
                checked = biometric.on,
                enabled = !biometric.busy,
                onCheckedChange = { onIntent(SettingsStore.Intent.ToggleBiometric(it)) },
            )
        }
    }
}

@Composable
private fun NotificationsCard(state: SettingsStore.State, onIntent: (SettingsStore.Intent) -> Unit) {
    val prefs = state.notifications
    val enabled = !state.savingNotifications
    val rows =
        listOf(
            Triple(NotificationKind.Claim, Res.string.settings_notif_claim, prefs.claim),
            Triple(NotificationKind.Change, Res.string.settings_notif_change, prefs.change),
            Triple(NotificationKind.Pay, Res.string.settings_notif_pay, prefs.pay),
            Triple(NotificationKind.News, Res.string.settings_notif_news, prefs.news),
        )
    TLifeCard {
        rows.forEach { (kind, title, on) ->
            SwitchRow(
                title = stringResource(title),
                checked = on,
                enabled = enabled,
                onCheckedChange = { onIntent(SettingsStore.Intent.ToggleNotification(kind, it)) },
            )
            RowDivider()
        }
        // Security alerts are always on: shown, never switchable.
        SwitchRow(
            title = stringResource(Res.string.settings_notif_security),
            subtitle = stringResource(Res.string.settings_notif_security_locked),
            checked = true,
            enabled = false,
            onCheckedChange = {},
        )
    }
}

@Composable
private fun ConsentCard(state: SettingsStore.State, onIntent: (SettingsStore.Intent) -> Unit) {
    TLifeCard {
        NavigationRow(
            title = stringResource(Res.string.settings_terms),
            subtitle = stringResource(Res.string.settings_terms_accepted, state.termsVersion, state.termsDate),
            onClick = { onIntent(SettingsStore.Intent.OpenTerms) },
        )
        RowDivider()
        SwitchRow(
            title = stringResource(Res.string.settings_marketing),
            subtitle = stringResource(Res.string.settings_marketing_sub),
            checked = state.marketing,
            enabled = !state.savingMarketing,
            onCheckedChange = { onIntent(SettingsStore.Intent.ToggleMarketing(it)) },
        )
    }
}

@Composable
private fun GeneralCard(
    language: AppLanguage,
    versionText: String,
    onIntent: (SettingsStore.Intent) -> Unit,
    onLanguage: (AppLanguage) -> Unit,
) {
    val colors = TLifeTheme.colors
    TLifeCard {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = TLifeSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(TLifeSpacing.md),
        ) {
            Text(
                text = stringResource(Res.string.settings_language),
                style = TLifeTheme.typography.body,
                color = colors.text,
                modifier = Modifier.weight(1f),
            )
            SegmentedControl(
                labels = AppLanguage.entries.map { it.code.uppercase() },
                selectedIndex = AppLanguage.entries.indexOf(language),
                onSelect = { onLanguage(AppLanguage.entries[it]) },
                modifier = Modifier.width(LANGUAGE_WIDTH),
            )
        }
        RowDivider()
        NavigationRow(
            title = stringResource(Res.string.settings_cancel_account),
            onClick = { onIntent(SettingsStore.Intent.OpenCancelAccount) },
        )
        RowDivider()
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = TLifeSpacing.md),
            horizontalArrangement = Arrangement.spacedBy(TLifeSpacing.md),
        ) {
            Text(
                text = stringResource(Res.string.settings_version),
                style = TLifeTheme.typography.body,
                color = colors.text,
                modifier = Modifier.weight(1f),
            )
            Text(text = versionText, style = TLifeTheme.typography.body, color = colors.textSecondary)
        }
    }
}

@Preview
@Composable
private fun SettingsScreenPreview() {
    TLifeTheme {
        SettingsScreen(
            state =
                SettingsStore.State(
                    isLoading = false,
                    loaded = true,
                    profile = SettingsStore.ProfileUi("ส", "นายสมชาย ใจดี", "08X-XXX-5678 • somchai.j@example.com"),
                    termsVersion = "1.2",
                    termsDate = "01/12/2569",
                    biometric = SettingsStore.BiometricUi(visible = true, on = true),
                ),
            language = AppLanguage.Thai,
            versionText = "1.0.0 (Demo)",
            onIntent = {},
            onLanguage = {},
            onBack = {},
        )
    }
}
