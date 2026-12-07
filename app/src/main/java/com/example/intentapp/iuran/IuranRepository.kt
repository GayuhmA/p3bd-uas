package com.example.intentapp.iuran

import com.example.intentapp.network.IuranApiService
import com.example.intentapp.network.PengaturanPembayaranItem
import com.example.intentapp.network.TransparansiIuranPagination
import com.example.intentapp.network.WargaIuranItem
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.HttpException
import java.io.File

class IuranRepository(
    private val api: IuranApiService,
) {

    suspend fun getTransparansiIuran(
        status: String? = null,
        search: String? = null,
        page: Int? = null,
    ): Result<TransparansiIuranPagination> = withContext(Dispatchers.IO) {
        try {
            val filterParam = if (status == "Semua" || status.isNullOrBlank()) null else status
            val searchParam = search?.takeIf { it.isNotBlank() }
            val response = api.getTransparansiIuran(status = filterParam, search = searchParam, page = page, perPage = 3)
            if (response.success && response.data != null) {
                Result.success(response.data)
            } else {
                Result.failure(Exception(response.message ?: "Gagal memuat transparansi iuran"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getPengaturanPembayaran(token: String?): Result<PengaturanPembayaranItem?> = withContext(Dispatchers.IO) {
        if (token.isNullOrBlank()) return@withContext Result.success(null)
        try {
            val response = api.getPengaturanPembayaran("Bearer $token")
            Result.success(response.data)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getDaftarIuranWarga(token: String): Result<List<WargaIuranItem>> = withContext(Dispatchers.IO) {
        try {
            val response = api.getDaftarIuranWarga("Bearer $token")
            if (response.success && response.data != null) {
                Result.success(response.data)
            } else {
                Result.failure(Exception(response.message ?: "Gagal memuat iuran warga"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun ajukanPembayaran(
        token: String,
        idIuran: Long,
        metode: String,
        nominal: Double,
        file: File,
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val metodeBody = metode.toRequestBody("text/plain".toMediaTypeOrNull())
            val nominalBody = nominal.toString().toRequestBody("text/plain".toMediaTypeOrNull())
            val requestFile = file.asRequestBody("image/*".toMediaTypeOrNull())
            val bodyPart = MultipartBody.Part.createFormData("bukti_bayar", file.name, requestFile)

            val response = api.ajukanPembayaran("Bearer $token", idIuran, metodeBody, nominalBody, bodyPart)
            if (response.success) {
                Result.success(response.message ?: "Bukti pembayaran berhasil dikirim")
            } else {
                Result.failure(Exception(response.message ?: "Gagal mengirim bukti pembayaran"))
            }
        } catch (e: HttpException) {
            val msg = try {
                val errorBody = e.response()?.errorBody()?.string()
                if (!errorBody.isNullOrBlank()) {
                    JsonParser.parseString(errorBody).asJsonObject.get("message")?.asString
                } else null
            } catch (_: Exception) {
                null
            }
            Result.failure(Exception(msg ?: e.message()))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

