package com.example.intentapp.auth

import com.example.intentapp.network.AuthApiService
import com.example.intentapp.network.LoginRequest
import com.google.gson.JsonParser
import retrofit2.HttpException

/**
 * Production [AuthService] backed by Retrofit + OkHttp.
 *
 * All HTTP mechanics (serialization, timeouts, logging) are handled by
 * [com.example.intentapp.network.RetrofitClient]; this class only maps
 * network responses to domain types and translates HTTP errors into the
 * domain exceptions that [AuthRepository] understands.
 */
class RemoteAuthService(
    private val api: AuthApiService,
) : AuthService {

    override suspend fun login(username: String, password: String): LoginSession {
        return safeCall { api.login(LoginRequest(username, password)) }
            .let { data ->
                val roleName = data.akun.role?.namaRole
                if (!roleName.equals("Warga", ignoreCase = true)) {
                    // Revoke token yang baru dibuat di server agar tidak menggantung
                    try {
                        api.logout(data.token.asBearerHeader())
                    } catch (_: Exception) {
                    }
                    throw ForbiddenRoleException()
                }

                val displayName = data.akun.warga?.nama?.takeIf { it.isNotBlank() }
                    ?: data.akun.username?.takeIf { it.isNotBlank() }
                    ?: throw InvalidAuthResponseException()

                LoginSession(
                    token = data.token.requireNotBlank(),
                    name = displayName,
                )
            }
    }

    override suspend fun profile(token: String): String {
        val profile = safeCall { api.me(token.asBearerHeader()) }
        val roleName = profile.role?.namaRole
        if (roleName != null && !roleName.equals("Warga", ignoreCase = true)) {
            throw ForbiddenRoleException()
        }
        return (profile.warga?.nama?.takeIf { it.isNotBlank() }
            ?: profile.username?.takeIf { it.isNotBlank() }
            ?: throw InvalidAuthResponseException())
    }

    override suspend fun logout(token: String) {
        safeCall { api.logout(token.asBearerHeader()) }
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    /**
     * Executes [block], unwraps the [ApiResponse] envelope, and translates
     * [HttpException] into [AuthApiException] so callers never see Retrofit types.
     */
    private suspend fun <T> safeCall(block: suspend () -> com.example.intentapp.network.ApiResponse<T>): T {
        return try {
            val response = block()
            if (!response.success || response.data == null) {
                val serverMsg = response.message?.takeIf { it.isNotBlank() }
                if (serverMsg != null) throw AuthApiException(200, serverMsg)
                throw InvalidAuthResponseException()
            }
            response.data
        } catch (e: HttpException) {
            val serverMsg = try {
                val errorBody = e.response()?.errorBody()?.string()
                if (!errorBody.isNullOrBlank()) {
                    val json = JsonParser.parseString(errorBody).asJsonObject
                    if (json.has("message")) json.get("message").asString else null
                } else null
            } catch (_: Exception) {
                null
            }
            throw AuthApiException(e.code(), serverMsg ?: e.message())
        }
    }

    private fun String.asBearerHeader(): String = "Bearer $this"

    private fun String.requireNotBlank(): String =
        takeIf { it.isNotBlank() } ?: throw InvalidAuthResponseException()
}
