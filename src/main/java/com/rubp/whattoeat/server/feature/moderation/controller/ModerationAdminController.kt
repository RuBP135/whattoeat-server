package com.rubp.whattoeat.server.feature.moderation.controller

import com.rubp.whattoeat.server.feature.moderation.domain.ModerationResourceType
import com.rubp.whattoeat.server.feature.moderation.domain.ModerationStatus
import com.rubp.whattoeat.server.feature.moderation.model.ModerationAdminResponse
import com.rubp.whattoeat.server.feature.moderation.service.ModerationAdminService
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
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
}