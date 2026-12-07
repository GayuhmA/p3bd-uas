package com.example.intentapp.network

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST

interface AuthApiService {

    @POST("api/auth/login")
    suspend fun login(@Body request: LoginRequest): ApiResponse<LoginData>

    @GET("api/auth/me")
    suspend fun me(@Header("Authorization") bearer: String): ApiResponse<ProfileData>

    @POST("api/auth/logout")
    suspend fun logout(@Header("Authorization") bearer: String): ApiResponse<Unit>
}

