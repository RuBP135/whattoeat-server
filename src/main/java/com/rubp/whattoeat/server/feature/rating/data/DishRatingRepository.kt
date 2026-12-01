package com.rubp.whattoeat.server.feature.rating.data

import com.rubp.whattoeat.server.feature.rating.model.RatingSummary
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param

interface DishRatingRepository : JpaRepository<DishRatingEntry, Long> {
    @Query(
        """
            select dish.id,
                case when count(rating.id) >= :minRatingCount
                    then floor(avg(rating.score) * 10 + 0.5) / 10.0 else null end,
                count(rating.id)
            from DishEntry dish
            left join DishRatingEntry rating on rating.dish.id = dish.id
            group by dish.id, dish.averageScore, dish.ratingCount
            having (case when count(rating.id) >= :minRatingCount
                then floor(avg(rating.score) * 10 + 0.5) / 10.0 else null end)
                is distinct from dish.averageScore
                or count(rating.id) <> dish.ratingCount
            order by dish.id
        """
    )
    fun findChangedSummaries(@Param("minRatingCount") minRatingCount: Long): List<RatingSummary>
}
