package org.tlife.electronicpolicy.feature.notification.domain.model

enum class NoticeType { Pay, Claim, Change, Security, News, Promo }

/** Where a notification leads when tapped. The screens behind most of these arrive in later stages. */
enum class NoticeTarget { PayList, ClaimHistory, ChangeHistory, News, Policies }

/** One inbox message. [at] is the ISO date-time the backend sent; formatting is the presentation layer's job. */
internal data class Notice(
    val id: Long,
    val type: NoticeType,
    val title: String,
    val body: String,
    val at: String,
    val read: Boolean,
    val target: NoticeTarget?,
    /** Banner of a promotion; null for plain messages. */
    val imageUrl: String? = null,
)
