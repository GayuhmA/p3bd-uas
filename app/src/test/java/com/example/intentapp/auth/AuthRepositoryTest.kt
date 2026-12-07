package com.example.intentapp.auth

import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthRepositoryTest {
    private val session = object : SessionStore { override var token: String? = null }
    private val service = TestAuthService()
    private val repository = AuthRepository(service, session)

    @Test fun `login sends credentials and saves only a successful server token`() = runBlocking {
        repository.login(" warga ", " password with spaces ")
        assertEquals("warga" to " password with spaces ", service.credentials)
        assertEquals("server-token", session.token)
        assertTrue(repository.hasSession)
    }

    @Test fun `rejected credentials do not create a session`() = runBlocking {
        service.loginError = AuthApiException(401, "Username atau password salah.")
        try {
            repository.login("user", "invalid")
            throw AssertionError("Expected backend rejection")
        } catch (_: AuthApiException) {
            assertFalse(repository.hasSession)
        }
    }

    @Test fun `cancelled login never stores a token`() = runBlocking {
        service.loginError = CancellationException()
        try {
            repository.login("warga", "password")
            throw AssertionError("Expected cancellation")
        } catch (_: CancellationException) {
            assertNull(session.token)
        }
    }

    @Test fun `restored session fetches the actual name with its token`() = runBlocking {
        session.token = "saved-token"
        val restored = AuthRepository(service, session)
        assertTrue(restored.hasSession)
        assertEquals("Nama dari backend", restored.profile())
        assertEquals("saved-token", service.profileToken)
    }

    @Test fun `expired and forbidden sessions are removed`() = runBlocking {
        for (status in listOf(401, 403)) {
            session.token = "expired-token"
            service.profileError = AuthApiException(status, "Unauthenticated.")
            try {
                repository.profile()
                throw AssertionError("Expected expired session")
            } catch (_: AuthApiException) {
                assertNull(session.token)
            }
        }
    }

    @Test fun `non-warga role session is removed`() = runBlocking {
        session.token = "admin-token"
        service.profileError = ForbiddenRoleException("Aplikasi hanya untuk warga.")
        try {
            repository.profile()
            throw AssertionError("Expected forbidden role")
        } catch (_: ForbiddenRoleException) {
            assertNull(session.token)
        }
    }

    @Test fun `temporary connection failure preserves session for retry`() = runBlocking {
        session.token = "saved-token"
        service.profileError = IOException("offline")
        try {
            repository.profile()
            throw AssertionError("Expected network failure")
        } catch (_: IOException) {
            assertEquals("saved-token", session.token)
        }
    }

    @Test fun `logout revokes the current token and removes local session`() = runBlocking {
        session.token = "saved-token"
        repository.logout()
        assertEquals("saved-token", service.logoutToken)
        assertFalse(repository.hasSession)
    }

    @Test fun `offline logout still removes session`() = runBlocking {
        session.token = "saved-token"
        service.logoutError = IOException("offline")
        repository.logout()
        assertFalse(repository.hasSession)
    }

    private class TestAuthService : AuthService {
        var credentials: Pair<String, String>? = null
        var profileToken: String? = null
        var logoutToken: String? = null
        var loginError: Exception? = null
        var profileError: Exception? = null
        var logoutError: Exception? = null

        override suspend fun login(username: String, password: String): LoginSession {
            credentials = username to password
            loginError?.let { throw it }
            return LoginSession("server-token", "Nama dari backend")
        }

        override suspend fun profile(token: String): String {
            profileToken = token
            profileError?.let { throw it }
            return "Nama dari backend"
        }

        override suspend fun logout(token: String) {
            logoutToken = token
            logoutError?.let { throw it }
        }
    }
}
