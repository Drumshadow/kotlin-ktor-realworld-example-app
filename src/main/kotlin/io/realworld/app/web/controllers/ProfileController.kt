package io.realworld.app.web.controllers

import io.ktor.application.ApplicationCall
import io.ktor.auth.authentication
import io.ktor.response.respond
import io.realworld.app.domain.ProfileDTO
import io.realworld.app.domain.StatsDTO
import io.realworld.app.domain.User
import io.realworld.app.domain.service.UserService

class ProfileController(private val userService: UserService) {

    suspend fun get(ctx: ApplicationCall) {
        val username = requireNotNull(ctx.parameters["username"]) { "Username is required." }
        val email = ctx.authentication.principal<User>()?.email
        userService.getProfileByUsername(email, username).also { profile ->
            ctx.respond(ProfileDTO(profile))
        }
    }

    suspend fun follow(ctx: ApplicationCall) {
        val username = requireNotNull(ctx.parameters["username"]) { "Username is required." }
        userService.follow(currentEmail(ctx), username).also { profile ->
            ctx.respond(ProfileDTO(profile))
        }
    }

    suspend fun unfollow(ctx: ApplicationCall) {
        val username = requireNotNull(ctx.parameters["username"]) { "Username is required." }
        userService.unfollow(currentEmail(ctx), username).also { profile ->
            ctx.respond(ProfileDTO(profile))
        }
    }

    suspend fun stats(ctx: ApplicationCall) {
        val username = requireNotNull(ctx.parameters["username"]) { "Username is required." }
        ctx.respond(StatsDTO(userService.getStatsByUsername(username)))
    }

    private fun currentEmail(ctx: ApplicationCall): String {
        val email = ctx.authentication.principal<User>()?.email
        require(!email.isNullOrBlank()) { "User not logged." }
        return email
    }
}
