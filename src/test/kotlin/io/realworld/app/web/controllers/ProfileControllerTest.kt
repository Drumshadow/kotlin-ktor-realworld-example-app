package io.realworld.app.web.controllers

import io.realworld.app.domain.ProfileDTO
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
