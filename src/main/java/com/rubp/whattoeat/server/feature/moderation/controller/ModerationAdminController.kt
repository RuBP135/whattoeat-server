package com.rubp.whattoeat.server.feature.moderation.controller

import com.rubp.whattoeat.server.feature.auth.domain.requireUserId
import com.rubp.whattoeat.server.feature.moderation.domain.ModerationResourceType
import com.rubp.whattoeat.server.feature.moderation.domain.ModerationStatus
import com.rubp.whattoeat.server.feature.moderation.model.ModerationAdminResponse
import com.rubp.whattoeat.server.feature.moderation.model.ModerationRejectRequest
import com.rubp.whattoeat.server.feature.moderation.service.ModerationAdminService
import jakarta.validation.Valid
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
        @RequestParam("resourceType", required = false) resourceType: ModerationResourceType?
    ): List<ModerationAdminResponse> = moderationAdminService.listModerations(status, resourceType)

    @PostMapping("/{moderationId}/approve")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun approve(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable("moderationId") moderationId: Long
    ) {
        val moderatorId = jwt.requireUserId()
        moderationAdminService.approve(moderatorId, moderationId)
    }

    @PostMapping("/{moderationId}/reject")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun reject(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable("moderationId") moderationId: Long,
        @Valid @RequestBody(required = false) request: ModerationRejectRequest?
    ) {
        val moderatorId = jwt.requireUserId()
        moderationAdminService.reject(moderatorId, moderationId, request ?: ModerationRejectRequest())
    }
}