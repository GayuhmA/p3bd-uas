package com.example.intentapp.pendaftaran

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.intentapp.IntentApplication
import com.example.intentapp.lomba.LombaRepository
import com.example.intentapp.network.RetrofitClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PendaftaranUiModel(
    val idPendaftaran: Long,
    val idLomba: Long?,
    val name: String,
    val status: String,
    val date: String,
    val location: String,
    val rejectionReason: String? = null,
    val canCancel: Boolean = false,
)

data class PendaftaranUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val allItems: List<PendaftaranUiModel> = emptyList(),
    val filteredItems: List<PendaftaranUiModel> = emptyList(),
    val activeFilter: String = "all",
    val searchQuery: String = "",
)

class PendaftaranViewModel(application: Application) : AndroidViewModel(application) {

    private val authRepository = (application as IntentApplication).authRepository
    private val repository = LombaRepository(RetrofitClient.lombaApiService)

    private val mutableUiState = MutableStateFlow(PendaftaranUiState(isLoading = true))
    val uiState = mutableUiState.asStateFlow()

    fun loadData() {
        val token = authRepository.token
        if (token.isNullOrBlank()) {
            mutableUiState.update { it.copy(isLoading = false, errorMessage = "Sesi tidak ditemukan") }
            return
        }

        mutableUiState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            val result = repository.getRiwayatPendaftaran(token)
            result.onSuccess { list ->
                val models = list.map { item ->
                    val statusStr = item.statusPendaftaran ?: item.status ?: "Menunggu"
                    val nama = item.namaLomba ?: item.lomba?.namaLomba ?: "Lomba"
                    val jadwal = item.lomba?.jadwal?.firstOrNull()
                    val tgl = jadwal?.tanggal ?: item.createdAt ?: "-"
                    val lokasi = jadwal?.lokasi ?: item.lomba?.deskripsi?.takeIf { it.isNotBlank() } ?: "-"
                    val reason = item.alasanPenolakan ?: item.catatan

                    PendaftaranUiModel(
                        idPendaftaran = item.idPendaftaran ?: 0L,
                        idLomba = item.idLomba ?: item.lomba?.idLomba,
                        name = nama,
                        status = statusStr,
                        date = formatDate(tgl),
                        location = lokasi,
                        rejectionReason = reason,
                        canCancel = statusStr.equals("Menunggu", ignoreCase = true)
                    )
                }
                mutableUiState.update { current ->
                    current.copy(
                        isLoading = false,
                        allItems = models
                    ).applyFilters()
                }
            }.onFailure { err ->
                mutableUiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = err.localizedMessage ?: "Gagal memuat data pendaftaran"
                    )
                }
            }
        }
    }

    fun setFilter(filter: String) {
        mutableUiState.update { it.copy(activeFilter = filter).applyFilters() }
    }

    fun setSearchQuery(query: String) {
        mutableUiState.update { it.copy(searchQuery = query).applyFilters() }
    }

    fun batalkanPendaftaran(idPendaftaran: Long) {
        val token = authRepository.token ?: return
        viewModelScope.launch {
            val result = repository.batalkanPendaftaran(token, idPendaftaran)
            result.onSuccess { msg ->
                mutableUiState.update { it.copy(successMessage = msg) }
                loadData()
            }.onFailure { err ->
                mutableUiState.update { it.copy(errorMessage = err.message ?: "Gagal membatalkan pendaftaran") }
            }
        }
    }

    fun clearMessages() {
        mutableUiState.update { it.copy(errorMessage = null, successMessage = null) }
    }

    private fun PendaftaranUiState.applyFilters(): PendaftaranUiState {
        val q = searchQuery.trim().lowercase()
        val filtered = allItems.filter { item ->
            val matchQuery = q.isEmpty() ||
                    item.name.lowercase().contains(q) ||
                    item.location.lowercase().contains(q) ||
                    item.status.lowercase().contains(q)
            val matchFilter = when (activeFilter) {
                "all" -> true
                "Ditolak" -> item.status.equals("Ditolak", ignoreCase = true) || item.status.equals("Dibatalkan", ignoreCase = true)
                else -> item.status.equals(activeFilter, ignoreCase = true)
            }
            matchQuery && matchFilter
        }
        return copy(filteredItems = filtered)
    }

    private fun formatDate(rawDate: String?): String {
        if (rawDate.isNullOrBlank() || rawDate == "-") return "-"
        val cleanDate = rawDate.trim().substringBefore('T').substringBefore(' ')
        val parts = cleanDate.split("-")
        if (parts.size == 3) {
            val months = listOf(
                "", "Januari", "Februari", "Maret", "April", "Mei", "Juni",
                "Juli", "Agustus", "September", "Oktober", "November", "Desember"
            )
            // YYYY-MM-DD
            if (parts[0].length == 4) {
                val year = parts[0]
                val monthIdx = parts[1].toIntOrNull() ?: return cleanDate
                val monthName = if (monthIdx in 1..12) months[monthIdx] else parts[1]
                val day = parts[2].toIntOrNull()?.toString() ?: parts[2]
                return "$day $monthName $year"
            }
            // DD-MM-YYYY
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

