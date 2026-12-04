package com.rubp.whattoeat.server.feature.rating.domain

import com.rubp.whattoeat.server.feature.moderation.domain.ModerationPayload

data class RatingModerationPayload(
    val stallId: Long,
    val score: Double,
    val comment: String?,
    val anonymous: Boolean,
    val dishIds: List<Long>,
    val newDishes: List<String>
) : ModerationPayload
