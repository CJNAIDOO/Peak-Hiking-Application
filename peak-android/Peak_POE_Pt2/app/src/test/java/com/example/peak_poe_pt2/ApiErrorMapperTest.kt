package com.example.peak_poe_pt2

import com.example.peak_poe_pt2.network.ApiErrorMapper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** API error codes -> translated messages (Part 3, multi-language). */
class ApiErrorMapperTest {

    @Test
    fun knownCodes_mapToTheirMessage() {
        assertEquals(R.string.error_invalid_credentials, ApiErrorMapper.messageFor("INVALID_CREDENTIALS", 401))
        assertEquals(R.string.error_user_exists, ApiErrorMapper.messageFor("USER_EXISTS", 409))
        assertEquals(R.string.error_password_weak, ApiErrorMapper.messageFor("PASSWORD_WEAK", 400))
        assertEquals(R.string.error_rate_limited, ApiErrorMapper.messageFor("RATE_LIMITED", 429))
    }

    @Test
    fun allTokenProblems_showSessionExpired() {
        for (code in listOf("NO_TOKEN", "TOKEN_INVALID", "USER_NOT_FOUND")) {
            assertEquals(R.string.error_session_expired, ApiErrorMapper.messageFor(code, 401))
        }
    }

    @Test
    fun unknownOrMissingCode_fallsBackOnHttpStatus() {
        assertEquals(R.string.error_session_expired, ApiErrorMapper.messageFor(null, 401))
        assertEquals(R.string.error_server, ApiErrorMapper.messageFor("SOMETHING_NEW", 503))
        assertEquals(R.string.error_generic, ApiErrorMapper.messageFor(null, 400))
    }

    @Test
    fun codeFrom_readsTheCodeField() {
        assertEquals(
            "INVALID_CREDENTIALS",
            ApiErrorMapper.codeFrom("""{"error":"Invalid email or password","code":"INVALID_CREDENTIALS"}""")
        )
        assertNull(ApiErrorMapper.codeFrom("""{"error":"Old response without a code"}"""))
        assertNull(ApiErrorMapper.codeFrom(null))
    }
}
