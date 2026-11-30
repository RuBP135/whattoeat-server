package com.rubp.whattoeat.server.feature.moderation.model

import com.rubp.whattoeat.server.feature.moderation.domain.ModerationOperation
import com.rubp.whattoeat.server.feature.moderation.domain.ModerationResourceType
import com.rubp.whattoeat.server.feature.moderation.domain.ModerationStatus
import tools.jackson.databind.JsonNode
import java.time.Instant

data class ModerationAdminResponse(
    val id: Long,
    val status: ModerationStatus,
    val operation: ModerationOperation,
    val resourceType: ModerationResourceType,
    val resourceId: Long?,
    val payload: JsonNode,
    val rejectReason: String?,
    val submitterId: Long,
    val submitterName: String?,
    val moderatorId: Long?,
    val moderatorName: String?,
    val createdAt: Instant,
    val moderatedAt: Instant?
)
