package com.example.intentapp.histori

import com.example.intentapp.network.AlbumDokumentasiItem
import com.example.intentapp.network.HistoriApiService
import com.example.intentapp.network.HistoriDetailItem
import com.example.intentapp.network.HistoriPeriodeItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class HistoriRepository(
    private val api: HistoriApiService,
) {

    suspend fun getDaftarHistori(token: String): Result<List<HistoriPeriodeItem>> = withContext(Dispatchers.IO) {
        try {
            val response = api.getDaftarHistori("Bearer $token")
            if (response.success && response.data != null) {
                Result.success(response.data)
            } else {
                Result.failure(Exception(response.message ?: "Gagal memuat histori"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getDetailHistori(token: String, idPeriode: Long, search: String? = null): Result<HistoriDetailItem> = withContext(Dispatchers.IO) {
        try {
            val response = api.getDetailHistori("Bearer $token", idPeriode, search)
            if (response.success && response.data != null) {
                Result.success(response.data)
            } else {
                Result.failure(Exception(response.message ?: "Gagal memuat detail histori"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getDaftarAlbum(token: String, idPeriode: Long? = null): Result<List<AlbumDokumentasiItem>> = withContext(Dispatchers.IO) {
        try {
            val response = api.getDaftarAlbum("Bearer $token", idPeriode = idPeriode)
            if (response.success && response.data != null) {
                Result.success(response.data)
            } else {
                Result.failure(Exception(response.message ?: "Gagal memuat album dokumentasi"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

