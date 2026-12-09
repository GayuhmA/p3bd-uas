package com.example.intentapp.lomba

import com.example.intentapp.network.DaftarLombaRequest
import com.example.intentapp.network.JadwalItem
import com.example.intentapp.network.LombaApiService
import com.example.intentapp.network.LombaItem
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.HttpException

class LombaRepository(
    private val api: LombaApiService,
) {
    suspend fun getLombaList(token: String?, search: String? = null): Result<List<LombaItem>> = withContext(Dispatchers.IO) {
        try {
            val bearer = token?.let { "Bearer $it" }
            val response = api.getLombaList(bearer = bearer, search = search)
            if (response.success && response.data != null) {
                Result.success(response.data)
            } else {
                Result.failure(Exception(response.message ?: "Gagal memuat daftar lomba"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getJadwalList(
        token: String?,
        tanggal: String? = null,
        search: String? = null,
    ): Result<List<JadwalItem>> = withContext(Dispatchers.IO) {
        try {
            val bearer = token?.let { "Bearer $it" }
            val response = api.getJadwalList(bearer = bearer, tanggal = tanggal, search = search)
            if (response.success && response.data != null) {
                Result.success(response.data)
            } else {
                Result.failure(Exception(response.message ?: "Gagal memuat jadwal lomba"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun daftarLomba(token: String, idLomba: Long): Result<String> = withContext(Dispatchers.IO) {
        try {
            val response = api.daftarLomba("Bearer $token", DaftarLombaRequest(idLomba))
            if (response.success) {
                Result.success(response.message ?: "Pendaftaran berhasil diajukan")
            } else {
                Result.failure(Exception(response.message ?: "Pendaftaran gagal"))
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

    suspend fun getRiwayatPendaftaran(token: String): Result<List<com.example.intentapp.network.RiwayatPendaftaranItem>> = withContext(Dispatchers.IO) {
        try {
            val response = api.getPendaftaranWarga("Bearer $token")
            if (response.success && response.data != null) {
                Result.success(response.data)
            } else {
                Result.failure(Exception(response.message ?: "Gagal memuat riwayat pendaftaran"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun batalkanPendaftaran(token: String, idPendaftaran: Long): Result<String> = withContext(Dispatchers.IO) {
        try {
            val response = api.batalkanPendaftaran("Bearer $token", idPendaftaran)
            if (response.success) {
                Result.success(response.message ?: "Pendaftaran berhasil dibatalkan")
            } else {
                Result.failure(Exception(response.message ?: "Gagal membatalkan pendaftaran"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

