package org.tlife.electronicpolicy.feature.notification.presentation.inbox.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.tlife.electronicpolicy.core.designsystem.component.ErrorPanel
import org.tlife.electronicpolicy.core.designsystem.component.IconTile
import org.tlife.electronicpolicy.core.designsystem.component.ScreenMessage
import org.tlife.electronicpolicy.core.designsystem.component.Skeleton
import org.tlife.electronicpolicy.core.designsystem.component.TLifeCard
import org.tlife.electronicpolicy.core.designsystem.component.TLifeTopBar
import org.tlife.electronicpolicy.core.designsystem.icon.TLifeFilledIcons
import org.tlife.electronicpolicy.core.designsystem.icon.TLifeIcons
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeSpacing
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeTheme
import org.tlife.electronicpolicy.core.resources.Res
import org.tlife.electronicpolicy.core.resources.inbox_empty
import org.tlife.electronicpolicy.core.resources.inbox_read_all
import org.tlife.electronicpolicy.core.resources.inbox_title
import org.tlife.electronicpolicy.core.resources.inbox_unread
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
                        NoticeCard(item = item, onClick = { onIntent(InboxStore.Intent.Open(item.id)) })
                    }
                }
            }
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
    }

private const val SKELETON_ROWS = 3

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
