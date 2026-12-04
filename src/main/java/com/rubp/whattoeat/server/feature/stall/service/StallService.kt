package com.rubp.whattoeat.server.feature.stall.service

import com.rubp.whattoeat.server.feature.location.data.LocationEntry
import com.rubp.whattoeat.server.feature.location.exception.LocationNotFoundException
import com.rubp.whattoeat.server.feature.location.service.LocationService
import com.rubp.whattoeat.server.feature.moderation.domain.ModerationOperation
import com.rubp.whattoeat.server.feature.moderation.domain.ModerationResourceType
import com.rubp.whattoeat.server.feature.moderation.model.ModerationResponse
import com.rubp.whattoeat.server.feature.moderation.service.ModerationService
import com.rubp.whattoeat.server.feature.rating.domain.RatingSummary
import com.rubp.whattoeat.server.feature.rating.domain.ResourceRatingSummary
import com.rubp.whattoeat.server.feature.stall.data.StallCategoryRepository
import com.rubp.whattoeat.server.feature.stall.data.StallEntry
import com.rubp.whattoeat.server.feature.stall.data.StallRepository
import com.rubp.whattoeat.server.feature.stall.domain.StallModerationPayload
import com.rubp.whattoeat.server.feature.stall.exception.LocationUnavailableException
import com.rubp.whattoeat.server.feature.stall.exception.StallNotFoundException
import com.rubp.whattoeat.server.feature.stall.model.CreateStallRequest
import com.rubp.whattoeat.server.feature.stall.model.StallCategoryResponse
import com.rubp.whattoeat.server.feature.stall.model.StallResponse
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Propagation
import org.springframework.transaction.annotation.Transactional

@Service
class StallService(
    private val stallRepository: StallRepository,
    private val stallCategoryRepository: StallCategoryRepository,
    private val locationService: LocationService,
    private val moderationService: ModerationService
) {
    fun listStalls(categoryId: Long?, locationId: Long?): List<StallResponse> {
        return stallRepository.findAll(locationId = locationId, categoryId = categoryId, active = true).map { stall ->
            stall.toStallResponse()
        }
    }

    fun getStall(stallId: Long): StallResponse {
        return requireActiveStall(stallId).toStallResponse()
    }

    fun listStallRatingSummaries(): List<ResourceRatingSummary> {
        return stallRepository.findAllResourceRatingSummaries()
    }

    @Transactional(propagation = Propagation.MANDATORY)
    fun updateStallRatingSummaries(summaryMap: Map<Long, RatingSummary>) {
        summaryMap.forEach { (stallId, summary) ->
            stallRepository.updateRatingSummaryById(stallId, summary.averageScore, summary.ratingCount)
        }
    }

    @Transactional
    fun submitStall(submitterId: Long, request: CreateStallRequest): ModerationResponse {
        requireStallLocation(request.locationId)

        val payload = StallModerationPayload(request.slot, request.name, request.locationId)
        return moderationService.submitModeration(
            submitterId = submitterId,
            operation = ModerationOperation.CREATE,
            resourceType = ModerationResourceType.STALL,
            payload = payload
        )
    }

    fun createStall(slot: Int, name: String, locationId: Long): StallEntry {
        val location = requireStallLocation(locationId)
        return stallRepository.save(StallEntry(slot = slot, name = name, location = location, active = false))
    }

    fun listCategories(): List<StallCategoryResponse> {
        return stallCategoryRepository.findAllByOrderByIdAsc().map { category ->
            StallCategoryResponse(category.id, category.name)
        }
    }

    fun listCategoriesByStallId(stallId: Long): List<StallCategoryResponse> {
        requireActiveStall(stallId)

        return stallCategoryRepository.findByStallId(stallId).map { category ->
            StallCategoryResponse(category.id, category.name)
        }
    }

    fun requireActiveStall(stallId: Long): StallEntry {
        val stall = stallRepository.findById(stallId).orElseThrow { StallNotFoundException() }
        if (!stall.active) {
            throw StallNotFoundException()
        }
        return stall
    }

    internal fun requireStallLocation(locationId: Long): LocationEntry {
        return try {
            locationService.requireLocation(locationId)
        } catch (_: LocationNotFoundException) {
            throw LocationUnavailableException()
        }
    }

    private fun StallEntry.toStallResponse(): StallResponse = StallResponse(
        id = id,
        slot = slot,
        name = name,
        locationId = location.id,
        averageScore = averageScore,
        ratingCount = ratingCount
    )
}
