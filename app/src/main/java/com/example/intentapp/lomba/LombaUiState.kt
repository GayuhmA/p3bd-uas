package com.example.intentapp.lomba

data class LombaUiState(
    val isLoading: Boolean = false,
    val scheduleFilter: ScheduleFilter = ScheduleFilter.ALL,
    val searchQuery: String = "",
    val allSchedules: List<ScheduleItemUiModel> = emptyList(),
    val filteredSchedules: List<ScheduleItemUiModel> = emptyList(),
    val allRegistrations: List<RegistrationItemUiModel> = emptyList(),
    val filteredRegistrations: List<RegistrationItemUiModel> = emptyList(),
    val isRegistering: Boolean = false,
    val registeredLombaId: Long? = null,
    val registrationSuccessMessage: String? = null,
    val errorMessage: String? = null,
)

enum class ScheduleFilter {
    ALL, UPCOMING, DONE
}

data class ScheduleItemUiModel(
    val idJadwal: Long,
    val idLomba: Long?,
    val name: String,
    val location: String,
    val time: String,
    val date: String,
    val status: ScheduleStatus?,
    val rawStatus: String?,
)

data class RegistrationItemUiModel(
    val idLomba: Long,
    val name: String,
    val categoryName: String = "",
    val category: RegistrationCategory,
    val date: String,
    val info: String,
    val isOpen: Boolean,
    val isRegistered: Boolean,
)
