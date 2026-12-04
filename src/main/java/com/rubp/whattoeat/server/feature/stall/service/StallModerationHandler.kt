package com.rubp.whattoeat.server.feature.stall.service

import com.rubp.whattoeat.server.feature.moderation.domain.ModerationOperation
import com.rubp.whattoeat.server.feature.moderation.domain.ModerationResourceType
import com.rubp.whattoeat.server.feature.moderation.service.ModerationHandler
import com.rubp.whattoeat.server.feature.stall.domain.StallModerationPayload
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Propagation
import org.springframework.transaction.annotation.Transactional
import tools.jackson.databind.json.JsonMapper
import tools.jackson.module.kotlin.readValue
import java.time.Instant

@Service
class StallModerationHandler(
    private val stallService: StallService,
    jsonMapper: JsonMapper
) : ModerationHandler(jsonMapper = jsonMapper) {

    override val resourceType: ModerationResourceType = ModerationResourceType.STALL

    @Transactional(propagation = Propagation.MANDATORY)
    override fun apply(
        operation: ModerationOperation,
        resourceId: Long?,
        submitterId: Long,
        createdAt: Instant,
        payloadJson: String
    ): Long {
        check(operation == ModerationOperation.CREATE) {
            "Unsupported stall moderation operation: $operation"
        }
        val payload = jsonMapper.readValue<StallModerationPayload>(payloadJson)
        return stallService.createStall(payload.slot, payload.name, payload.locationId).id
    }
}
