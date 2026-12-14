package org.tlife.electronicpolicy.feature.notification.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
internal data class NoticeListDto(val items: List<NoticeDto> = emptyList())

/** Proposed shape, pending API Core (#5 push inbox). Values that may be missing have defaults. */
@Serializable
internal data class NoticeDto(
    val id: Long,
    val type: String = "",
    val title: String = "",
    val body: String = "",
    val at: String = "",
    val read: Boolean = false,
    /** Screen the message leads to: payList, claimHistory, changeHistory, policies, news. */
    val go: String? = null,
    /** Banner image URL of a promotion (type "promo"). */
    val imageUrl: String? = null,
)
