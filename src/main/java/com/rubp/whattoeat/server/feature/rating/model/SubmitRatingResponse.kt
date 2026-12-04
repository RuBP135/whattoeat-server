package com.rubp.whattoeat.server.feature.rating.model

import com.rubp.whattoeat.server.feature.moderation.model.ModerationResponse

data class SubmitRatingResponse(
    val published: Boolean,
    val ratingId: Long?,
    val moderation: ModerationResponse?
)
