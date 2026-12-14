package org.tlife.electronicpolicy.feature.change.presentation.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.tlife.electronicpolicy.core.designsystem.component.CenterModal
import org.tlife.electronicpolicy.core.designsystem.component.ModalTitle
import org.tlife.electronicpolicy.core.designsystem.component.OutlinedPillButton
import org.tlife.electronicpolicy.core.designsystem.component.PillTone
import org.tlife.electronicpolicy.core.designsystem.component.TextActionButton
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeSpacing
import org.tlife.electronicpolicy.core.media.PickSource
import org.tlife.electronicpolicy.core.resources.Res
import org.tlife.electronicpolicy.core.resources.action_cancel
import org.tlife.electronicpolicy.core.resources.change_item_address_contact
import org.tlife.electronicpolicy.core.resources.change_item_address_registered
import org.tlife.electronicpolicy.core.resources.change_item_consent
import org.tlife.electronicpolicy.core.resources.change_item_email
import org.tlife.electronicpolicy.core.resources.change_item_mobile
import org.tlife.electronicpolicy.core.resources.change_item_name
import org.tlife.electronicpolicy.core.resources.change_item_refund
import org.tlife.electronicpolicy.core.resources.change_item_unknown
import org.tlife.electronicpolicy.core.resources.change_pick_camera
import org.tlife.electronicpolicy.core.resources.change_pick_file
import org.tlife.electronicpolicy.core.resources.change_pick_photos
import org.tlife.electronicpolicy.core.resources.change_pick_title
import org.tlife.electronicpolicy.core.resources.change_status_completed
import org.tlife.electronicpolicy.core.resources.change_status_in_progress
import org.tlife.electronicpolicy.feature.change.domain.model.ChangeItem
import org.tlife.electronicpolicy.feature.change.domain.model.ChangeStatus

private const val KB = 1024L
private const val MB = KB * KB
private const val TENTH = 10

/** `850 KB`, `1.4 MB`: file sizes are shown the same in every language. */
internal fun formatFileSize(bytes: Long): String =
    when {
        bytes >= MB -> "${bytes * TENTH / MB / TENTH}.${bytes * TENTH / MB % TENTH} MB"
        else -> "${(bytes + KB - 1) / KB} KB"
    }

internal fun ChangeItem.labelRes(): StringResource =
    when (this) {
        ChangeItem.Name -> Res.string.change_item_name
        ChangeItem.AddressRegistered -> Res.string.change_item_address_registered
        ChangeItem.AddressContact -> Res.string.change_item_address_contact
        ChangeItem.Mobile -> Res.string.change_item_mobile
        ChangeItem.Email -> Res.string.change_item_email
        ChangeItem.RefundAccount -> Res.string.change_item_refund
        ChangeItem.Consent -> Res.string.change_item_consent
        ChangeItem.Unknown -> Res.string.change_item_unknown
    }

internal fun ChangeStatus.labelRes(): StringResource =
    when (this) {
        ChangeStatus.InProgress -> Res.string.change_status_in_progress
        ChangeStatus.Completed -> Res.string.change_status_completed
    }

internal fun ChangeStatus.tone(): PillTone =
    when (this) {
        ChangeStatus.InProgress -> PillTone.Neutral
        ChangeStatus.Completed -> PillTone.Success
    }

/** "Where is the file from?": camera, photo library or a file (PDF). */
@Composable
internal fun PickSourceDialog(onPick: (PickSource) -> Unit, onDismiss: () -> Unit) {
    CenterModal(onDismiss = onDismiss) {
        ModalTitle(stringResource(Res.string.change_pick_title))
        Column(verticalArrangement = Arrangement.spacedBy(TLifeSpacing.sm)) {
            OutlinedPillButton(
                text = stringResource(Res.string.change_pick_camera),
                onClick = { onPick(PickSource.Camera) },
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedPillButton(
                text = stringResource(Res.string.change_pick_photos),
                onClick = { onPick(PickSource.Photos) },
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedPillButton(
                text = stringResource(Res.string.change_pick_file),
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
