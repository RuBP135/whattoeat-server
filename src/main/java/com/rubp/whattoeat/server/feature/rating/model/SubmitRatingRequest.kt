package com.rubp.whattoeat.server.feature.rating.model

import com.fasterxml.jackson.annotation.JsonIgnore
import jakarta.validation.constraints.AssertTrue
import jakarta.validation.constraints.Size

class SubmitRatingRequest(
    val score: Double,
    comment: String? = null,
    val anonymous: Boolean = false,
    dishIds: List<Long> = emptyList(),
    newDishes: List<String> = emptyList()
) {

    @Size(max = 1000)
    val comment: String? = comment?.trim()?.ifEmpty { null }

    val dishIds: List<Long>

    val newDishes: List<String>

    init {
        if (dishIds.any { id: Long? -> id == null }) {
            throw IllegalArgumentException("菜品 ID 不能为空")
        }
        if (newDishes.any { name: String? -> name == null }) {
            throw IllegalArgumentException("新菜品名称不能为空")
        }
        this.dishIds = dishIds.distinct()
        this.newDishes = newDishes.map { it.trim() }.distinct()
    }

    @JsonIgnore
    @AssertTrue
    fun isScoreValid(): Boolean = score in VALID_SCORES

    @JsonIgnore
    @AssertTrue
    fun isNewDishesValid(): Boolean = newDishes.all { it.length in 1..MAX_DISH_NAME_LENGTH }

    @JsonIgnore
    @AssertTrue
    fun isDishCountValid(): Boolean = dishIds.size + newDishes.size <= MAX_DISH_COUNT

    private companion object {
        private val VALID_SCORES = setOf(0.0, 0.5, 1.0, 1.5, 2.0, 2.5, 3.0, 3.5, 4.0, 4.5, 5.0)
        private const val MAX_DISH_NAME_LENGTH = 80
        private const val MAX_DISH_COUNT = 10
    }
}
