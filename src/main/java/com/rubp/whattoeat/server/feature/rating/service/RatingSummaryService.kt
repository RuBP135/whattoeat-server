package com.rubp.whattoeat.server.feature.rating.service

import com.rubp.whattoeat.server.feature.dish.service.DishService
import com.rubp.whattoeat.server.feature.rating.data.DishRatingRepository
import com.rubp.whattoeat.server.feature.rating.data.StallRatingRepository
import com.rubp.whattoeat.server.feature.stall.service.StallService
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class RatingSummaryService(
    private val stallRatingRepository: StallRatingRepository,
    private val dishRatingRepository: DishRatingRepository,
    private val stallService: StallService,
    private val dishService: DishService
) {
    @Scheduled(fixedDelayString = "\${rating.summary-refresh-interval}")
    @Transactional
    fun refreshRatingSummaries() {
        val stallSummaries = stallRatingRepository.findChangedSummaries()
        val dishSummaries = dishRatingRepository.findChangedSummaries()
        stallService.updateStallRatingSummaries(stallSummaries)
        dishService.updateDishRatingSummaries(dishSummaries)
    }
}
