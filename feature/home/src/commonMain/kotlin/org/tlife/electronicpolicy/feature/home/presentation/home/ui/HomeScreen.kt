@file:Suppress("TooManyFunctions") // one small composable per section of the page

package org.tlife.electronicpolicy.feature.home.presentation.home.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.tlife.electronicpolicy.core.common.format.DayPeriod
import org.tlife.electronicpolicy.core.designsystem.component.CountBadge
import org.tlife.electronicpolicy.core.designsystem.component.HeroHeader
import org.tlife.electronicpolicy.core.designsystem.component.IconTile
import org.tlife.electronicpolicy.core.designsystem.component.OutlinedPillButton
import org.tlife.electronicpolicy.core.designsystem.component.PillTone
import org.tlife.electronicpolicy.core.designsystem.component.PrimaryButton
import org.tlife.electronicpolicy.core.designsystem.component.ScreenMessage
import org.tlife.electronicpolicy.core.designsystem.component.SectionTitle
import org.tlife.electronicpolicy.core.designsystem.component.Skeleton
import org.tlife.electronicpolicy.core.designsystem.component.StatusPill
import org.tlife.electronicpolicy.core.designsystem.component.TLifeCard
import org.tlife.electronicpolicy.core.designsystem.icon.TLifeFilledIcons
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeSpacing
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeTheme
import org.tlife.electronicpolicy.core.resources.Res
import org.tlife.electronicpolicy.core.resources.action_retry
import org.tlife.electronicpolicy.core.resources.amount_baht
import org.tlife.electronicpolicy.core.resources.home_active_count
import org.tlife.electronicpolicy.core.resources.home_button_pay
import org.tlife.electronicpolicy.core.resources.home_button_policies
import org.tlife.electronicpolicy.core.resources.home_customer_name
import org.tlife.electronicpolicy.core.resources.home_greeting_afternoon
import org.tlife.electronicpolicy.core.resources.home_greeting_evening
import org.tlife.electronicpolicy.core.resources.home_greeting_morning
import org.tlife.electronicpolicy.core.resources.home_news
import org.tlife.electronicpolicy.core.resources.home_next_due
import org.tlife.electronicpolicy.core.resources.home_no_due
import org.tlife.electronicpolicy.core.resources.home_policy_unit
import org.tlife.electronicpolicy.core.resources.home_services
import org.tlife.electronicpolicy.core.resources.home_summary_policies
import org.tlife.electronicpolicy.core.resources.home_tag_health
import org.tlife.electronicpolicy.core.resources.home_tag_new
import org.tlife.electronicpolicy.core.resources.home_tag_tax
import org.tlife.electronicpolicy.core.resources.home_todo_docs_body
import org.tlife.electronicpolicy.core.resources.home_todo_docs_title
import org.tlife.electronicpolicy.core.resources.home_todo_due_body
import org.tlife.electronicpolicy.core.resources.home_todo_due_title
import org.tlife.electronicpolicy.core.resources.home_todo_title
import org.tlife.electronicpolicy.core.resources.logo_white
import org.tlife.electronicpolicy.core.resources.service_buy
import org.tlife.electronicpolicy.core.resources.service_certificate
import org.tlife.electronicpolicy.core.resources.service_change
import org.tlife.electronicpolicy.core.resources.service_claim
import org.tlife.electronicpolicy.core.resources.service_history
import org.tlife.electronicpolicy.core.resources.service_hospitals
import org.tlife.electronicpolicy.core.resources.service_my_policies
import org.tlife.electronicpolicy.core.resources.service_pay
import org.tlife.electronicpolicy.core.resources.tab_contact
import org.tlife.electronicpolicy.core.resources.tab_inbox
import org.tlife.electronicpolicy.core.resources.tab_settings
import org.tlife.electronicpolicy.core.resources.tab_unread_description
import org.tlife.electronicpolicy.feature.home.domain.model.PromoTag
import org.tlife.electronicpolicy.feature.home.presentation.home.HomeComponent
import org.tlife.electronicpolicy.feature.home.presentation.home.HomeContent
import org.tlife.electronicpolicy.feature.home.presentation.home.HomeService
import org.tlife.electronicpolicy.feature.home.presentation.home.HomeStore
import org.tlife.electronicpolicy.feature.home.presentation.home.NextDueUi
import org.tlife.electronicpolicy.feature.home.presentation.home.PromoUi
import org.tlife.electronicpolicy.feature.home.presentation.home.TodoKind
import org.tlife.electronicpolicy.feature.home.presentation.home.TodoUi

