package com.example.intentapp.network

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PUT

interface ProfileApiService {

    @GET("api/auth/me")
    suspend fun getMe(@Header("Authorization") bearer: String): ApiResponse<ProfileData>

    @PUT("api/akun/profil")
    suspend fun updateProfile(
        @Header("Authorization") bearer: String,
        @Body body: UpdateProfileRequest
    ): ApiResponse<WargaData>

    @PUT("api/akun/ubah-password")
    suspend fun ubahPassword(
        @Header("Authorization") bearer: String,
        @Body body: UbahPasswordRequest
    ): ApiResponse<Any?>
}

