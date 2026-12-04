package com.rubp.whattoeat.server.feature.dish.data

import com.rubp.whattoeat.server.feature.rating.domain.ResourceRatingSummary
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.transaction.annotation.Transactional
import java.util.Optional

interface DishRepository : JpaRepository<DishEntry, Long> {
    @Query(
        """
        select dish
        from DishEntry dish
        join fetch dish.stall
        where dish.id = :id
        """
    )
    override fun findById(@Param("id") id: Long): Optional<DishEntry>

    @Query(
        """
        select dish
        from DishEntry dish
        where dish.stall.id = :stallId
        order by dish.id
        """
    )
    fun findByStallId(@Param("stallId") stallId: Long): List<DishEntry>

    fun existsByStallIdAndName(stallId: Long, name: String): Boolean

    @Query(
        """
        select dish.id
        from DishEntry dish
        where dish.stall.id = :stallId and dish.name = :name
        """
    )
    fun findIdByStallIdAndName(@Param("stallId") stallId: Long, @Param("name") name: String): Long?

    @Query(
        value = """
        select name
        from dish
        where id = :id
        for update
        """,
        nativeQuery = true
    )
    fun findNameByIdForUpdate(@Param("id") id: Long): String?

    @Modifying
    @Transactional
    @Query(
        value = """
        update dish
        set name = :name
        where id = :id
        """,
        nativeQuery = true
    )
    fun updateNameById(@Param("id") id: Long, @Param("name") name: String): Int

    @Query(
        """
        select dish.id, dish.averageScore, dish.ratingCount
        from DishEntry dish
        order by dish.id
        """
    )
    fun findAllResourceRatingSummaries(): List<ResourceRatingSummary>

    @Modifying
    @Query(
        value = """
            update dish
            set average_score = :averageScore, rating_count = :ratingCount
            where id = :id
        """,
        nativeQuery = true
    )
    fun updateRatingSummaryById(
        @Param("id") id: Long,
        @Param("averageScore") averageScore: Double?,
        @Param("ratingCount") ratingCount: Long
    ): Int
}
