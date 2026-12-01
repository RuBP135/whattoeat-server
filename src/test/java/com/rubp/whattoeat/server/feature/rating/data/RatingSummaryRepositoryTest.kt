package com.rubp.whattoeat.server.feature.rating.data

import com.rubp.whattoeat.server.feature.account.data.AccountEntry
import com.rubp.whattoeat.server.feature.account.domain.AccountStatus
import com.rubp.whattoeat.server.feature.account.domain.Role
import com.rubp.whattoeat.server.feature.dish.data.DishEntry
import com.rubp.whattoeat.server.feature.dish.data.DishRepository
import com.rubp.whattoeat.server.feature.location.data.BuildingEntry
import com.rubp.whattoeat.server.feature.location.data.CampusEntry
import com.rubp.whattoeat.server.feature.location.data.LocationEntry
import com.rubp.whattoeat.server.feature.location.domain.BuildingKind
import com.rubp.whattoeat.server.feature.rating.model.RatingSummary
import com.rubp.whattoeat.server.feature.stall.data.StallEntry
import com.rubp.whattoeat.server.feature.stall.data.StallRepository
import com.rubp.whattoeat.server.testsupport.MySqlContainerConfig
import com.rubp.whattoeat.server.testsupport.PostgresContainerConfig
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager
import org.springframework.boot.jpa.test.autoconfigure.find
import org.springframework.context.annotation.Import
import org.springframework.test.context.ActiveProfiles
import java.time.Instant

@Tag("integration")
@DataJpaTest(showSql = false)
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
abstract class RatingSummaryRepositoryTest {

    @Autowired
    private lateinit var entityManager: TestEntityManager

    @Autowired
    private lateinit var stallRatingRepository: StallRatingRepository

    @Autowired
    private lateinit var dishRatingRepository: DishRatingRepository

    @Autowired
    private lateinit var stallRepository: StallRepository

    @Autowired
    private lateinit var dishRepository: DishRepository

    @Test
    fun findChangedSummaries_shouldRoundAveragesAndSkipUnchangedSummaries() {
        val fixture = createBaseFixture()
        createRatedDish(fixture, slot = 1, scores = emptyList())
        val midpoint = createRatedDish(fixture, slot = 2, scores = listOf(4.0, 4.0, 4.5, 4.5))
        val belowMidpoint = createRatedDish(fixture, slot = 3, scores = List(26) { 4.0 } + List(25) { 4.5 })
        val decimalMidpoint = createRatedDish(fixture, slot = 4, scores = List(7) { 4.0 } + List(3) { 4.5 })

        val expected = listOf(
            ExpectedSummary(midpoint, 4.3, 4),
            ExpectedSummary(belowMidpoint, 4.2, 51),
            ExpectedSummary(decimalMidpoint, 4.2, 10)
        )
        assertAndWriteSummaries(*expected.toTypedArray())

        entityManager.clear()
        expected.forEach { (rated, score, count) ->
            val stall = checkNotNull(entityManager.find<StallEntry>(rated.stallId))
            val dish = checkNotNull(entityManager.find<DishEntry>(rated.dishId))
            assertEquals(score, stall.averageScore)
            assertEquals(count, stall.ratingCount)
            assertEquals(score, dish.averageScore)
            assertEquals(count, dish.ratingCount)
        }

        assertTrue(stallRatingRepository.findChangedSummaries(MIN_RATING_COUNT).isEmpty())
        assertTrue(dishRatingRepository.findChangedSummaries(MIN_RATING_COUNT).isEmpty())
    }

    @Test
    fun findChangedSummaries_shouldDetectScoreChangeWhenCountUnchanged() {
        val fixture = createBaseFixture()
        val rated = createRatedDish(fixture, slot = 1, scores = listOf(4.0, 4.0, 4.5))

        assertAndWriteSummaries(ExpectedSummary(rated, 4.2, 3))

        checkNotNull(entityManager.find<StallRatingEntry>(rated.stallRatingIds[0])).score = 5.0
        checkNotNull(entityManager.find<DishRatingEntry>(rated.dishRatingIds[0])).score = 5.0
        entityManager.flush()

        assertAndWriteSummaries(ExpectedSummary(rated, 4.5, 3))
        assertTrue(stallRatingRepository.findChangedSummaries(MIN_RATING_COUNT).isEmpty())
        assertTrue(dishRatingRepository.findChangedSummaries(MIN_RATING_COUNT).isEmpty())
    }

    @Test
    fun findChangedSummaries_shouldTrackCountDropsBelowThresholdAndZero() {
        val fixture = createBaseFixture()
        val rated = createRatedDish(fixture, slot = 1, scores = listOf(4.0, 4.0, 4.5, 4.5))

        assertAndWriteSummaries(ExpectedSummary(rated, 4.3, 4))

        // 清空一级缓存后再删除 StallRatingEntry，避免缓存中残留由数据库外键 ON DELETE CASCADE 级联删除的 DishRatingEntry。
        entityManager.clear()

        removeStallRatings(rated.stallRatingIds[0])
        assertAndWriteSummaries(ExpectedSummary(rated, 4.3, 3))

        removeStallRatings(rated.stallRatingIds[1])
        assertAndWriteSummaries(ExpectedSummary(rated, null, 2))

        removeStallRatings(rated.stallRatingIds[2], rated.stallRatingIds[3])
        assertAndWriteSummaries(ExpectedSummary(rated, null, 0))
        assertTrue(stallRatingRepository.findChangedSummaries(MIN_RATING_COUNT).isEmpty())
        assertTrue(dishRatingRepository.findChangedSummaries(MIN_RATING_COUNT).isEmpty())
    }

