package org.tlife.electronicpolicy.feature.policy.presentation.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.tlife.electronicpolicy.core.designsystem.component.PillTone
import org.tlife.electronicpolicy.core.designsystem.component.StatusPill
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeTheme
import org.tlife.electronicpolicy.core.resources.Res
import org.tlife.electronicpolicy.core.resources.amount_baht
import org.tlife.electronicpolicy.core.resources.card_certificate_suffix
import org.tlife.electronicpolicy.core.resources.card_description
import org.tlife.electronicpolicy.core.resources.card_holder_suffix
import org.tlife.electronicpolicy.core.resources.card_medical_limit
import org.tlife.electronicpolicy.core.resources.card_period
import org.tlife.electronicpolicy.core.resources.card_policy_no
import org.tlife.electronicpolicy.core.resources.card_status_active
import org.tlife.electronicpolicy.core.resources.card_status_ended
import org.tlife.electronicpolicy.core.resources.card_sum_assured
import org.tlife.electronicpolicy.core.resources.logo_color
import org.tlife.electronicpolicy.feature.policy.presentation.PolicyCardUi

private const val DECOR_RADIUS = 0.42f
private const val RAIL_WIDTH = 9
private const val ENDED_LOGO_ALPHA = 0.55f

/**
 * V6 policy card: a left orange rail (grey when the policy has ended), the T Life logo, status, plan and number.
 * A card that is in force is tappable when [onClick] is given; an ended one is only ever drawn grey.
 */
@Suppress("CyclomaticComplexMethod") // layout branches of one card, kept together to read like the design
@Composable
internal fun PolicyCardView(
    card: PolicyCardUi,
    modifier: Modifier = Modifier,
    large: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val colors = TLifeTheme.colors
    val shape = TLifeTheme.shapes.policyCard
    val ended = !card.inForce
    val status = stringResource(if (ended) Res.string.card_status_ended else Res.string.card_status_active)
    val description = stringResource(Res.string.card_description, card.plan, card.number, status)
    val surface = if (ended) colors.cardEnded else colors.surface
    val decor = if (ended) colors.cardEndedDecor else colors.soft
    val text = if (ended) colors.textMuted else colors.text
    val secondary = if (ended) colors.textMuted else colors.textSecondary
    val railBrush =
        if (ended) {
            Brush.verticalGradient(listOf(colors.cardEndedRail, colors.cardEndedRail))
        } else {
            Brush.verticalGradient(listOf(colors.heroStart, colors.heroMid, colors.heroEnd))
        }

    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(shape)
                .background(surface)
                .border(1.dp, colors.line, shape)
                .drawBehind {
                    drawCircle(
                        decor,
                        radius = size.width * DECOR_RADIUS,
                        center =
                            Offset(
                                size.width * 0.95f,
                                size.height * 1.05f,
                            ),
                    )
                    drawRect(railBrush, size = Size(RAIL_WIDTH.dp.toPx(), size.height))
                }.let { base ->
                    if (onClick != null) {
                        base
                            .clickable(role = Role.Button, onClick = onClick)
                            .semantics(mergeDescendants = true) { contentDescription = description }
                    } else {
                        base
                    }
                },
    ) {
        Column(
            modifier =
                Modifier
                    .heightIn(min = if (large) 220.dp else 196.dp)
                    .padding(start = 26.dp, top = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Image(
                        painter = painterResource(Res.drawable.logo_color),
                        contentDescription = null,
                        modifier =
                            Modifier
                                .height(
                                    if (large) 34.dp else 26.dp,
                                ).alpha(if (ended) ENDED_LOGO_ALPHA else 1f),
                    )
                    StatusPill(status, if (ended) PillTone.Neutral else PillTone.Brand)
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    card.typeName,
                    style = TLifeTheme.typography.caption,
                    color = if (ended) colors.textMuted else colors.brandText,
                )
                Text(
                    card.plan,
                    style = if (large) TLifeTheme.typography.headline else TLifeTheme.typography.title,
                    color = text,
                )
                Text(
                    text =
                        stringResource(Res.string.card_policy_no, card.number) +
                            card.certificate?.let { stringResource(Res.string.card_certificate_suffix, it) }.orEmpty(),
                    style = TLifeTheme.typography.label,
                    color = secondary,
                )
                Text(
                    text =
                        card.insuredName +
                            card.holder?.let { stringResource(Res.string.card_holder_suffix, it) }.orEmpty(),
                    style = TLifeTheme.typography.label,
                    color = secondary,
                )
                if (card.coverages.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(top = 4.dp)) {
                        card.coverages.forEach { CoverageChip(it, ended) }
                    }
                }
            }
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            ) {
                Meta(
                    stringResource(Res.string.card_sum_assured),
                    stringResource(Res.string.amount_baht, card.sumAssuredText),
                    text,
                )
                card.medicalLimit?.let {
                    Meta(stringResource(Res.string.card_medical_limit), it, text, Modifier.weight(1f, fill = false))
                }
                Meta(stringResource(Res.string.card_period), card.periodText, text, alignEnd = true)
            }
        }
    }
}

@Composable
private fun CoverageChip(label: String, ended: Boolean) {
    val colors = TLifeTheme.colors
    val tone = if (ended) colors.textMuted else colors.brandText
    Text(
        text = label,
        style = TLifeTheme.typography.caption,
        color = tone,
        modifier = Modifier.border(1.dp, tone.copy(alpha = 0.5f), RoundedCornerShape(10.dp)).padding(horizontal = 7.dp),
    )
}

@Composable
private fun Meta(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
    alignEnd: Boolean = false,
) {
    Column(
        modifier = modifier.padding(horizontal = 2.dp),
        horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start,
    ) {
        Text(label, style = TLifeTheme.typography.caption, color = TLifeTheme.colors.textMuted)
        Text(
            value,
            style = TLifeTheme.typography.label,
            color = valueColor,
            textAlign = if (alignEnd) TextAlign.End else TextAlign.Start,
        )
    }
}
