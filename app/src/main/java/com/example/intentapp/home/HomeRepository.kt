package com.example.intentapp.home

import com.example.intentapp.network.BerandaData
import com.example.intentapp.network.HomeApiService
import com.example.intentapp.network.NotifikasiItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class HomeRepository(
    private val api: HomeApiService,
) {
    suspend fun getBeranda(token: String): Result<BerandaData> = withContext(Dispatchers.IO) {
        try {
            val response = api.getBeranda(bearer = "Bearer $token")
            if (response.success && response.data != null) {
                Result.success(response.data)
            } else {
                Result.failure(Exception(response.message ?: "Gagal memuat data beranda"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getNotifikasi(token: String): Result<List<NotifikasiItem>> = withContext(Dispatchers.IO) {
        try {
            val response = api.getNotifikasi(bearer = "Bearer $token")
            if (response.success && response.data != null) {
                Result.success(response.data)
            } else {
                Result.failure(Exception(response.message ?: "Gagal memuat notifikasi"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

