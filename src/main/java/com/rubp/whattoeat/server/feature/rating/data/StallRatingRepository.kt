package com.rubp.whattoeat.server.feature.rating.data

import com.rubp.whattoeat.server.feature.rating.model.RatingSummary
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param

interface StallRatingRepository : JpaRepository<StallRatingEntry, Long> {
    @Query(
        """
            select stall.id,
                case when count(rating.id) >= :minRatingCount
                    then floor(avg(rating.score) * 10 + 0.5) / 10.0 else null end,
                count(rating.id)
            from StallEntry stall
            left join StallRatingEntry rating on rating.stall.id = stall.id
            group by stall.id, stall.averageScore, stall.ratingCount
            having (case when count(rating.id) >= :minRatingCount
                then floor(avg(rating.score) * 10 + 0.5) / 10.0 else null end)
                is distinct from stall.averageScore
                or count(rating.id) <> stall.ratingCount
            order by stall.id
        """
    )
    fun findChangedSummaries(@Param("minRatingCount") minRatingCount: Long): List<RatingSummary>
}
