package com.rubp.whattoeat.server.feature.moderation.service

import com.rubp.whattoeat.server.feature.account.data.AccountRepository
import com.rubp.whattoeat.server.feature.moderation.data.ModerationEntry
import com.rubp.whattoeat.server.feature.moderation.data.ModerationRepository
import com.rubp.whattoeat.server.feature.moderation.domain.ModerationOperation
import com.rubp.whattoeat.server.feature.moderation.domain.ModerationPayload
import com.rubp.whattoeat.server.feature.moderation.domain.ModerationResourceType
import com.rubp.whattoeat.server.feature.moderation.domain.ModerationStatus
import com.rubp.whattoeat.server.feature.moderation.exception.ModerationNotFoundException
import com.rubp.whattoeat.server.feature.moderation.exception.ModerationNotPendingException
import com.rubp.whattoeat.server.feature.moderation.model.ModerationResponse
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Propagation
import org.springframework.transaction.annotation.Transactional
import tools.jackson.databind.JsonNode
import tools.jackson.databind.json.JsonMapper
import java.time.Clock
import java.time.Instant

@Service
class ModerationService(
    private val moderationRepository: ModerationRepository,
    private val accountRepository: AccountRepository,
    private val jsonMapper: JsonMapper,
    private val clock: Clock
) {
    fun listModerations(submitterId: Long): List<ModerationResponse> {
        return moderationRepository.findAllBySubmitterId(submitterId).map {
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

    @Transactional(propagation = Propagation.MANDATORY)
    fun submitModeration(
        submitterId: Long,
        operation: ModerationOperation,
        resourceType: ModerationResourceType,
        payload: ModerationPayload,
        resourceId: Long? = null
    ): ModerationResponse {
        when (operation) {
            ModerationOperation.CREATE -> require(resourceId == null) { "resourceId must be null for CREATE" }
            ModerationOperation.UPDATE -> require(resourceId != null) { "resourceId must not be null for UPDATE" }
        }

        val submitter = accountRepository.getReferenceById(submitterId)
        val payloadNode = jsonMapper.valueToTree<JsonNode>(payload)

        val moderation = moderationRepository.save(
            ModerationEntry(
                status = ModerationStatus.PENDING,
                operation = operation,
                resourceType = resourceType,
                resourceId = resourceId,
                payload = jsonMapper.writeValueAsString(payloadNode),
                submitter = submitter,
                createdAt = Instant.now(clock)
            )
        )

        return ModerationResponse(
            moderation.id,
            moderation.status,
            moderation.operation,
            moderation.resourceType,
            moderation.resourceId,
            payloadNode,
            moderation.rejectReason,
            moderation.createdAt,
            moderation.moderatedAt
        )
    }

    @Transactional
    fun cancelModeration(
        submitterId: Long,
        moderationId: Long
    ) {
        val moderation = moderationRepository.findByIdForUpdate(moderationId) ?: throw ModerationNotFoundException()
        if (moderation.submitter.id != submitterId) throw ModerationNotFoundException()
        if (moderation.status != ModerationStatus.PENDING) throw ModerationNotPendingException()

        moderationRepository.deleteById(moderationId)
    }
}
