package org.tlife.electronicpolicy.core.designsystem.preview

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.tlife.electronicpolicy.core.designsystem.component.CheckboxRow
import org.tlife.electronicpolicy.core.designsystem.component.ErrorPanel
import org.tlife.electronicpolicy.core.designsystem.component.IconTile
import org.tlife.electronicpolicy.core.designsystem.component.InfoBanner
import org.tlife.electronicpolicy.core.designsystem.component.NumericKeypad
import org.tlife.electronicpolicy.core.designsystem.component.OtpCodeField
import org.tlife.electronicpolicy.core.designsystem.component.PinDots
import org.tlife.electronicpolicy.core.designsystem.component.PrimaryButton
import org.tlife.electronicpolicy.core.designsystem.component.StepProgress
import org.tlife.electronicpolicy.core.designsystem.component.SuccessBadge
import org.tlife.electronicpolicy.core.designsystem.component.TLifeTopBar
import org.tlife.electronicpolicy.core.designsystem.icon.TLifeIcons
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeTheme

// Preview-only sample text (never shipped as UI copy).
private const val SAMPLE = "Sample"

@Composable
private fun Gallery(dark: Boolean) {
    TLifeTheme(darkTheme = dark) {
        Column(
            modifier =
                Modifier
                    .background(TLifeTheme.colors.background)
                    .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TLifeTopBar(title = SAMPLE, onBack = {}, actionLabel = SAMPLE, onAction = {})
            StepProgress(current = 2, total = 4)
            InfoBanner(text = SAMPLE)
            CheckboxRow(checked = true, onCheckedChange = {}, text = SAMPLE)
            OtpCodeField(value = "4829", onValueChange = {})
            PinDots(filled = 3, total = 6)
            ErrorPanel(message = SAMPLE, reference = "c3623b7c")
            PrimaryButton(text = SAMPLE, onClick = {})
            NumericKeypad(onDigit = {}, onDelete = {}, onFace = {})
            SuccessBadge(text = SAMPLE)
            IconTile(icon = TLifeIcons.FaceScanThin, size = 120, shape = TLifeTheme.shapes.heroTile, iconSize = 64)
        }
    }
}

@Preview
@Composable
private fun ComponentsLightPreview() = Gallery(dark = false)

@Preview
@Composable
private fun ComponentsDarkPreview() = Gallery(dark = true)
