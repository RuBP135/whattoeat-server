package com.rubp.whattoeat.server.feature.rating.data

import com.rubp.whattoeat.server.feature.rating.domain.RatingScoreRecord
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param

interface DishRatingRepository : JpaRepository<DishRatingEntry, Long> {
    @Query(
        """
            select dishRating.dish.id, stallRating.commenter.id, stallRating.score
            from DishRatingEntry dishRating
            join dishRating.stallRating stallRating
            where dishRating.dish.id in :updatedDishIds
            order by stallRating.createdAt desc, stallRating.id desc
        """
    )
    fun findScoreRecords(@Param("updatedDishIds") updatedDishIds: List<Long>): List<RatingScoreRecord>

    @Query(
        """
            select dishRating.dish.id, stallRating.commenter.id, stallRating.score
            from DishRatingEntry dishRating
            join dishRating.stallRating stallRating
            order by stallRating.createdAt desc, stallRating.id desc
        """
    )
    fun findAllScoreRecords(): List<RatingScoreRecord>
}
