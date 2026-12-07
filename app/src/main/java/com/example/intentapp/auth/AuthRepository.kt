package com.example.intentapp.auth

import java.io.IOException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

class AuthRepository(private val service: AuthService, private val session: SessionStore) {
    val hasSession: Boolean get() = !session.token.isNullOrBlank()
    val token: String? get() = session.token

    suspend fun login(username: String, password: String) {
        val result = service.login(username.trim(), password)
        session.token = result.token
    }

    suspend fun profile(): String {
        val token = session.token ?: throw AuthApiException(401, null)
        return try {
            service.profile(token)
        } catch (error: Exception) {
            if ((error is AuthApiException && (error.status == 401 || error.status == 403)) || error is ForbiddenRoleException) {
                session.token = null
            }
            throw error
        }
    }

    suspend fun logout() {
        val token = session.token
        // End the local session immediately, even if revocation cannot reach the server.
        session.token = null
        if (token == null) return
        withContext(NonCancellable) {
            try {
                service.logout(token)
            } catch (_: IOException) {
                // The local session has already been removed.
            } catch (_: AuthApiException) {
                // An expired token is also a completed local logout.
            } catch (_: InvalidAuthResponseException) {
                // Do not keep the user signed in because of an invalid server response.
            } catch (_: ForbiddenRoleException) {
                // Do not keep the user signed in if role is forbidden.
            }
        }
    }
}
