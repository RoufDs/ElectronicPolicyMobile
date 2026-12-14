package org.tlife.electronicpolicy.feature.notification.presentation.inbox.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.tlife.electronicpolicy.core.designsystem.component.ErrorPanel
import org.tlife.electronicpolicy.core.designsystem.component.IconTile
import org.tlife.electronicpolicy.core.designsystem.component.NetworkImage
import org.tlife.electronicpolicy.core.designsystem.component.OutlinedPillButton
import org.tlife.electronicpolicy.core.designsystem.component.PrimaryButton
import org.tlife.electronicpolicy.core.designsystem.component.ScreenMessage
import org.tlife.electronicpolicy.core.designsystem.component.Skeleton
import org.tlife.electronicpolicy.core.designsystem.component.TLifeCard
import org.tlife.electronicpolicy.core.designsystem.component.TLifeTopBar
import org.tlife.electronicpolicy.core.designsystem.icon.TLifeFilledIcons
import org.tlife.electronicpolicy.core.designsystem.icon.TLifeIcons
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeSpacing
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeTheme
import org.tlife.electronicpolicy.core.resources.Res
import org.tlife.electronicpolicy.core.resources.action_close
import org.tlife.electronicpolicy.core.resources.inbox_empty
import org.tlife.electronicpolicy.core.resources.inbox_promo_tag
import org.tlife.electronicpolicy.core.resources.inbox_read_all
import org.tlife.electronicpolicy.core.resources.inbox_title
import org.tlife.electronicpolicy.core.resources.inbox_unread
import org.tlife.electronicpolicy.core.resources.inbox_view_details
import org.tlife.electronicpolicy.feature.notification.domain.model.NoticeType
import org.tlife.electronicpolicy.feature.notification.presentation.inbox.InboxComponent
import org.tlife.electronicpolicy.feature.notification.presentation.inbox.InboxStore
import org.tlife.electronicpolicy.feature.notification.presentation.inbox.NoticeUi

/** Room under the list so the floating tab bar never covers the last row. */
private val TAB_BAR_CLEARANCE = 120.dp

@Composable
fun InboxContent(component: InboxComponent, modifier: Modifier = Modifier) {
    val state by component.state.collectAsState()
    InboxScreen(state = state, onIntent = component::onIntent, modifier = modifier)
}

@Composable
internal fun InboxScreen(
    state: InboxStore.State,
    onIntent: (InboxStore.Intent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize().background(TLifeTheme.colors.background)) {
        TLifeTopBar(
            title = stringResource(Res.string.inbox_title),
            onBack = null,
            actionLabel = if (state.hasUnread) stringResource(Res.string.inbox_read_all) else null,
            onAction = if (state.hasUnread) ({ onIntent(InboxStore.Intent.ReadAll) }) else null,
        )
        when {
            state.showSkeleton -> {
                InboxSkeleton()
            }

            state.isEmpty -> {
                ScreenMessage(message = stringResource(Res.string.inbox_empty))
            }

            else -> {
                LazyColumn(
                    contentPadding =
                        PaddingValues(
                            TLifeSpacing.lg,
                            TLifeSpacing.lg,
                            TLifeSpacing.lg,
                            TAB_BAR_CLEARANCE,
                        ),
                    verticalArrangement = Arrangement.spacedBy(TLifeSpacing.md),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    state.error?.let { error ->
                        item(key = "error") {
                            ErrorPanel(
                                message = stringResource(error.message),
                                reference = error.reference,
                                onRetry = if (error.retryable) ({ onIntent(InboxStore.Intent.Refresh) }) else null,
                            )
                        }
                    }
                    items(state.items, key = { it.id }) { item ->
                        if (item.isPromo) {
                            PromoCard(item = item, onClick = { onIntent(InboxStore.Intent.Open(item.id)) })
                        } else {
                            NoticeCard(item = item, onClick = { onIntent(InboxStore.Intent.Open(item.id)) })
                        }
                    }
                }
            }
        }
    }
    state.detail?.let { PromoSheet(item = it, onIntent = onIntent) }
}

/** V6 16b image notification: tag, clamped body, 16:10 banner, link row; an orange outline marks it unread. */
@Composable
private fun PromoCard(item: NoticeUi, onClick: () -> Unit) {
    val colors = TLifeTheme.colors
    val unreadText = stringResource(Res.string.inbox_unread)
    val shape = TLifeTheme.shapes.card
    TLifeCard(
        modifier =
            Modifier
                .clip(shape)
                .then(if (item.read) Modifier else Modifier.border(UNREAD_OUTLINE, colors.brand, shape))
                .clickable(role = Role.Button, onClick = onClick)
                .semantics { if (!item.read) stateDescription = unreadText },
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(TLifeSpacing.md)) {
            IconTile(icon = item.type.icon())
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = item.title,
                    style = if (item.read) TLifeTheme.typography.body else TLifeTheme.typography.titleSmall,
                    color = colors.text,
                )
                PromoTag()
                Text(
                    text = item.body,
                    style = TLifeTheme.typography.label,
                    color = colors.textSecondary,
                    maxLines = BODY_MAX_LINES,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        item.imageUrl?.let { url ->
            NetworkImage(
                url = url,
                contentDescription = item.title,
                shape = IMAGE_SHAPE,
                modifier = Modifier.padding(top = TLifeSpacing.md).fillMaxWidth().aspectRatio(IMAGE_RATIO),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = TLifeSpacing.md),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(Res.string.inbox_view_details) + " \u203A",
                style = TLifeTheme.typography.label,
                color = colors.primary,
                modifier =
                    Modifier
                        .background(
                            colors.peach,
                            TLifeTheme.shapes.pill,
                        ).padding(horizontal = 12.dp, vertical = 6.dp),
            )
            Text(text = item.dateText, style = TLifeTheme.typography.caption, color = colors.textMuted)
        }
    }
}

