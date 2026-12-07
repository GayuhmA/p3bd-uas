package com.example.intentapp.network

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Query

interface LombaApiService {

    @GET("api/lomba")
    suspend fun getLombaList(
        @Header("Authorization") bearer: String? = null,
        @Query("search") search: String? = null,
        @Query("status") status: String? = null,
        @Query("tanggal") tanggal: String? = null,
    ): ApiResponse<List<LombaItem>>

    @GET("api/jadwal")
    suspend fun getJadwalList(
        @Header("Authorization") bearer: String? = null,
        @Query("tanggal") tanggal: String? = null,
        @Query("id_lomba") idLomba: Long? = null,
        @Query("search") search: String? = null,
    ): ApiResponse<List<JadwalItem>>

    @POST("api/warga/pendaftaran")
    suspend fun daftarLomba(
        @Header("Authorization") bearer: String,
        @Body request: DaftarLombaRequest,
    ): ApiResponse<Any>

    @GET("api/warga/pendaftaran")
    suspend fun getPendaftaranWarga(
        @Header("Authorization") bearer: String,
    ): ApiResponse<List<RiwayatPendaftaranItem>>

    @retrofit2.http.DELETE("api/warga/pendaftaran/{id}")
    suspend fun batalkanPendaftaran(
        @Header("Authorization") bearer: String,
        @retrofit2.http.Path("id") idPendaftaran: Long,
    ): ApiResponse<Any>
}

