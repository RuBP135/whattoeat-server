package com.rubp.whattoeat.server.feature.rating.service

import com.rubp.whattoeat.server.feature.dish.service.DishService
import com.rubp.whattoeat.server.feature.rating.data.DishRatingRepository
import com.rubp.whattoeat.server.feature.rating.data.RatingUpdatedDishRepository
import com.rubp.whattoeat.server.feature.rating.data.RatingUpdatedStallRepository
import com.rubp.whattoeat.server.feature.rating.data.StallRatingRepository
import com.rubp.whattoeat.server.feature.rating.domain.RatingSummary
import com.rubp.whattoeat.server.feature.rating.domain.diffFromIds
import com.rubp.whattoeat.server.feature.rating.domain.diffFromSummaries
import com.rubp.whattoeat.server.feature.rating.domain.toRatingSummaryMap
import com.rubp.whattoeat.server.feature.stall.service.StallService
import org.springframework.beans.factory.annotation.Value
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.transaction.support.TransactionTemplate

@Service
class RatingSummaryService(
    private val stallRatingRepository: StallRatingRepository,
    private val dishRatingRepository: DishRatingRepository,
    private val ratingUpdatedStallRepository: RatingUpdatedStallRepository,
    private val ratingUpdatedDishRepository: RatingUpdatedDishRepository,
    private val stallService: StallService,
    private val dishService: DishService,
    private val transactionTemplate: TransactionTemplate,
    @param:Value($$"${rating.summary.stall-min-count}") private val stallMinCount: Long,
    @param:Value($$"${rating.summary.dish-min-count}") private val dishMinCount: Long,
    @param:Value($$"${rating.summary.exponential-decay-base}") private val decayBase: Double
) {
    init {
        require(stallMinCount >= 0 && dishMinCount >= 0) {
            "StallMinCount and dishMinCount must be non-negative"
        }
        require(decayBase > 0.0 && decayBase <= 1.0) {
            "Exponential decay base should be in (0.0, 1.0]"
        }
    }

    @Scheduled(fixedDelayString = $$"${rating.summary.refresh-interval}")
    fun refreshRatingSummaries() {
        var updatedStallIds = emptyList<Long>()
        var updatedDishIds = emptyList<Long>()

        try {
            updatedStallIds = ratingUpdatedStallRepository.findAllStallIdsAndDelete()
            updatedDishIds = ratingUpdatedDishRepository.findAllDishIdsAndDelete()

            if (updatedStallIds.isEmpty() && updatedDishIds.isEmpty()) return

            transactionTemplate.executeWithoutResult {
                if (updatedStallIds.isNotEmpty()) {
                    val stallSummaryMap = updatedStallIds.chunkedToSummaryMap {
                        stallRatingRepository.findScoreRecords(it)
                            .toRatingSummaryMap(stallMinCount, decayBase)
                    }.diffFromIds(updatedStallIds)
                    stallService.updateStallRatingSummaries(stallSummaryMap)
                }

                if (updatedDishIds.isNotEmpty()) {
                    val dishSummaryMap = updatedDishIds.chunkedToSummaryMap {
                        dishRatingRepository.findScoreRecords(it)
                            .toRatingSummaryMap(dishMinCount, decayBase)
                    }.diffFromIds(updatedDishIds)
                    dishService.updateDishRatingSummaries(dishSummaryMap)
                }
            }
        } catch (exception: Exception) {
            runCatching { ratingUpdatedStallRepository.addAll(updatedStallIds) }
                .onFailure { exception.addSuppressed(it) }
            runCatching { ratingUpdatedDishRepository.addAll(updatedDishIds) }
                .onFailure { exception.addSuppressed(it) }
            throw exception
        }
    }

    @Scheduled(cron = $$"${rating.summary.full-refresh-cron}", zone = $$"${app.time-zone}")
    @Transactional
    fun refreshAllRatingSummaries() {
        val currentStallSummaries = stallService.listStallRatingSummaries()
        val stallSummaryMap = stallRatingRepository.findAllScoreRecords()
            .toRatingSummaryMap(stallMinCount, decayBase)
            .diffFromSummaries(currentStallSummaries)
        stallService.updateStallRatingSummaries(stallSummaryMap)

        val currentDishSummaries = dishService.listDishRatingSummaries()
        val dishSummaryMap = dishRatingRepository.findAllScoreRecords()
            .toRatingSummaryMap(dishMinCount, decayBase)
            .diffFromSummaries(currentDishSummaries)
        dishService.updateDishRatingSummaries(dishSummaryMap)
    }

    private fun List<Long>.chunkedToSummaryMap(
        action: (List<Long>) -> Map<Long, RatingSummary>
    ): Map<Long, RatingSummary> { // 以泥电的数据量大小，基本无可能超出一个块，不过留个兜底，也提升下通用性
        return buildMap {
            this@chunkedToSummaryMap.chunked(CHUNK_SIZE).forEach {
                putAll(action(it))
            }
        }
    }

    companion object {
        private const val CHUNK_SIZE = 500
    }
}
