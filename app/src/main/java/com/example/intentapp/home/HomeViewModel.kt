package com.example.intentapp.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.intentapp.IntentApplication
import com.example.intentapp.network.RetrofitClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val authRepository = (application as IntentApplication).authRepository
    private val repository: HomeRepository = HomeRepository(RetrofitClient.homeApiService)

    private val mutableUiState = MutableStateFlow(HomeUiState(isLoading = true))
    val uiState = mutableUiState.asStateFlow()

    fun loadHomeData() {
        val token = authRepository.token ?: return
        mutableUiState.update { it.copy(isLoading = true, errorMessage = null) }

        viewModelScope.launch {
            val berandaResult = repository.getBeranda(token)
            berandaResult.onSuccess { data ->
                val announcementModel = data.pengumumanTerbaru?.takeIf { !it.judul.isNullOrBlank() }?.let { item ->
                    val isi = item.isi.orEmpty()
                    val summary = if (isi.length > 80) isi.take(80) + "…" else isi
                    AnnouncementUiModel(
                        title = item.judul.orEmpty(),
                        summary = summary,
                        body = isi,
                        time = formatDate(item.tanggalPublikasi),
                    )
                }

                val liveMatches = data.sedangBerlangsung
                    ?.filter { !it.namaLomba.isNullOrBlank() && !it.peserta1.isNullOrBlank() && !it.peserta2.isNullOrBlank() }
                    ?.map { item ->
                        LiveMatchUiModel(
                            title = item.namaLomba.orEmpty(),
                            stage = item.babak?.takeIf { it.isNotBlank() } ?: "Pertandingan",
                            location = item.lokasi?.takeIf { it.isNotBlank() } ?: "-",
                            firstTeam = item.peserta1.orEmpty(),
                            secondTeam = item.peserta2.orEmpty(),
                        )
                    } ?: emptyList()

                mutableUiState.update { current ->
                    current.copy(
                        isLoading = false,
                        heroTitle = data.banner?.judul?.takeIf { it.isNotBlank() },
                        announcement = announcementModel,
                        matches = liveMatches,
                    )
                }
            }.onFailure { error ->
                mutableUiState.update { current ->
                    current.copy(
                        isLoading = false,
                        errorMessage = error.localizedMessage,
                    )
                }
            }
        }

        viewModelScope.launch {
            val notifResult = repository.getNotifikasi(token)
            notifResult.onSuccess { list ->
                mutableUiState.update { it.copy(notifications = list) }
            }
        }
    }

    private fun formatDate(rawDate: String?): String {
        if (rawDate.isNullOrBlank() || rawDate == "-") return "-"
        val cleanDate = rawDate.trim().substringBefore('T').substringBefore(' ')
        val parts = cleanDate.split("-")
        if (parts.size == 3) {
            val months = listOf("", "Januari", "Februari", "Maret", "April", "Mei", "Juni", "Juli", "Agustus", "September", "Oktober", "November", "Desember")
            if (parts[0].length == 4) {
                val year = parts[0]
                val monthIdx = parts[1].toIntOrNull() ?: return cleanDate
                val monthName = if (monthIdx in 1..12) months[monthIdx] else parts[1]
                val day = parts[2].toIntOrNull()?.toString() ?: parts[2]
                return "$day $monthName $year"
            }
            if (parts[2].length == 4) {
                val day = parts[0].toIntOrNull()?.toString() ?: parts[0]
                val monthIdx = parts[1].toIntOrNull() ?: return cleanDate
                val monthName = if (monthIdx in 1..12) months[monthIdx] else parts[1]
                val year = parts[2]
                return "$day $monthName $year"
            }
        }
        return cleanDate
    }
}
