package com.example.intentapp.network

import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Query

interface HomeApiService {

    @GET("api/beranda")
    suspend fun getBeranda(
        @Header("Authorization") bearer: String? = null,
        @Query("tanggal") tanggal: String? = null,
    ): ApiResponse<BerandaData>

    @GET("api/warga/notifikasi")
    suspend fun getNotifikasi(
        @Header("Authorization") bearer: String,
    ): ApiResponse<List<NotifikasiItem>>
}

