package com.rubp.whattoeat.server.feature.dish.model

data class DishResponse(
    val id: Long,
    val name: String,
    val averageScore: Double?,
    val ratingCount: Long
)
