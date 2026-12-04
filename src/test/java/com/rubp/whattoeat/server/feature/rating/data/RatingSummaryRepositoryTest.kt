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
import com.rubp.whattoeat.server.feature.rating.domain.RatingScoreRecord
import com.rubp.whattoeat.server.feature.rating.domain.ResourceRatingSummary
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
    fun findScoreRecords_shouldFilterAndOrderByCreatedAtDescThenIdDesc() {
        val fixture = createBaseFixture()
        val stall1 = entityManager.persist(
            StallEntry(slot = 1, name = "档口 1", location = fixture.location, active = true)
        )
        val stall2 = entityManager.persist(
            StallEntry(slot = 2, name = "档口 2", location = fixture.location, active = true)
        )
        val unratedStall = entityManager.persist(
            StallEntry(slot = 3, name = "档口 3", location = fixture.location, active = true)
        )
        val dish1 = entityManager.persist(DishEntry(name = "菜品 1", stall = stall1))
        val dish2 = entityManager.persist(DishEntry(name = "菜品 2", stall = stall2))
        val unratedDish = entityManager.persist(DishEntry(name = "菜品 3", stall = unratedStall))

        val t1 = Instant.EPOCH.plusSeconds(60)
        val t2 = Instant.EPOCH.plusSeconds(120)
        val t3 = Instant.EPOCH.plusSeconds(180)

        val r1 = entityManager.persist(
            StallRatingEntry(stall = stall2, commenter = fixture.secondaryCommenter, score = 3.0, createdAt = t3)
        )
        val r2 = entityManager.persist(
            StallRatingEntry(stall = stall1, commenter = fixture.primaryCommenter, score = 4.5, createdAt = t2)
        )
        val r3 = entityManager.persist(
            StallRatingEntry(stall = stall1, commenter = fixture.primaryCommenter, score = 2.0, createdAt = t2)
        )
        val r4 = entityManager.persist(
            StallRatingEntry(stall = stall1, commenter = fixture.secondaryCommenter, score = 5.0, createdAt = t1)
        )
        assertTrue(r1.id < r2.id && r2.id < r3.id && r3.id < r4.id)

        val d3 = entityManager.persist(DishRatingEntry(stallRating = r3, dish = dish1, score = 0.5))
        entityManager.persist(DishRatingEntry(stallRating = r4, dish = dish1, score = 1.0))
        val d2 = entityManager.persist(DishRatingEntry(stallRating = r2, dish = dish1, score = 1.5))
        entityManager.persist(DishRatingEntry(stallRating = r1, dish = dish2, score = 0.0))
        entityManager.flush()
        entityManager.clear()
        assertTrue(d3.id < d2.id)

        val commenter1Id = checkNotNull(fixture.primaryCommenter.id)
        val commenter2Id = checkNotNull(fixture.secondaryCommenter.id)

        val stall1Records = listOf(
            RatingScoreRecord(stall1.id, commenter1Id, 2.0),
            RatingScoreRecord(stall1.id, commenter1Id, 4.5),
            RatingScoreRecord(stall1.id, commenter2Id, 5.0)
        )
        val dish1Records = listOf(
            RatingScoreRecord(dish1.id, commenter1Id, 2.0),
            RatingScoreRecord(dish1.id, commenter1Id, 4.5),
            RatingScoreRecord(dish1.id, commenter2Id, 5.0)
        )

        assertEquals(
            listOf(RatingScoreRecord(stall2.id, commenter2Id, 3.0)) + stall1Records,
            stallRatingRepository.findAllScoreRecords()
        )
        assertEquals(
            listOf(RatingScoreRecord(dish2.id, commenter2Id, 3.0)) + dish1Records,
            dishRatingRepository.findAllScoreRecords()
        )
        assertEquals(
            stall1Records,
            stallRatingRepository.findScoreRecords(listOf(stall1.id, unratedStall.id))
        )
        assertEquals(
            dish1Records,
            dishRatingRepository.findScoreRecords(listOf(dish1.id, unratedDish.id))
        )
    }

    @Test
    fun findAllResourceRatingSummaries_shouldOrderByIdAscAndReflectUpdatesAndReset() {
        val fixture = createBaseFixture()
        val stall1 = entityManager.persist(
            StallEntry(slot = 2, name = "档口 1", location = fixture.location, active = true)
        )
        val stall2 = entityManager.persist(
            StallEntry(slot = 1, name = "档口 2", location = fixture.location, active = true)
        )
        val dish1 = entityManager.persist(DishEntry(name = "菜品 1", stall = stall1))
        val dish2 = entityManager.persist(DishEntry(name = "菜品 2", stall = stall2))
        entityManager.flush()
        assertTrue(stall1.id < stall2.id)
        assertTrue(dish1.id < dish2.id)

        assertEquals(1, stallRepository.updateRatingSummaryById(stall1.id, 4.3, 4))
        assertEquals(1, dishRepository.updateRatingSummaryById(dish2.id, 3.8, 3))
        entityManager.clear()

        assertEquals(
            listOf(
                ResourceRatingSummary(stall1.id, 4.3, 4),
                ResourceRatingSummary(stall2.id, null, 0)
            ),
            stallRepository.findAllResourceRatingSummaries()
        )
        assertEquals(
            listOf(
                ResourceRatingSummary(dish1.id, null, 0),
                ResourceRatingSummary(dish2.id, 3.8, 3)
            ),
            dishRepository.findAllResourceRatingSummaries()
        )

        assertEquals(1, stallRepository.updateRatingSummaryById(stall1.id, null, 0))
        assertEquals(1, dishRepository.updateRatingSummaryById(dish2.id, null, 0))
        entityManager.clear()

        assertEquals(
            listOf(
                ResourceRatingSummary(stall1.id, null, 0),
                ResourceRatingSummary(stall2.id, null, 0)
            ),
            stallRepository.findAllResourceRatingSummaries()
        )
        assertEquals(
            listOf(
                ResourceRatingSummary(dish1.id, null, 0),
                ResourceRatingSummary(dish2.id, null, 0)
            ),
            dishRepository.findAllResourceRatingSummaries()
        )
    }

    @Test
    fun removeStallRating_shouldCascadeDeleteDishRating() {
        val fixture = createBaseFixture()
        val stall = entityManager.persist(
            StallEntry(slot = 1, name = "档口 1", location = fixture.location, active = true)
        )
        val dish = entityManager.persist(DishEntry(name = "菜品 1", stall = stall))

        val t1 = Instant.EPOCH.plusSeconds(60)
        val t2 = Instant.EPOCH.plusSeconds(120)
        val r1 = entityManager.persist(
            StallRatingEntry(stall = stall, commenter = fixture.primaryCommenter, score = 4.0, createdAt = t1)
        )
        entityManager.persist(DishRatingEntry(stallRating = r1, dish = dish, score = 0.0))
        val r2 = entityManager.persist(
            StallRatingEntry(stall = stall, commenter = fixture.primaryCommenter, score = 5.0, createdAt = t2)
        )
        val dishRatingToDelete = entityManager.persist(DishRatingEntry(stallRating = r2, dish = dish, score = 0.0))
        entityManager.flush()
        // 清空一级缓存后再删除 StallRatingEntry，避免缓存中残留由数据库外键 ON DELETE CASCADE 级联删除的 DishRatingEntry。
        entityManager.clear()

        val reference = entityManager.entityManager.getReference(StallRatingEntry::class.java, r2.id)
        entityManager.remove(reference)
        entityManager.flush()

        val deletedDishRatingRows = entityManager.entityManager
            .createNativeQuery("select id from dish_rating where id = :id")
            .setParameter("id", dishRatingToDelete.id)
            .resultList
        assertTrue(deletedDishRatingRows.isEmpty())

        val commenter1Id = checkNotNull(fixture.primaryCommenter.id)
        assertEquals(
            listOf(RatingScoreRecord(stall.id, commenter1Id, 4.0)),
            stallRatingRepository.findAllScoreRecords()
        )
        assertEquals(
            listOf(RatingScoreRecord(dish.id, commenter1Id, 4.0)),
            dishRatingRepository.findAllScoreRecords()
        )
    }

    private fun createBaseFixture(): BaseFixture {
        val campus = entityManager.persist(CampusEntry(name = "测试校区"))
        val building = entityManager.persist(
            BuildingEntry(campus = campus, name = "测试食堂", kind = BuildingKind.CANTEEN, ordinal = 1)
        )
        val location = entityManager.persist(LocationEntry(building = building, name = "一楼", ordinal = 1))
        val primaryCommenter = entityManager.persist(
            AccountEntry("reviewer1", null, Role.USER, AccountStatus.ACTIVE, Instant.EPOCH)
        )
        val secondaryCommenter = entityManager.persist(
            AccountEntry("reviewer2", null, Role.USER, AccountStatus.ACTIVE, Instant.EPOCH)
        )
        return BaseFixture(location, primaryCommenter, secondaryCommenter)
    }

    private data class BaseFixture(
        val location: LocationEntry,
        val primaryCommenter: AccountEntry,
        val secondaryCommenter: AccountEntry
    )
}

@Import(MySqlContainerConfig::class)
class MySqlRatingSummaryRepositoryTest : RatingSummaryRepositoryTest()

@Import(PostgresContainerConfig::class)
class PostgresRatingSummaryRepositoryTest : RatingSummaryRepositoryTest()