    @Test
    fun findChangedSummaries_shouldAggregateStallAndDishIndependently() {
        val fixture = createBaseFixture()
        val stall = entityManager.persist(
            StallEntry(slot = 1, name = "独立聚合档口", location = fixture.location, active = true)
        )
        val ratedDish = entityManager.persist(DishEntry(name = "已评菜品", stall = stall))
        entityManager.persist(DishEntry(name = "未评菜品", stall = stall))

        repeat(3) {
            val stallRating = entityManager.persist(
                StallRatingEntry(stall = stall, commenter = fixture.commenter, score = 4.5, createdAt = Instant.EPOCH)
            )
            entityManager.persist(DishRatingEntry(stallRating = stallRating, dish = ratedDish, score = 2.0))
        }
        entityManager.flush()

        assertEquals(
            listOf(RatingSummary(stall.id, 4.5, 3)),
            stallRatingRepository.findChangedSummaries(MIN_RATING_COUNT)
        )
        assertEquals(
            listOf(RatingSummary(ratedDish.id, 2.0, 3)),
            dishRatingRepository.findChangedSummaries(MIN_RATING_COUNT)
        )
    }

    private fun createBaseFixture(): BaseFixture {
        val campus = entityManager.persist(CampusEntry(name = "测试校区"))
        val building = entityManager.persist(
            BuildingEntry(campus = campus, name = "测试食堂", kind = BuildingKind.CANTEEN, ordinal = 1)
        )
        val location = entityManager.persist(LocationEntry(building = building, name = "一楼", ordinal = 1))
        val commenter = entityManager.persist(
            AccountEntry("reviewer", null, Role.USER, AccountStatus.ACTIVE, Instant.EPOCH)
        )
        return BaseFixture(location, commenter)
    }

    private fun createRatedDish(fixture: BaseFixture, slot: Int, scores: List<Double>): RatedDish {
        val stall = entityManager.persist(
            StallEntry(slot = slot, name = "档口 $slot", location = fixture.location, active = true)
        )
        val dish = entityManager.persist(DishEntry(name = "菜品 $slot", stall = stall))
        val stallRatingIds = mutableListOf<Long>()
        val dishRatingIds = mutableListOf<Long>()
        scores.forEach { score ->
            val stallRating = entityManager.persist(
                StallRatingEntry(stall = stall, commenter = fixture.commenter, score = score, createdAt = Instant.EPOCH)
            )
            val dishRating = entityManager.persist(
                DishRatingEntry(stallRating = stallRating, dish = dish, score = score)
            )
            stallRatingIds += stallRating.id
            dishRatingIds += dishRating.id
        }
        entityManager.flush()
        return RatedDish(stall.id, dish.id, stallRatingIds, dishRatingIds)
    }

    private fun assertAndWriteSummaries(vararg expected: ExpectedSummary) {
        val stallSummaries = stallRatingRepository.findChangedSummaries(MIN_RATING_COUNT)
        val dishSummaries = dishRatingRepository.findChangedSummaries(MIN_RATING_COUNT)

        assertEquals(
            expected.map { RatingSummary(it.ratedDish.stallId, it.averageScore, it.ratingCount) },
            stallSummaries
        )
        assertEquals(
            expected.map { RatingSummary(it.ratedDish.dishId, it.averageScore, it.ratingCount) },
            dishSummaries
        )

        stallSummaries.forEach {
            assertEquals(1, stallRepository.updateRatingSummaryById(it.resourceId, it.averageScore, it.ratingCount))
        }
        dishSummaries.forEach {
            assertEquals(1, dishRepository.updateRatingSummaryById(it.resourceId, it.averageScore, it.ratingCount))
        }
    }

    private fun removeStallRatings(vararg ids: Long) {
        ids.forEach { id ->
            val reference = entityManager.entityManager.getReference(StallRatingEntry::class.java, id)
            entityManager.remove(reference)
        }
        entityManager.flush()
    }

    private data class BaseFixture(val location: LocationEntry, val commenter: AccountEntry)

    private data class RatedDish(
        val stallId: Long,
        val dishId: Long,
        val stallRatingIds: List<Long>,
        val dishRatingIds: List<Long>
    )

    private data class ExpectedSummary(val ratedDish: RatedDish, val averageScore: Double?, val ratingCount: Long)

    private companion object {
        private const val MIN_RATING_COUNT = 3L
    }
}

@Import(MySqlContainerConfig::class)
class MySqlRatingSummaryRepositoryTest : RatingSummaryRepositoryTest()

@Import(PostgresContainerConfig::class)
class PostgresRatingSummaryRepositoryTest : RatingSummaryRepositoryTest()
