package org.tlife.electronicpolicy.feature.consent.presentation.terms.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import org.tlife.electronicpolicy.core.designsystem.component.TLifeCard
import org.tlife.electronicpolicy.core.designsystem.component.TLifeTopBar
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeSpacing
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeTheme
import org.tlife.electronicpolicy.core.resources.Res
import org.tlife.electronicpolicy.core.resources.consent_title
import org.tlife.electronicpolicy.feature.consent.presentation.consent.ui.BlockText
import org.tlife.electronicpolicy.feature.consent.presentation.terms.TermsComponent

@Composable
fun TermsContent(component: TermsComponent, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxSize().background(TLifeTheme.colors.background)) {
        TLifeTopBar(title = stringResource(Res.string.consent_title), onBack = component::onBack)
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(TLifeSpacing.lg),
        ) {
            TLifeCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(TLifeSpacing.sm)) {
                    component.document.blocks.forEach { block -> BlockText(block) }
                }
            }
        }
    }
}
