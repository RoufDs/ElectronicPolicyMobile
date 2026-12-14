package org.tlife.electronicpolicy.feature.claim.presentation.common

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import org.tlife.electronicpolicy.core.designsystem.component.CenterModal
import org.tlife.electronicpolicy.core.designsystem.component.KeyValueRow
import org.tlife.electronicpolicy.core.designsystem.component.ModalTitle
import org.tlife.electronicpolicy.core.designsystem.component.OutlinedPillButton
import org.tlife.electronicpolicy.core.designsystem.component.TextActionButton
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeSpacing
import org.tlife.electronicpolicy.core.media.PickSource
import org.tlife.electronicpolicy.core.resources.Res
import org.tlife.electronicpolicy.core.resources.action_cancel
import org.tlife.electronicpolicy.core.resources.amount_baht
import org.tlife.electronicpolicy.core.resources.claim_files_count
import org.tlife.electronicpolicy.core.resources.claim_none
import org.tlife.electronicpolicy.core.resources.claim_pick_camera
import org.tlife.electronicpolicy.core.resources.claim_pick_file
import org.tlife.electronicpolicy.core.resources.claim_pick_photos
import org.tlife.electronicpolicy.core.resources.claim_pick_title
import org.tlife.electronicpolicy.core.resources.claim_stay_days
import org.tlife.electronicpolicy.feature.claim.presentation.wizard.RowKind
import org.tlife.electronicpolicy.feature.claim.presentation.wizard.SummaryRow

/** "Where is the file from?": camera, photo library or a file (PDF). */
@Composable
internal fun PickSourceDialog(onPick: (PickSource) -> Unit, onDismiss: () -> Unit) {
    CenterModal(onDismiss = onDismiss) {
        ModalTitle(stringResource(Res.string.claim_pick_title))
        Column(
            verticalArrangement =
                androidx.compose.foundation.layout.Arrangement
                    .spacedBy(TLifeSpacing.sm),
        ) {
            OutlinedPillButton(
                text = stringResource(Res.string.claim_pick_camera),
                onClick = { onPick(PickSource.Camera) },
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedPillButton(
                text = stringResource(Res.string.claim_pick_photos),
                onClick = { onPick(PickSource.Photos) },
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedPillButton(
                text = stringResource(Res.string.claim_pick_file),
                onClick = { onPick(PickSource.Document) },
                modifier = Modifier.fillMaxWidth(),
            )
            TextActionButton(
                text = stringResource(Res.string.action_cancel),
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** One label/value line of a claim summary; the value is built here because it depends on the language. */
@Composable
internal fun SummaryKeyValue(row: SummaryRow) {
    val value =
        when (row.kind) {
            RowKind.Text -> row.text.ifBlank { stringResource(Res.string.claim_none) }
            RowKind.Money -> stringResource(Res.string.amount_baht, row.text)
            RowKind.Days -> stringResource(Res.string.claim_stay_days, row.count)
            RowKind.Files -> stringResource(Res.string.claim_files_count, row.count)
            RowKind.Resource -> row.resource?.let { stringResource(it) }.orEmpty()
        }
    KeyValueRow(label = stringResource(row.label), value = value)
}
