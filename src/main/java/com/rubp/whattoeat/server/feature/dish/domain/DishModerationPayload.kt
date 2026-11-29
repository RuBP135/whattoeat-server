package com.rubp.whattoeat.server.feature.dish.domain

import com.rubp.whattoeat.server.feature.moderation.domain.ModerationPayload

data class DishModerationPayload(
    val name: String,
    val stallId: Long
) : ModerationPayload