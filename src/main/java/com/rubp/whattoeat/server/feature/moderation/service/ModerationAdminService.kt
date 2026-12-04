package com.rubp.whattoeat.server.feature.moderation.service

import com.rubp.whattoeat.server.core.model.PageResponse
import com.rubp.whattoeat.server.feature.account.data.AccountRepository
import com.rubp.whattoeat.server.feature.audit.domain.AuditOperation
import com.rubp.whattoeat.server.feature.audit.service.AdminAuditService
import com.rubp.whattoeat.server.feature.moderation.data.ModerationRepository
import com.rubp.whattoeat.server.feature.moderation.domain.ModerationResourceType
import com.rubp.whattoeat.server.feature.moderation.domain.ModerationStatus
import com.rubp.whattoeat.server.feature.moderation.exception.ModerationNotFoundException
import com.rubp.whattoeat.server.feature.moderation.exception.ModerationNotPendingException
import com.rubp.whattoeat.server.feature.moderation.model.ModerationAdminResponse
import com.rubp.whattoeat.server.feature.moderation.model.ModerationRejectRequest
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import tools.jackson.databind.json.JsonMapper
import java.time.Clock
import java.time.Instant

@Service
class ModerationAdminService(
    private val moderationRepository: ModerationRepository,
    private val accountRepository: AccountRepository,
    private val adminAuditService: AdminAuditService,
    private val jsonMapper: JsonMapper,
    private val clock: Clock,
    handlers: List<ModerationHandler>
) {

    private val handlerMap = handlers.associateBy { it.resourceType }

    init {
        require(handlerMap.size == handlers.size) {
            val duplicates = handlers.groupingBy { it.resourceType }.eachCount().filterValues { it > 1 }.keys
            "Duplicate ModerationHandler registered for resource types: $duplicates"
        }
    }

    @Transactional(readOnly = true)
    fun listModerations(
        status: ModerationStatus?,
        resourceType: ModerationResourceType?,
        page: Int,
        size: Int,
    ): PageResponse<ModerationAdminResponse> {
        val total = moderationRepository.countAll(status, resourceType)
        val offset = page.toLong() * size
        if (total == 0L || offset >= total || offset > Int.MAX_VALUE) {
            return PageResponse(emptyList(), page, size, total)
        }

        val items = moderationRepository.findPage(status, resourceType, size, offset.toInt()).map {
            ModerationAdminResponse(
                it.id,
                it.status,
                it.operation,
                it.resourceType,
                it.resourceId,
                jsonMapper.readTree(it.payload),
                it.rejectReason,
                it.submitter.id,
                it.submitter.username,
                it.moderator?.id,
                it.moderator?.username,
                it.createdAt,
                it.moderatedAt
            )
        }
        return PageResponse(items, page, size, total)
    }

    @Transactional
    fun approveModeration(moderatorId: Long, moderationId: Long) {
        val moderation = moderationRepository.findByIdForUpdate(moderationId) ?: throw ModerationNotFoundException()
        if (moderation.status != ModerationStatus.PENDING) throw ModerationNotPendingException()
        val handler = handlerMap[moderation.resourceType] ?: error("No ModerationHandler registered for ${moderation.resourceType}")
        val resourceId = handler.apply(
            moderation.operation,
            moderation.resourceId,
            checkNotNull(moderation.submitter.id),
            moderation.createdAt,
            moderation.payload
        )
        val moderator = accountRepository.getReferenceById(moderatorId)

        moderation.status = ModerationStatus.APPROVED
        moderation.resourceId = resourceId
        moderation.moderator = moderator
        moderation.moderatedAt = Instant.now(clock)

        adminAuditService.record(
            AuditOperation.APPROVE,
            moderation.resourceType.auditResourceType,
            resourceId,
            "audit.moderation.approve",
            moderation.id
        )
    }

    @Transactional
    fun rejectModeration(moderatorId: Long, moderationId: Long, request: ModerationRejectRequest) {
        val moderation = moderationRepository.findByIdForUpdate(moderationId) ?: throw ModerationNotFoundException()
        if (moderation.status != ModerationStatus.PENDING) throw ModerationNotPendingException()
        val moderator = accountRepository.getReferenceById(moderatorId)

        moderation.status = ModerationStatus.REJECTED
        moderation.rejectReason = request.reason
        moderation.moderator = moderator
        moderation.moderatedAt = Instant.now(clock)

        val reason = request.reason
        if (reason != null) {
            adminAuditService.record(
                AuditOperation.REJECT,
                moderation.resourceType.auditResourceType,
                moderation.resourceId,
                "audit.moderation.reject_with_reason",
                moderation.id,
                reason
            )
        } else {
            adminAuditService.record(
                AuditOperation.REJECT,
                moderation.resourceType.auditResourceType,
                moderation.resourceId,
                "audit.moderation.reject",
                moderation.id
            )
        }
    }
}
