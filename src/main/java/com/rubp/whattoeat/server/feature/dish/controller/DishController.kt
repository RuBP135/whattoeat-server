package com.rubp.whattoeat.server.feature.dish.controller

import com.rubp.whattoeat.server.feature.auth.domain.requireUserId
import com.rubp.whattoeat.server.feature.dish.model.DishRequest
import com.rubp.whattoeat.server.feature.dish.model.DishResponse
import com.rubp.whattoeat.server.feature.dish.service.DishService
import com.rubp.whattoeat.server.feature.moderation.model.ModerationResponse
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/stalls/{stallId}/dishes")
class DishController(
    private val dishService: DishService
) {
    @GetMapping
    fun listDishes(@PathVariable("stallId") stallId: Long): List<DishResponse> {
        return dishService.listDishes(stallId)
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun submitDish(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable("stallId") stallId: Long,
        @Valid @RequestBody request: DishRequest
    ): ModerationResponse {
        val submitterId = jwt.requireUserId()
        return dishService.submitDish(submitterId, stallId, request)
    }
}
