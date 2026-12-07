package com.example.intentapp.histori

data class HistoriPeriodeUiModel(
    val idPeriode: Long,
    val tahun: String,
    val edition: String,
    val dateRange: String,
    val themeTitle: String,
    val description: String,
)

data class HistoriLombaUiModel(
    val idLomba: Long,
    val name: String,
    val categoryName: String,
    val participantInfo: String,
    val location: String,
    val winnerName: String,
)

data class HistoriUiState(
    val isLoading: Boolean = false,
    val periodes: List<HistoriPeriodeUiModel> = emptyList(),
    val selectedPeriode: HistoriPeriodeUiModel? = null,
    val allLombas: List<HistoriLombaUiModel> = emptyList(),
    val filteredLombas: List<HistoriLombaUiModel> = emptyList(),
    val searchQuery: String = "",
    val errorMessage: String? = null,
)

