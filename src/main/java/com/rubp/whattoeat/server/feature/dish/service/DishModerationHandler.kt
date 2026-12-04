package com.rubp.whattoeat.server.feature.dish.service

import com.rubp.whattoeat.server.core.data.isUniqueViolation
import com.rubp.whattoeat.server.feature.dish.data.DishEntry
import com.rubp.whattoeat.server.feature.dish.data.DishRepository
import com.rubp.whattoeat.server.feature.dish.domain.DishModerationPayload
import com.rubp.whattoeat.server.feature.dish.exception.DishAlreadyExistsException
import com.rubp.whattoeat.server.feature.dish.exception.DishNotFoundException
import com.rubp.whattoeat.server.feature.moderation.domain.ModerationOperation
import com.rubp.whattoeat.server.feature.moderation.domain.ModerationResourceType
import com.rubp.whattoeat.server.feature.moderation.service.ModerationHandler
import com.rubp.whattoeat.server.feature.stall.service.StallService
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Propagation
import org.springframework.transaction.annotation.Transactional
import tools.jackson.databind.json.JsonMapper
import tools.jackson.module.kotlin.readValue
import java.time.Instant

@Service
class DishModerationHandler(
    private val dishRepository: DishRepository,
    private val stallService: StallService,
    jsonMapper: JsonMapper
) : ModerationHandler(jsonMapper = jsonMapper) {

    override val resourceType: ModerationResourceType = ModerationResourceType.DISH

    @Transactional(propagation = Propagation.MANDATORY)
    override fun apply(
        operation: ModerationOperation,
        resourceId: Long?,
        submitterId: Long,
        createdAt: Instant,
        payloadJson: String
    ): Long {
        val payload = jsonMapper.readValue<DishModerationPayload>(payloadJson)
        return try {
            when (operation) {
                ModerationOperation.CREATE -> createDish(payload)
                ModerationOperation.UPDATE -> renameDish(
                    checkNotNull(resourceId) { "resourceId must not be null for UPDATE" },
                    payload
                )
            }
        } catch (exception: DataIntegrityViolationException) {
            if (exception.isUniqueViolation()) throw DishAlreadyExistsException()
            throw exception
        }
    }

    private fun createDish(payload: DishModerationPayload): Long {
        val stall = stallService.requireActiveStall(payload.stallId)
        val dish = DishEntry(
            name = payload.name,
            stall = stall
        )
        return dishRepository.save(dish).id
    }

    private fun renameDish(dishId: Long, payload: DishModerationPayload): Long {
        val currentName = dishRepository.findNameByIdForUpdate(dishId) ?: throw DishNotFoundException()
        stallService.requireActiveStall(payload.stallId)
        if (currentName != payload.name) {
            dishRepository.updateNameById(dishId, payload.name)
        }
        return dishId
    }
}