package com.rubp.whattoeat.server.feature.rating.data

import com.rubp.whattoeat.server.feature.rating.model.RatingSummary
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query

interface StallRatingRepository : JpaRepository<StallRatingEntry, Long> {
    @Query(
        """
            select stall.id, avg(rating.score), count(rating.id)
            from StallEntry stall
            left join StallRatingEntry rating on rating.stall.id = stall.id
            group by stall.id, stall.averageScore, stall.ratingCount
            having avg(rating.score) is distinct from stall.averageScore
                or count(rating.id) <> stall.ratingCount
            order by stall.id
        """
    )
    fun findChangedSummaries(): List<RatingSummary>
}
