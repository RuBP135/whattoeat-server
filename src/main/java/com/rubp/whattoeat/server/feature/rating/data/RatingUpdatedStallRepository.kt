package com.rubp.whattoeat.server.feature.rating.data

import org.springframework.data.redis.core.StringRedisTemplate
import org.springframework.stereotype.Repository

@Repository
class RatingUpdatedStallRepository(
    redis: StringRedisTemplate
) {
    private val setOps = redis.opsForSet()

    fun add(stallId: Long) {
        setOps.add(KEY, stallId.toString())
    }

    fun addAll(stallIds: List<Long>) {
        if (stallIds.isEmpty()) return
        setOps.add(KEY, *Array(stallIds.size) { stallIds[it].toString() } )
    }

    fun findAllStallIdsAndDelete(): List<Long> {
        return setOps.pop(KEY, Long.MAX_VALUE).map { it.toLong() }
    }

    companion object {
        private const val KEY = "rating:update:stall"
    }
}
