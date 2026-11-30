package com.rubp.whattoeat.server.feature.moderation.controller

import com.rubp.whattoeat.server.core.model.PageResponse
import com.rubp.whattoeat.server.feature.auth.domain.requireUserId
import com.rubp.whattoeat.server.feature.moderation.domain.ModerationResourceType
import com.rubp.whattoeat.server.feature.moderation.domain.ModerationStatus
import com.rubp.whattoeat.server.feature.moderation.model.ModerationAdminResponse
import com.rubp.whattoeat.server.feature.moderation.model.ModerationRejectRequest
import com.rubp.whattoeat.server.feature.moderation.service.ModerationAdminService
import jakarta.validation.Valid
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/admin/moderations")
class ModerationAdminController(
    private val moderationAdminService: ModerationAdminService
) {
    @GetMapping
    fun listModerations(
        @RequestParam("status", required = false) status: ModerationStatus?,
        @RequestParam("resourceType", required = false) resourceType: ModerationResourceType?,
        @RequestParam("page", defaultValue = "0") @Min(0) page: Int,
        @RequestParam("size", defaultValue = "20") @Min(1) @Max(100) size: Int
    ): PageResponse<ModerationAdminResponse> {
        return moderationAdminService.listModerations(status, resourceType, page, size)
    }

    @PostMapping("/{moderationId}/approve")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun approveModeration(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable("moderationId") moderationId: Long
    ) {
        val moderatorId = jwt.requireUserId()
        moderationAdminService.approveModeration(moderatorId, moderationId)
    }

    @PostMapping("/{moderationId}/reject")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun rejectModeration(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable("moderationId") moderationId: Long,
        @Valid @RequestBody(required = false) request: ModerationRejectRequest?
    ) {
        val moderatorId = jwt.requireUserId()
        moderationAdminService.rejectModeration(moderatorId, moderationId, request ?: ModerationRejectRequest())
    }
}