private const val SERVICE_COLUMNS = 4
private val SUMMARY_OVERLAP = 54.dp

/** Room under the content so the floating tab bar never covers the last row. */
private val TAB_BAR_CLEARANCE = 120.dp
private val PROMO_WIDTH = 220.dp

@Composable
fun HomeContent(component: HomeComponent, modifier: Modifier = Modifier) {
    val state by component.state.collectAsState()
    HomeScreen(state = state, onIntent = component::onIntent, modifier = modifier)
}

@Composable
internal fun HomeScreen(
    state: HomeStore.State,
    onIntent: (HomeStore.Intent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val content = state.content
    val error = state.error
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(
                    TLifeTheme.colors.background,
                ).verticalScroll(rememberScrollState()),
    ) {
        HomeHero(content = content, unread = state.unread, onIntent = onIntent)
        when {
            content != null -> {
                SummaryCard(content, onIntent, Modifier.padding(horizontal = TLifeSpacing.lg).pullUp(SUMMARY_OVERLAP))
                Column(
                    Modifier
                        .padding(
                            start = TLifeSpacing.lg,
                            end = TLifeSpacing.lg,
                            bottom = TAB_BAR_CLEARANCE,
                        ),
                ) {
                    Todos(content.todos, onIntent)
                    Services(onIntent)
                    News(state.promos, onIntent)
                }
            }

            error != null -> {
                ScreenMessage(
                    message = stringResource(error.message),
                    reference = error.reference,
                    actionLabel = if (error.retryable) stringResource(Res.string.action_retry) else null,
                    onAction = { onIntent(HomeStore.Intent.Retry) },
                    modifier = Modifier.height(ERROR_HEIGHT),
                )
            }

            else -> {
                HomeSkeleton()
            }
        }
    }
}

private val ERROR_HEIGHT = 360.dp

/** Negative bottom margin: the next block overlaps the hero's lower edge (the V6 summary card does). */
private fun Modifier.pullUp(amount: androidx.compose.ui.unit.Dp): Modifier =
    layout { measurable, constraints ->
        val placeable = measurable.measure(constraints)
        val shift = amount.roundToPx()
        layout(placeable.width, (placeable.height - shift).coerceAtLeast(0)) { placeable.placeRelative(0, -shift) }
    }

@Composable
private fun HomeHero(content: HomeContent?, unread: Int, onIntent: (HomeStore.Intent) -> Unit) {
    val colors = TLifeTheme.colors
    HeroHeader {
        Column(modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 74.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Image(
                    painter = painterResource(Res.drawable.logo_white),
                    contentDescription = null,
                    modifier = Modifier.height(38.dp),
                )
                Box(Modifier.weight(1f))
                val bellLabel =
                    if (unread > 0) {
                        stringResource(Res.string.tab_inbox) + ", " +
                            stringResource(Res.string.tab_unread_description, unread)
                    } else {
                        stringResource(Res.string.tab_inbox)
                    }
                HeroButton(
                    onClick = { onIntent(HomeStore.Intent.OpenNotifications) },
                    description = bellLabel,
                    badge =
                        if (unread > 0) {
                            { CountBadge(unread, onBrand = true, modifier = Modifier.align(Alignment.TopEnd)) }
                        } else {
                            null
                        },
                ) {
                    Icon(TLifeFilledIcons.Bell, null, tint = colors.onHero, modifier = Modifier.size(21.dp))
                }
                Box(Modifier.width(8.dp))
                HeroButton(onClick = {
                    onIntent(HomeStore.Intent.OpenSettings)
                }, description = stringResource(Res.string.tab_settings)) {
                    Text(content?.initial.orEmpty(), style = TLifeTheme.typography.title, color = colors.onHero)
                }
            }
            if (content != null) {
                Text(
                    text = stringResource(content.dayPeriod.greeting()),
                    style = TLifeTheme.typography.body,
                    color = colors.onHero,
                    modifier = Modifier.padding(top = 20.dp),
                )
                Text(
                    text = stringResource(Res.string.home_customer_name, content.displayName),
                    style = TLifeTheme.typography.headlineLarge,
                    color = colors.onHero,
                    modifier = Modifier.semantics { heading() },
                )
            } else {
                Skeleton(Modifier.padding(top = 24.dp).width(180.dp).height(28.dp), TLifeTheme.shapes.input)
            }
        }
    }
}

