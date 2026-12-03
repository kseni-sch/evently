package ru.schigreva.evently.api

import jakarta.validation.Valid
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import ru.schigreva.evently.api.models.UpdateProfileRequest
import ru.schigreva.evently.service.CurrentUserService
import ru.schigreva.evently.users.domain.User

@RestController
@RequestMapping("/api/users/me")
class UserController(
    private val currentUserService: CurrentUserService,
) {
    @GetMapping
    fun getProfile(
        @AuthenticationPrincipal jwt: Jwt,
    ): User = currentUserService.getProfile(jwt)

    @PutMapping
    fun updateProfile(
        @AuthenticationPrincipal jwt: Jwt,
        @Valid @RequestBody request: UpdateProfileRequest,
    ): User = currentUserService.updateProfile(jwt, request.name, request.interests)
}
