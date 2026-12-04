package com.rubp.whattoeat.server.feature.dish.service

import com.rubp.whattoeat.server.feature.dish.data.DishRepository
import com.rubp.whattoeat.server.feature.dish.domain.DishModerationPayload
import com.rubp.whattoeat.server.feature.dish.exception.DishAlreadyExistsException
import com.rubp.whattoeat.server.feature.dish.exception.DishNotFoundException
import com.rubp.whattoeat.server.feature.dish.model.DishRequest
import com.rubp.whattoeat.server.feature.dish.model.DishResponse
import com.rubp.whattoeat.server.feature.moderation.domain.ModerationOperation
import com.rubp.whattoeat.server.feature.moderation.domain.ModerationResourceType
import com.rubp.whattoeat.server.feature.moderation.model.ModerationResponse
import com.rubp.whattoeat.server.feature.moderation.service.ModerationService
import com.rubp.whattoeat.server.feature.rating.domain.RatingSummary
import com.rubp.whattoeat.server.feature.rating.domain.ResourceRatingSummary
import com.rubp.whattoeat.server.feature.stall.exception.StallNotFoundException
import com.rubp.whattoeat.server.feature.stall.service.StallService
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Propagation
import org.springframework.transaction.annotation.Transactional

@Service
class DishService(
    private val dishRepository: DishRepository,
    private val stallService: StallService,
    private val moderationService: ModerationService
) {
    fun listDishes(stallId: Long): List<DishResponse> {
        stallService.requireActiveStall(stallId)
        return dishRepository.findByStallId(stallId).map { dish ->
            DishResponse(dish.id, dish.name, dish.averageScore, dish.ratingCount)
        }
    }

    fun listDishRatingSummaries(): List<ResourceRatingSummary> {
        return dishRepository.findAllResourceRatingSummaries()
    }

    @Transactional(propagation = Propagation.MANDATORY)
    fun updateDishRatingSummaries(summaryMap: Map<Long, RatingSummary>) {
        summaryMap.forEach { (dishId, summary) ->
            dishRepository.updateRatingSummaryById(dishId, summary.averageScore, summary.ratingCount)
        }
    }

    @Transactional
    fun submitDish(
        submitterId: Long,
        stallId: Long,
        request: DishRequest
    ): ModerationResponse {
        stallService.requireActiveStall(stallId)
        if (dishRepository.existsByStallIdAndName(stallId, request.name)) throw DishAlreadyExistsException()

        val payload = DishModerationPayload(request.name, stallId)
        return moderationService.submitModeration(
            submitterId = submitterId,
            operation = ModerationOperation.CREATE,
            resourceType = ModerationResourceType.DISH,
            payload = payload
        )
    }

    @Transactional
    fun submitDishRename(
        submitterId: Long,
        dishId: Long,
        request: DishRequest
    ): ModerationResponse {
        val dish = dishRepository.findById(dishId).orElseThrow { DishNotFoundException() }
        if (!dish.stall.active) throw StallNotFoundException()
        if (dish.name == request.name) throw DishAlreadyExistsException()

        val existingId = dishRepository.findIdByStallIdAndName(dish.stall.id, request.name)
        if (existingId != null && existingId != dishId) throw DishAlreadyExistsException()

        return moderationService.submitModeration(
            submitterId = submitterId,
            operation = ModerationOperation.UPDATE,
            resourceType = ModerationResourceType.DISH,
            payload = DishModerationPayload(name = request.name, stallId = dish.stall.id),
            resourceId = dishId
        )
    }
}
