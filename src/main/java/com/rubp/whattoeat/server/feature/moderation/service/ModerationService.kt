package com.rubp.whattoeat.server.feature.moderation.service

import com.rubp.whattoeat.server.feature.moderation.data.ModerationRepository
import com.rubp.whattoeat.server.feature.moderation.model.ModerationResponse
import org.springframework.stereotype.Service
import tools.jackson.databind.json.JsonMapper

@Service
class ModerationService(
    private val moderationRepository: ModerationRepository,
    private val jsonMapper: JsonMapper
) {
    fun listModerations(userId: Long): List<ModerationResponse> {
        return moderationRepository.findBySubmitterId(userId).map {
            ModerationResponse(
                it.id,
                it.status,
                it.operation,
                it.resourceType,
                it.resourceId,
                jsonMapper.readTree(it.payload),
                it.rejectReason,
                it.createdAt,
                it.moderatedAt
            )
        }
    }
}
