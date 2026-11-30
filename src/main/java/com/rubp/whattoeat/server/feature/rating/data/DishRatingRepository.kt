package com.rubp.whattoeat.server.feature.rating.data

import com.rubp.whattoeat.server.feature.rating.model.RatingSummary
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query

interface DishRatingRepository : JpaRepository<DishRatingEntry, Long> {
    @Query(
        """
            select dish.id, avg(rating.score), count(rating.id)
            from DishEntry dish
            left join DishRatingEntry rating on rating.dish.id = dish.id
            group by dish.id, dish.averageScore, dish.ratingCount
            having avg(rating.score) is distinct from dish.averageScore
                or count(rating.id) <> dish.ratingCount
            order by dish.id
        """
    )
    fun findChangedSummaries(): List<RatingSummary>
}
