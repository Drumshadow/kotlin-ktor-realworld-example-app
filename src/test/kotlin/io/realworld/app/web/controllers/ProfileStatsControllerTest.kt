package io.realworld.app.web.controllers

import com.mashape.unirest.http.Unirest
import io.realworld.app.domain.ProfileDTO
import io.realworld.app.domain.StatsDTO
import io.realworld.app.web.ErrorResponse
import io.realworld.app.web.rules.AppRule
import io.realworld.app.web.util.HttpUtil
import org.apache.http.HttpStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

// Integration tests for GET /api/profiles/{username}/stats.
//
// The named H2 in-memory database survives across AppRule restarts within one test
// JVM, so every test must register unique emails AND usernames (both columns have
// unique indexes). Every address avoids single-character domain labels, which the
// email-validation regex rejects.
class ProfileStatsControllerTest {
    @Rule
    @JvmField
    val appRule = AppRule()

    private val password = "Test"

    @Test
    fun `stats reflect multiple followers and following counts`() {
        val followerOneEmail = "stats_multi_f1@valid_email.com"
        val followerTwoEmail = "stats_multi_f2@valid_email.com"
        appRule.http.registerUser("stats_multi_celeb@valid_email.com", password, "stats_multi_celeb")
        appRule.http.registerUser(followerOneEmail, password, "stats_multi_f1")
        appRule.http.registerUser(followerTwoEmail, password, "stats_multi_f2")

        appRule.http.loginAndSetTokenHeader(followerOneEmail, password)
        appRule.http.post<ProfileDTO>("/api/profiles/stats_multi_celeb/follow")

        appRule.http.loginAndSetTokenHeader(followerTwoEmail, password)
        appRule.http.post<ProfileDTO>("/api/profiles/stats_multi_celeb/follow")

        val celebStats = appRule.http.get<StatsDTO>("/api/profiles/stats_multi_celeb/stats")
        assertEquals(HttpStatus.SC_OK, celebStats.status)
        assertEquals(2, celebStats.body.stats.followersCount)
        assertEquals(0, celebStats.body.stats.followingCount)

        val followerStats = appRule.http.get<StatsDTO>("/api/profiles/stats_multi_f1/stats")
        assertEquals(HttpStatus.SC_OK, followerStats.status)
        assertEquals(0, followerStats.body.stats.followersCount)
        assertEquals(1, followerStats.body.stats.followingCount)
    }

    @Test
    fun `stats without authentication returns 401`() {
        // Register the target so the username exists; auth is enforced before the
        // handler runs, so a missing token must still fail with 401.
        appRule.http.registerUser("stats_unauth@valid_email.com", password, "stats_unauth")

        // HttpUtil.headers is a shared mutable map that loginAndSetTokenHeader
        // pollutes with an Authorization header, so use a fresh instance that never
        // logs in.
        val freshHttp = HttpUtil(appRule.port)
        val response = Unirest.get(freshHttp.origin + "/api/profiles/stats_unauth/stats")
            .headers(freshHttp.headers)
            .asString()

        assertEquals(HttpStatus.SC_UNAUTHORIZED, response.status)
    }

    @Test
    fun `stats for unknown username returns 404 with error body`() {
        val email = "stats_unknown@valid_email.com"
        appRule.http.registerUser(email, password, "stats_unknown_user")
        appRule.http.loginAndSetTokenHeader(email, password)

        val response = appRule.http.get<ErrorResponse>("/api/profiles/stats_no_such_user/stats")

        assertEquals(HttpStatus.SC_NOT_FOUND, response.status)
        val body = response.body.errors["body"]
        assertNotNull(body)
        assertTrue(body!!.isNotEmpty())
    }

    @Test
    fun `follower count reverts after unfollow`() {
        val followerEmail = "stats_revert_follower@valid_email.com"
        appRule.http.registerUser("stats_revert_celeb@valid_email.com", password, "stats_revert_celeb")
        appRule.http.registerUser(followerEmail, password, "stats_revert_follower")
        appRule.http.loginAndSetTokenHeader(followerEmail, password)

        appRule.http.post<ProfileDTO>("/api/profiles/stats_revert_celeb/follow")
        val afterFollow = appRule.http.get<StatsDTO>("/api/profiles/stats_revert_celeb/stats")
        assertEquals(HttpStatus.SC_OK, afterFollow.status)
        assertEquals(1, afterFollow.body.stats.followersCount)

        appRule.http.deleteWithResponseBody<ProfileDTO>("/api/profiles/stats_revert_celeb/follow")
        val afterUnfollow = appRule.http.get<StatsDTO>("/api/profiles/stats_revert_celeb/stats")
        assertEquals(HttpStatus.SC_OK, afterUnfollow.status)
        assertEquals(0, afterUnfollow.body.stats.followersCount)
    }
}