@Composable
private fun PromoTag() {
    val colors = TLifeTheme.colors
    Text(
        text = stringResource(Res.string.inbox_promo_tag),
        style = TLifeTheme.typography.caption,
        color = colors.surface,
        modifier = Modifier.background(colors.text, TAG_SHAPE).padding(horizontal = 6.dp, vertical = 1.dp),
    )
}

/**
 * Bottom sheet of a promotion: full banner, title, text, date, then "View details"
 * (only if it leads somewhere) and "Close".
 */
@Suppress("DEPRECATION") // rememberBottomSheetState is not in the pinned Material3 yet; revisit on upgrade.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PromoSheet(item: NoticeUi, onIntent: (InboxStore.Intent) -> Unit) {
    val colors = TLifeTheme.colors
    ModalBottomSheet(
        onDismissRequest = { onIntent(InboxStore.Intent.CloseDetail) },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = TLifeTheme.shapes.sheet,
        containerColor = colors.surface,
    ) {
        Column(
            modifier =
                Modifier
                    .verticalScroll(
                        rememberScrollState(),
                    ).padding(horizontal = TLifeSpacing.lg)
                    .padding(bottom = TLifeSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(TLifeSpacing.sm),
        ) {
            item.imageUrl?.let { url ->
                NetworkImage(
                    url = url,
                    contentDescription = item.title,
                    shape = IMAGE_SHAPE,
                    modifier = Modifier.fillMaxWidth().aspectRatio(IMAGE_RATIO),
                )
            }
            Text(text = item.title, style = TLifeTheme.typography.titleSmall, color = colors.text)
            Text(text = item.body, style = TLifeTheme.typography.body, color = colors.textSecondary)
            Text(text = item.dateText, style = TLifeTheme.typography.caption, color = colors.textMuted)
            if (item.hasTarget) {
                PrimaryButton(
                    text = stringResource(Res.string.inbox_view_details),
                    onClick = { onIntent(InboxStore.Intent.OpenDetailTarget) },
                    modifier = Modifier.padding(top = TLifeSpacing.md),
                )
            }
            OutlinedPillButton(
                text = stringResource(Res.string.action_close),
                onClick = { onIntent(InboxStore.Intent.CloseDetail) },
            )
        }
    }
}

@Composable
private fun NoticeCard(item: NoticeUi, onClick: () -> Unit) {
    val colors = TLifeTheme.colors
    val unreadText = stringResource(Res.string.inbox_unread)
    val shape = TLifeTheme.shapes.card
    TLifeCard(
        modifier =
            Modifier
                .clip(shape)
                .clickable(role = Role.Button, onClick = onClick)
                .semantics { if (!item.read) stateDescription = unreadText },
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(TLifeSpacing.md),
            modifier = Modifier.height(IntrinsicSize.Min),
        ) {
            if (!item.read) {
                // Left accent of an unread message (also announced through stateDescription).
                Box(Modifier.width(4.dp).fillMaxHeight().background(colors.brand, TLifeTheme.shapes.pill))
            }
            IconTile(icon = item.type.icon())
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = item.title,
                    style = if (item.read) TLifeTheme.typography.body else TLifeTheme.typography.titleSmall,
                    color = colors.text,
                )
                Text(text = item.body, style = TLifeTheme.typography.label, color = colors.textSecondary)
                Text(text = item.dateText, style = TLifeTheme.typography.caption, color = colors.textMuted)
            }
        }
    }
}

@Composable
private fun InboxSkeleton() {
    Column(
        modifier = Modifier.fillMaxWidth().padding(TLifeSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(TLifeSpacing.md),
    ) {
        repeat(SKELETON_ROWS) { Skeleton(Modifier.fillMaxWidth().height(88.dp)) }
    }
}

private fun NoticeType.icon(): ImageVector =
    when (this) {
        NoticeType.Pay -> TLifeFilledIcons.Pay
        NoticeType.Claim -> TLifeFilledIcons.Claim
        NoticeType.Change -> TLifeFilledIcons.Edit
        NoticeType.Security -> TLifeIcons.Shield
        NoticeType.News -> TLifeIcons.Globe
        NoticeType.Promo -> TLifeFilledIcons.Cart
    }

private const val SKELETON_ROWS = 3
private const val BODY_MAX_LINES = 3
private const val IMAGE_RATIO = 1.6f
private val UNREAD_OUTLINE = 1.5.dp
private val IMAGE_SHAPE = RoundedCornerShape(14.dp)
private val TAG_SHAPE = RoundedCornerShape(6.dp)

@Preview
@Composable
private fun InboxPreview() {
    TLifeTheme {
        InboxScreen(
            state =
                InboxStore.State(
                    isLoading = false,
                    items =
                        listOf(
                            NoticeUi(
                                1,
                                NoticeType.Pay,
                                "แจ้งเตือนชำระเบี้ยประกัน",
                                "ครบกำหนดชำระ 15/12/2569",
                                "30/11/2569 09:00",
                                false,
                            ),
                            NoticeUi(
                                3,
                                NoticeType.Change,
                                "คำขอเปลี่ยนแปลงข้อมูลเรียบร้อย",
                                "EN6900118 (Email)",
                                "05/10/2569 10:00",
                                true,
                            ),
                        ),
                ),
            onIntent = {},
        )
    }
}
