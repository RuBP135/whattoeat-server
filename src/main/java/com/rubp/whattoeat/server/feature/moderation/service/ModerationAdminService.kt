package com.rubp.whattoeat.server.feature.moderation.service

import com.rubp.whattoeat.server.feature.moderation.data.ModerationRepository
import com.rubp.whattoeat.server.feature.moderation.domain.ModerationResourceType
import com.rubp.whattoeat.server.feature.moderation.domain.ModerationStatus
import com.rubp.whattoeat.server.feature.moderation.model.ModerationAdminResponse
import org.springframework.stereotype.Service

@Service
class ModerationAdminService(
    private val moderationRepository: ModerationRepository
) {

    fun listModerations(
        status: ModerationStatus?,
        resourceType: ModerationResourceType?
    ): List<ModerationAdminResponse> = moderationRepository.findAll(status, resourceType).map {
        ModerationAdminResponse(
            it.id,
            it.status,
            it.operation,
            it.resourceType,
            it.resourceId,
            it.payload,
            it.rejectReason,
            it.submitter.id,
            it.submitter.username,
            it.moderator?.id,
            it.moderator?.username,
            it.createdAt,
            it.moderatedAt
        )
    }

}