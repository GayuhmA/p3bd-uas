package com.example.intentapp.network

import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

interface IuranApiService {

    @GET("api/warga/iuran/transparansi")
    suspend fun getTransparansiIuran(
        @Query("status") status: String? = null,
        @Query("search") search: String? = null,
        @Query("page") page: Int? = null,
        @Query("per_page") perPage: Int? = 3,
    ): ApiResponse<TransparansiIuranPagination>

    @GET("api/pengaturan-pembayaran")
    suspend fun getPengaturanPembayaran(
        @Header("Authorization") bearer: String,
    ): ApiResponse<PengaturanPembayaranItem?>

    @GET("api/warga/iuran")
    suspend fun getDaftarIuranWarga(
        @Header("Authorization") bearer: String,
        @Query("status") status: String? = null,
    ): ApiResponse<List<WargaIuranItem>>

    @Multipart
    @POST("api/warga/iuran/{id_iuran}/pembayaran")
    suspend fun ajukanPembayaran(
        @Header("Authorization") bearer: String,
        @Path("id_iuran") idIuran: Long,
        @Part("metode") metode: RequestBody,
        @Part("nominal") nominal: RequestBody,
        @Part buktiBayar: MultipartBody.Part,
    ): ApiResponse<Any?>
}

