package ru.schigreva.evently.api

import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import ru.schigreva.evently.recommendations.domain.Recommendation
import ru.schigreva.evently.recommendations.service.RecommendationService
import ru.schigreva.evently.service.CurrentUserService

@RestController
@RequestMapping("/api/recommendations")
class RecommendationController(
    private val recommendationService: RecommendationService,
    private val currentUserService: CurrentUserService
) {
    @GetMapping
    fun getRecommendations(
        @AuthenticationPrincipal jwt: Jwt,
        @RequestParam(defaultValue = "10") limit: Int
    ): List<Recommendation> {
        return recommendationService.recommend(currentUserService.getProfile(jwt), limit)
    }
}
