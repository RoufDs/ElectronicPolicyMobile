package org.tlife.electronicpolicy.feature.notification.data.mapper

import org.tlife.electronicpolicy.feature.notification.data.remote.dto.NoticeDto
import org.tlife.electronicpolicy.feature.notification.domain.model.Notice
import org.tlife.electronicpolicy.feature.notification.domain.model.NoticeTarget
import org.tlife.electronicpolicy.feature.notification.domain.model.NoticeType

internal fun NoticeDto.toDomain(): Notice =
    Notice(
        id = id,
        type = type.toNoticeType(),
        title = title,
        body = body,
        at = at,
        read = read,
        target = go?.toNoticeTarget(),
        imageUrl = imageUrl?.takeIf { it.isNotBlank() },
    )

// Unknown values from a newer backend fall back instead of failing the whole inbox.
internal fun String.toNoticeType(): NoticeType =
    when (lowercase()) {
        "pay" -> NoticeType.Pay
        "claim" -> NoticeType.Claim
        "change" -> NoticeType.Change
        "security" -> NoticeType.Security
        "promo" -> NoticeType.Promo
        else -> NoticeType.News
    }

internal fun String.toNoticeTarget(): NoticeTarget? =
    when (lowercase()) {
        "paylist" -> NoticeTarget.PayList
        "claimhistory" -> NoticeTarget.ClaimHistory
        "changehistory" -> NoticeTarget.ChangeHistory
        "news" -> NoticeTarget.News
        "policies" -> NoticeTarget.Policies
        else -> null
    }
