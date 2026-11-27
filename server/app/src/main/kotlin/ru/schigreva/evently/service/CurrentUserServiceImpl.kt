package ru.schigreva.evently.service

import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.stereotype.Service
import ru.schigreva.evently.users.domain.User
import ru.schigreva.evently.users.service.UserService

@Service
class CurrentUserServiceImpl(private val userService: UserService) : CurrentUserService {
    override fun getProfile(jwt: Jwt): User {
        val name = jwt.getClaimAsString("name") ?: jwt.getClaimAsString("preferred_username") ?: "Пользователь"
        return userService.getProfile(subject(jwt), name)
    }

    override fun updateProfile(jwt: Jwt, name: String, interests: String): User {
        return userService.updateProfile(subject(jwt), name, interests)
    }

    private fun subject(jwt: Jwt): String {
        return requireNotNull(jwt.subject) { "В токене отсутствует идентификатор пользователя" }
    }
}