@Composable
private fun HeroButton(
    onClick: () -> Unit,
    description: String,
    badge: (@Composable androidx.compose.foundation.layout.BoxScope.() -> Unit)? = null,
    content: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit,
) {
    val colors = TLifeTheme.colors
    // The outer box is not clipped, so a badge can overlap the circle's edge without being cut off.
    Box(modifier = Modifier.size(TLifeSpacing.touchTarget)) {
        Box(
            modifier =
                Modifier
                    .matchParentSize()
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onClick)
                    .semantics { contentDescription = description },
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier =
                    Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(colors.onHero.copy(alpha = 0.18f))
                        .border(1.dp, colors.onHero.copy(alpha = 0.38f), CircleShape),
                contentAlignment = Alignment.Center,
                content = content,
            )
        }
        badge?.invoke(this)
    }
}

@Composable
private fun SummaryCard(content: HomeContent, onIntent: (HomeStore.Intent) -> Unit, modifier: Modifier = Modifier) {
    val colors = TLifeTheme.colors
    TLifeCard(modifier = modifier) {
        Row(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(Res.string.home_summary_policies),
                    style = TLifeTheme.typography.caption,
                    color = colors.textMuted,
                )
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(content.policyCount.toString(), style = TLifeTheme.typography.display, color = colors.text)
                    Text(
                        stringResource(Res.string.home_policy_unit),
                        style = TLifeTheme.typography.label,
                        color = colors.textMuted,
                        modifier = Modifier.padding(bottom = 4.dp),
                    )
                }
                Text(
                    text = "● " + stringResource(Res.string.home_active_count, content.activeCount),
                    style = TLifeTheme.typography.caption,
                    color = colors.success,
                )
            }
            Box(
                Modifier
                    .padding(horizontal = 14.dp)
                    .width(1.dp)
                    .height(72.dp)
                    .background(colors.line),
            )
            Column(Modifier.weight(1.1f)) {
                Text(
                    stringResource(Res.string.home_next_due),
                    style = TLifeTheme.typography.caption,
                    color = colors.textMuted,
                )
                Text(
                    text = content.nextDue?.dateText ?: stringResource(Res.string.home_no_due),
                    style = TLifeTheme.typography.headline,
                    color = colors.text,
                    modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
                )
                content.nextDue?.let {
                    Text(
                        stringResource(Res.string.amount_baht, it.amountText),
                        style = TLifeTheme.typography.label,
                        color = colors.textSecondary,
                    )
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 14.dp)) {
            PrimaryButton(
                text = stringResource(Res.string.home_button_policies),
                onClick = { onIntent(HomeStore.Intent.OpenService(HomeService.MyPolicies)) },
                modifier = Modifier.weight(1f),
                small = true,
            )
            if (content.nextDue != null) {
                OutlinedPillButton(
                    text = stringResource(Res.string.home_button_pay),
                    onClick = { onIntent(HomeStore.Intent.OpenPay) },
                    small = true,
                    modifier = Modifier.width(120.dp),
                )
            }
        }
    }
}

