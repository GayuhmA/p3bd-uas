package com.example.intentapp.home

import com.example.intentapp.network.NotifikasiItem

data class HomeUiState(
    val isLoading: Boolean = false,
    val heroTitle: String? = null,
    val announcement: AnnouncementUiModel? = null,
    val matches: List<LiveMatchUiModel> = emptyList(),
    val notifications: List<NotifikasiItem> = emptyList(),
    val errorMessage: String? = null,
)

data class AnnouncementUiModel(
    val title: String,
    val summary: String,
    val body: String,
    val time: String,
)

data class LiveMatchUiModel(
    val title: String,
    val stage: String,
    val location: String,
    val firstTeam: String,
    val secondTeam: String,
)

