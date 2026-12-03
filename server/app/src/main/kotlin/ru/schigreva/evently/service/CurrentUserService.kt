package ru.schigreva.evently.service

import org.springframework.security.oauth2.jwt.Jwt
import ru.schigreva.evently.users.domain.User

interface CurrentUserService {
    fun getProfile(jwt: Jwt): User

    fun updateProfile(
        jwt: Jwt,
        name: String,
        interests: String,
    ): User
}
