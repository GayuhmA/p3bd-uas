package com.example.intentapp.histori

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.intentapp.IntentApplication
import com.example.intentapp.network.HistoriLombaItem
import com.example.intentapp.network.HistoriPeriodeItem
import com.example.intentapp.network.RetrofitClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class HistoriViewModel(application: Application) : AndroidViewModel(application) {

    private val authRepository = (application as IntentApplication).authRepository
    private val repository = HistoriRepository(RetrofitClient.historiApiService)

    private val mutableUiState = MutableStateFlow(HistoriUiState(isLoading = true))
    val uiState = mutableUiState.asStateFlow()

    init {
        loadData()
    }

    fun loadData() {
        val token = authRepository.token
        mutableUiState.update { it.copy(isLoading = true, errorMessage = null) }

        viewModelScope.launch {
            var periodModels = emptyList<HistoriPeriodeUiModel>()
            var selected: HistoriPeriodeUiModel? = null
            var errorMsg: String? = null

            if (!token.isNullOrBlank()) {
                val periodeResult = repository.getDaftarHistori(token)
                periodeResult.onSuccess { list ->
                    if (list.isNotEmpty()) {
                        periodModels = list.map { mapPeriodeToUi(it) }
                        selected = periodModels.firstOrNull()
                    }
                }.onFailure { err ->
                    errorMsg = err.localizedMessage
                }
            }

            // Load detail (lomba & pemenang)
            var lombas = emptyList<HistoriLombaUiModel>()
            if (!token.isNullOrBlank() && selected != null) {
                val detailResult = repository.getDetailHistori(token, selected!!.idPeriode)
                detailResult.onSuccess { detail ->
                    if (!detail.lomba.isNullOrEmpty()) {
                        lombas = detail.lomba.map { mapLombaToUi(it) }
                    }
                }.onFailure { err ->
                    if (errorMsg == null) errorMsg = err.localizedMessage
                }
            }

            mutableUiState.update { current ->
                current.copy(
                    isLoading = false,
                    periodes = periodModels,
                    selectedPeriode = selected,
                    allLombas = lombas,
                    errorMessage = errorMsg,
                ).applyFilter()
            }
        }
    }

    fun selectPeriode(periode: HistoriPeriodeUiModel) {
        if (uiState.value.selectedPeriode?.idPeriode == periode.idPeriode) return
        mutableUiState.update { it.copy(selectedPeriode = periode, isLoading = true) }

        val token = authRepository.token
        viewModelScope.launch {
            var lombas = emptyList<HistoriLombaUiModel>()
            var errorMsg: String? = null
            if (!token.isNullOrBlank()) {
                val detailResult = repository.getDetailHistori(token, periode.idPeriode)
                detailResult.onSuccess { detail ->
                    if (!detail.lomba.isNullOrEmpty()) {
                        lombas = detail.lomba.map { mapLombaToUi(it) }
                    }
                }.onFailure { err ->
                    errorMsg = err.localizedMessage
                }
            }

            mutableUiState.update { current ->
                current.copy(
                    isLoading = false,
                    allLombas = lombas,
                    errorMessage = errorMsg,
                ).applyFilter()
            }
        }
    }

    fun setSearchQuery(query: String) {
        mutableUiState.update { it.copy(searchQuery = query).applyFilter() }
    }

    private fun HistoriUiState.applyFilter(): HistoriUiState {
        val q = searchQuery.trim().lowercase()
        val filtered = allLombas.filter { item ->
            q.isEmpty() ||
                item.name.lowercase().contains(q) ||
                item.categoryName.lowercase().contains(q) ||
                item.location.lowercase().contains(q) ||
                item.winnerName.lowercase().contains(q)
        }
        return copy(filteredLombas = filtered)
    }

    private fun mapPeriodeToUi(item: HistoriPeriodeItem): HistoriPeriodeUiModel {
        val thn = item.tahun ?: "2025"
        val thnNum = thn.toIntOrNull() ?: 2025
        val ed = (thnNum - 1945).toString()
        val dateRange = if (!item.tanggalMulai.isNullOrBlank() && !item.tanggalSelesai.isNullOrBlank()) {
            "${formatDate(item.tanggalMulai)} – ${formatDate(item.tanggalSelesai)}"
        } else {
            "14 – 17 Agustus $thn"
        }
        val theme = item.judul?.takeIf { it.isNotBlank() } ?: "“Merdeka Dirayakan, Kebersamaan Dikuatkan”"
        val desc = item.deskripsi?.takeIf { it.isNotBlank() } ?: "-"

        return HistoriPeriodeUiModel(
            idPeriode = item.idPeriode ?: 1L,
            tahun = thn,
            edition = ed,
            dateRange = dateRange,
            themeTitle = if (theme.startsWith("“")) theme else "“$theme”",
            description = desc,
        )
    }

    private fun mapLombaToUi(item: HistoriLombaItem): HistoriLombaUiModel {
        val cat = item.kategori?.takeIf { it.isNotBlank() } ?: "Umum"
        val isBeregu = item.jenisPendaftaran.equals("Beregu", ignoreCase = true)
        val count = if (isBeregu) {
            item.jumlahRegu ?: item.jumlahPeserta ?: 0
        } else {
            item.jumlahPeserta ?: 0
        }
        val participantText = if (isBeregu) "$count Regu" else "$count Peserta"
        val loc = item.lokasi?.filter { it.isNotBlank() }?.joinToString(", ")?.ifBlank { "Balai Desa" } ?: "Balai Desa"

        val winner = item.pemenang?.firstOrNull()?.namaPemenang?.takeIf { it.isNotBlank() } ?: "-"

        return HistoriLombaUiModel(
            idLomba = item.idLomba ?: 0L,
            name = item.namaLomba ?: "Lomba",
            categoryName = cat,
            participantInfo = participantText,
            location = loc,
            winnerName = winner,
        )
    }

    private fun formatDate(rawDate: String?): String {
        if (rawDate.isNullOrBlank()) return "-"
        try {
            val cleanDate = rawDate.trim().substringBefore('T').substringBefore(' ')
            val parts = cleanDate.split("-")
            val months = listOf("", "Januari", "Februari", "Maret", "April", "Mei", "Juni", "Juli", "Agustus", "September", "Oktober", "November", "Desember")
            if (parts.size == 3 && parts[0].length == 4) {
                val year = parts[0]
                val monthIdx = parts[1].toIntOrNull() ?: 8
                val monthName = if (monthIdx in 1..12) months[monthIdx] else parts[1]
                val day = parts[2].toIntOrNull()?.toString() ?: parts[2]
                return "$day $monthName $year"
            }
        } catch (_: Exception) {}
        return rawDate
    }
}