@Composable
private fun Todos(todos: List<TodoUi>, onIntent: (HomeStore.Intent) -> Unit) {
    if (todos.isEmpty()) return
    SectionTitle(stringResource(Res.string.home_todo_title), count = todos.size)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        todos.forEach { todo ->
            val title: String
            val body: String
            val icon: ImageVector
            when (todo.kind) {
                TodoKind.DuePremium -> {
                    title = stringResource(Res.string.home_todo_due_title, todo.dateText)
                    body =
                        stringResource(
                            Res.string.home_todo_due_body,
                            todo.policyNumber,
                            todo.amountText,
                        )
                    icon = TLifeFilledIcons.Pay
                }

                TodoKind.ClaimDocuments -> {
                    title = stringResource(Res.string.home_todo_docs_title)
                    body = stringResource(Res.string.home_todo_docs_body, todo.claimNo)
                    icon = TLifeFilledIcons.Document
                }
            }
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clip(TLifeTheme.shapes.policyCard)
                        .background(TLifeTheme.colors.surface)
                        .clickable(role = Role.Button) { onIntent(HomeStore.Intent.OpenTodo(todo.kind)) }
                        .heightIn(min = TLifeSpacing.touchTarget)
                        .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                IconTile(icon = icon, size = 40, shape = CircleShape)
                Column(Modifier.weight(1f)) {
                    Text(title, style = TLifeTheme.typography.label, color = TLifeTheme.colors.text)
                    Text(body, style = TLifeTheme.typography.caption, color = TLifeTheme.colors.textMuted)
                }
                Icon(
                    TLifeFilledIcons.ChevronRight,
                    null,
                    tint = TLifeTheme.colors.textMuted,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun Services(onIntent: (HomeStore.Intent) -> Unit) {
    SectionTitle(stringResource(Res.string.home_services))
    TLifeCard {
        HomeService.entries.chunked(SERVICE_COLUMNS).forEachIndexed { index, row ->
            Row(modifier = Modifier.fillMaxWidth().padding(top = if (index == 0) 0.dp else 12.dp)) {
                row.forEach { service ->
                    ServiceTile(
                        service,
                        onClick = { onIntent(HomeStore.Intent.OpenService(service)) },
                        modifier = Modifier.weight(1f),
                    )
                }
                repeat(SERVICE_COLUMNS - row.size) { Box(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun ServiceTile(service: HomeService, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier =
            modifier
                .clip(
                    TLifeTheme.shapes.input,
                ).clickable(role = Role.Button, onClick = onClick)
                .heightIn(min = TLifeSpacing.touchTarget),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        IconTile(icon = service.icon(), size = 52, shape = TLifeTheme.shapes.policyCard, iconSize = 26)
        Text(
            text = stringResource(service.label()),
            style = TLifeTheme.typography.caption,
            color = TLifeTheme.colors.text,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun News(promos: List<PromoUi>, onIntent: (HomeStore.Intent) -> Unit) {
    if (promos.isEmpty()) return
    SectionTitle(stringResource(Res.string.home_news))
    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        itemsIndexed(promos, key = { _, promo -> promo.id }) { index, promo ->
            PromoCard(promo, index, onClick = { onIntent(HomeStore.Intent.OpenPromo) })
        }
    }
}

@Composable
private fun PromoCard(promo: PromoUi, index: Int, onClick: () -> Unit) {
    val colors = TLifeTheme.colors
    val (background, tint) =
        when (index % 3) {
            0 -> Brush.linearGradient(listOf(colors.gradStart, colors.gradMid, colors.gradEnd)) to colors.onHero
            1 -> Brush.linearGradient(listOf(colors.text, colors.text)) to colors.brand
            else -> Brush.linearGradient(listOf(colors.peach, colors.peach)) to colors.brandText
        }
    Column(
        modifier =
            Modifier
                .width(PROMO_WIDTH)
                .clip(TLifeTheme.shapes.policyCard)
                .background(colors.surface)
                .clickable(role = Role.Button, onClick = onClick)
                .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(92.dp)
                    .clip(TLifeTheme.shapes.input)
                    .background(background),
            contentAlignment = Alignment.Center,
        ) {
            Icon(promo.tag.icon(), null, tint = tint, modifier = Modifier.size(34.dp))
        }
        StatusPill(stringResource(promo.tag.label()), PillTone.Brand)
        Text(promo.text, style = TLifeTheme.typography.label, color = colors.text)
    }
}

@Composable
private fun HomeSkeleton() {
    Column(
        modifier = Modifier.padding(TLifeSpacing.lg).pullUp(SUMMARY_OVERLAP),
        verticalArrangement = Arrangement.spacedBy(TLifeSpacing.lg),
    ) {
        Skeleton(Modifier.fillMaxWidth().height(150.dp))
        Skeleton(Modifier.fillMaxWidth().height(72.dp))
        Skeleton(Modifier.fillMaxWidth().height(180.dp))
    }
}

private fun DayPeriod.greeting(): StringResource =
    when (this) {
        DayPeriod.Morning -> Res.string.home_greeting_morning
        DayPeriod.Afternoon -> Res.string.home_greeting_afternoon
        DayPeriod.Evening -> Res.string.home_greeting_evening
    }

private fun HomeService.icon(): ImageVector =
    when (this) {
        HomeService.MyPolicies -> TLifeFilledIcons.Policy
        HomeService.Claim -> TLifeFilledIcons.Claim
        HomeService.Pay -> TLifeFilledIcons.Pay
        HomeService.Change -> TLifeFilledIcons.Edit
        HomeService.History -> TLifeFilledIcons.History
        HomeService.Certificate -> TLifeFilledIcons.Certificate
        HomeService.Hospitals -> TLifeFilledIcons.Hospital
        HomeService.Buy -> TLifeFilledIcons.Cart
        HomeService.Contact -> TLifeFilledIcons.Phone
        HomeService.Settings -> TLifeFilledIcons.Gear
    }

private fun HomeService.label(): StringResource =
    when (this) {
        HomeService.MyPolicies -> Res.string.service_my_policies
        HomeService.Claim -> Res.string.service_claim
        HomeService.Pay -> Res.string.service_pay
        HomeService.Change -> Res.string.service_change
        HomeService.History -> Res.string.service_history
        HomeService.Certificate -> Res.string.service_certificate
        HomeService.Hospitals -> Res.string.service_hospitals
        HomeService.Buy -> Res.string.service_buy
        HomeService.Contact -> Res.string.tab_contact
        HomeService.Settings -> Res.string.tab_settings
    }

private fun PromoTag.icon(): ImageVector =
    when (this) {
        PromoTag.Health -> TLifeFilledIcons.Hospital
        PromoTag.Tax -> TLifeFilledIcons.Money
        PromoTag.New -> TLifeFilledIcons.Certificate
    }

private fun PromoTag.label(): StringResource =
    when (this) {
        PromoTag.Health -> Res.string.home_tag_health
        PromoTag.Tax -> Res.string.home_tag_tax
        PromoTag.New -> Res.string.home_tag_new
    }

@Preview
@Composable
private fun HomePreview() {
    TLifeTheme {
        HomeScreen(
            state =
                HomeStore.State(
                    isLoading = false,
                    unread = 2,
                    content =
                        HomeContent(
                            dayPeriod = DayPeriod.Morning,
                            displayName = "สมชาย ใจดี",
                            initial = "ส",
                            policyCount = 5,
                            activeCount = 4,
                            nextDue = NextDueUi("15/12/2569", "25,800.00"),
                            todos =
                                listOf(
                                    TodoUi(TodoKind.DuePremium, "15/12/2569", "5100012345", "25,800.00"),
                                    TodoUi(TodoKind.ClaimDocuments, claimNo = "CL6990012"),
                                ),
                        ),
                    promos = listOf(PromoUi("n1", "ตรวจสุขภาพประจำปี", PromoTag.Health)),
                ),
            onIntent = {},
        )
    }
}
