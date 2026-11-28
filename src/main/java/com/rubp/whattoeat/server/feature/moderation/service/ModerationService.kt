package com.rubp.whattoeat.server.feature.moderation.service

import com.rubp.whattoeat.server.feature.moderation.data.ModerationRepository
import com.rubp.whattoeat.server.feature.moderation.model.ModerationResponse
import org.springframework.stereotype.Service

@Service
class ModerationService(
    private val moderationRepository: ModerationRepository
) {
    fun listModerations(userId: Long): List<ModerationResponse> {
        return moderationRepository.findAll(userId).map {
            ModerationResponse(
                it.id,
                it.status,
                it.operation,
                it.resourceType,
                it.resourceId,
                it.payload,
                it.rejectReason,
                it.createdAt,
                it.moderatedAt
            )
        }
    }
}
