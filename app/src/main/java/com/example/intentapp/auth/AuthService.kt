package com.example.intentapp.auth

data class LoginSession(val token: String, val name: String)

interface AuthService {
    suspend fun login(username: String, password: String): LoginSession
    suspend fun profile(token: String): String
    suspend fun logout(token: String)
}

class AuthApiException(val status: Int, message: String?) : Exception(message)

class InvalidAuthResponseException : Exception()

class ForbiddenRoleException(message: String = "Aplikasi hanya untuk warga.") : Exception(message)
