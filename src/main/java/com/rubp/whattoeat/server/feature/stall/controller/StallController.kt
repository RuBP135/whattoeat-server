package com.rubp.whattoeat.server.feature.stall.controller

import com.rubp.whattoeat.server.feature.auth.domain.requireUserId
import com.rubp.whattoeat.server.feature.moderation.model.ModerationResponse
import com.rubp.whattoeat.server.feature.stall.model.CreateStallRequest
import com.rubp.whattoeat.server.feature.stall.model.StallCategoryResponse
import com.rubp.whattoeat.server.feature.stall.model.StallResponse
import com.rubp.whattoeat.server.feature.stall.service.StallService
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
@RequestMapping("/api/stalls")
class StallController(
    private val stallService: StallService
) {
    @GetMapping
    fun listStalls(
        @RequestParam("categoryId", required = false) categoryId: Long?,
        @RequestParam("locationId", required = false) locationId: Long?
    ): List<StallResponse> {
        return stallService.listStalls(categoryId, locationId)
    }

    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    fun submitStall(
        @AuthenticationPrincipal jwt: Jwt,
        @Valid @RequestBody request: CreateStallRequest
    ): ModerationResponse {
        val submitterId = jwt.requireUserId()
        return stallService.submitStall(submitterId, request)
    }

    @GetMapping("/{stallId}")
    fun getStall(@PathVariable("stallId") stallId: Long): StallResponse {
        return stallService.getStall(stallId)
    }

    @GetMapping("/categories")
    fun listCategories(): List<StallCategoryResponse> {
        return stallService.listCategories()
    }

    @GetMapping("/{stallId}/categories")
    fun listCategoriesByStallId(@PathVariable("stallId") stallId: Long): List<StallCategoryResponse> {
        return stallService.listCategoriesByStallId(stallId)
    }
}
