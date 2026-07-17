package io.realworld.app.web.controllers

import io.realworld.app.domain.ProfileDTO
import io.realworld.app.domain.StatsDTO
import io.realworld.app.web.ErrorResponse
import io.realworld.app.web.rules.AppRule
import org.apache.http.HttpStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

// The named H2 in-memory database survives across AppRule restarts within one test
// JVM, so every test must register unique emails AND usernames.
class ProfileControllerTest {
    @Rule
    @JvmField
    val appRule = AppRule()

    @Test
    fun `get profile by username`() {
        val email = "get_profile@valid_email.com"
        val password = "Test"
        appRule.http.registerUser("celeb_get_profile@valid_email.com", password, "celeb_get")
        appRule.http.registerUser(email, password, "follower_get")
        appRule.http.loginAndSetTokenHeader(email, password)

        val username = "celeb_get"
        val response = appRule.http.get<ProfileDTO>("/api/profiles/$username")

        assertEquals(response.status, HttpStatus.SC_OK)
        assertEquals(response.body.profile?.username, username)
        assertFalse(response.body.profile?.following ?: true)
    }

    @Test
    fun `follow profile by username`() {
        val email = "follow_profile@valid_email.com"
        val password = "Test"
        appRule.http.registerUser("celeb_follow_profile@valid_email.com", password, "celeb_follow")
        appRule.http.registerUser(email, password, "follower_follow")
        appRule.http.loginAndSetTokenHeader(email, password)

        val username = "celeb_follow"
        val response = appRule.http.post<ProfileDTO>("/api/profiles/$username/follow")

        assertEquals(response.status, HttpStatus.SC_OK)
        assertEquals(response.body.profile?.username, username)
        assertTrue(response.body.profile?.following ?: false)
    }

    @Test
    fun `get stats by username`() {
        val email = "stats_profile@valid_email.com"
        val password = "Test"
        appRule.http.registerUser("celeb_stats@valid_email.com", password, "celeb_stats")
        appRule.http.registerUser(email, password, "follower_stats")
        appRule.http.loginAndSetTokenHeader(email, password)
        appRule.http.post<ProfileDTO>("/api/profiles/celeb_stats/follow")

        val response = appRule.http.get<StatsDTO>("/api/profiles/celeb_stats/stats")

        assertEquals(response.status, HttpStatus.SC_OK)
        assertEquals(1, response.body.stats.followersCount)
        assertEquals(0, response.body.stats.followingCount)
    }

    @Test
    fun `get stats for unknown username returns 404`() {
        val email = "stats_404@valid_email.com"
        val password = "Test"
        appRule.http.registerUser(email, password, "stats_404_user")
        appRule.http.loginAndSetTokenHeader(email, password)

        val response = appRule.http.get<ErrorResponse>("/api/profiles/no_such_user_xyz/stats")

        assertEquals(response.status, HttpStatus.SC_NOT_FOUND)
    }

    @Test
    fun `unfollow profile by username`() {
        val email = "unfollow_profile@valid_email.com"
        val password = "Test"
        appRule.http.registerUser("celeb_unfollow_profile@valid_email.com", password, "celeb_unfollow")
        appRule.http.registerUser(email, password, "follower_unfollow")
        appRule.http.loginAndSetTokenHeader(email, password)

        val username = "celeb_unfollow"
        val response = appRule.http.deleteWithResponseBody<ProfileDTO>("/api/profiles/$username/follow")

        assertEquals(response.status, HttpStatus.SC_OK)
        assertEquals(response.body.profile?.username, username)
        assertFalse(response.body.profile?.following ?: true)
    }
}
