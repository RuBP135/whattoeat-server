package com.rubp.whattoeat.server.feature.rating.domain

data class ResourceRatingSummary(
    val resourceId: Long,
    val averageScore: Double?,
    val ratingCount: Long
)
