package com.rubp.whattoeat.server.feature.rating.domain

import kotlin.math.floor

private fun List<RatingScoreRecord>.decayedAverageScore(base: Double): Double {
    var sum = 0.0
    var weight = 1.0
    var weightSum = 0.0
    for ((_, _, score) in this) {
        sum += score * weight
        weightSum += weight
        weight *= base
    }
    return sum / weightSum
}

fun List<RatingScoreRecord>.toRatingSummaryMap(
    minRatingCount: Long,
    base: Double
): Map<Long, RatingSummary> {
    return groupBy { it.resourceId }
        .mapValues { (_, ratings) ->
            val ratingCount = ratings.size.toLong()
            val commenterMap = ratings.groupBy { it.commenterId }
            val commenterCount = commenterMap.size.toLong()

            val averageScore = ( if (commenterCount >= minRatingCount)
                commenterMap.values.sumOf { it.decayedAverageScore(base) } / commenterCount else null)
                ?.let { floor(10 * it + 0.5) / 10.0 }

            RatingSummary(averageScore, ratingCount)
        }
}

fun Map<Long, RatingSummary>.diffFromSummaries(
    currentSummaries: List<ResourceRatingSummary>
): Map<Long, RatingSummary> {
    val emptySummary = RatingSummary(averageScore = null, ratingCount = 0)
    return buildMap {
        for ((resourceId, averageScore, ratingCount) in currentSummaries) {
            val target = this@diffFromSummaries[resourceId] ?: emptySummary
            if (target.averageScore != averageScore || target.ratingCount != ratingCount) {
                put(resourceId, target)
            }
        }
    }
}

fun Map<Long, RatingSummary>.diffFromIds(
    updatedIds: List<Long>
): Map<Long, RatingSummary> {
    return buildMap {
        for (id in updatedIds) {
            val summary = this@diffFromIds[id] ?: RatingSummary(null, 0L)
            put(id, summary)
        }
    }
}
