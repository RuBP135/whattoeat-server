package com.rubp.whattoeat.server.feature.moderation.controller

import com.rubp.whattoeat.server.feature.auth.domain.requireUserId
import com.rubp.whattoeat.server.feature.moderation.model.ModerationResponse
import com.rubp.whattoeat.server.feature.moderation.service.ModerationService
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/moderations")
class ModerationController(
    private val moderationService: ModerationService
) {

    @GetMapping
    fun listModerations(@AuthenticationPrincipal jwt: Jwt): List<ModerationResponse> {
        val submitterId = jwt.requireUserId()
        return moderationService.listModerations(submitterId)
    }

}