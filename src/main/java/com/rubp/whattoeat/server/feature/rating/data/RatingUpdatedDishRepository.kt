package com.rubp.whattoeat.server.feature.rating.data

import org.springframework.data.redis.core.StringRedisTemplate
import org.springframework.stereotype.Repository

@Repository
class RatingUpdatedDishRepository (
    redis: StringRedisTemplate
) {
    private val setOps = redis.opsForSet()

    fun add(dishId: Long) {
        setOps.add(KEY, dishId.toString())
    }

    fun addAll(dishIds: List<Long>) {
        if (dishIds.isEmpty()) return
        setOps.add(KEY, *Array(dishIds.size) { dishIds[it].toString() } )
    }

    fun findAllDishIdsAndDelete(): List<Long> {
        return setOps.pop(KEY, Long.MAX_VALUE).map { it.toLong() }
    }

    companion object {
        private const val KEY = "rating:update:dish"
    }
}