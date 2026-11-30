package com.rubp.whattoeat.server.feature.rating.model

data class RatingSummary(
    val resourceId: Long,
    val averageScore: Double?,
    val ratingCount: Long
)
