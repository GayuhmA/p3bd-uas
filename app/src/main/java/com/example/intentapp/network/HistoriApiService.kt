package com.example.intentapp.network

import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Path
import retrofit2.http.Query

interface HistoriApiService {

    @GET("api/histori")
    suspend fun getDaftarHistori(
        @Header("Authorization") bearer: String,
        @Query("tahun") tahun: Int? = null,
        @Query("search") search: String? = null,
    ): ApiResponse<List<HistoriPeriodeItem>>

    @GET("api/histori/{id_periode}")
    suspend fun getDetailHistori(
        @Header("Authorization") bearer: String,
        @Path("id_periode") idPeriode: Long,
        @Query("search") search: String? = null,
    ): ApiResponse<HistoriDetailItem>

    @GET("api/dokumentasi")
    suspend fun getDaftarAlbum(
        @Header("Authorization") bearer: String,
        @Query("search") search: String? = null,
        @Query("id_periode") idPeriode: Long? = null,
        @Query("id_lomba") idLomba: Long? = null,
    ): ApiResponse<List<AlbumDokumentasiItem>>
}

