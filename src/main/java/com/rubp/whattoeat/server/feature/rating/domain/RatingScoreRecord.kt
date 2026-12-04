package com.rubp.whattoeat.server.feature.rating.domain

data class RatingScoreRecord(
    val resourceId: Long,
    val commenterId: Long,
    val score: Double
)
