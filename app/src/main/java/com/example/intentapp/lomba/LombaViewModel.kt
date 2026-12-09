package com.example.intentapp.lomba

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.intentapp.IntentApplication
import com.example.intentapp.network.JadwalItem
import com.example.intentapp.network.LombaItem
import com.example.intentapp.network.RetrofitClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class LombaViewModel(application: Application) : AndroidViewModel(application) {

    private val authRepository = (application as IntentApplication).authRepository
    private val repository = LombaRepository(RetrofitClient.lombaApiService)

    private val mutableUiState = MutableStateFlow(LombaUiState(isLoading = true))
    val uiState = mutableUiState.asStateFlow()

    fun loadData() {
        val token = authRepository.token
        mutableUiState.update { it.copy(isLoading = true, errorMessage = null) }

        viewModelScope.launch {
            try {
                val todayDate = todayIsoDate()
                val lombaResult = repository.getLombaList(token)
                val jadwalResult = repository.getJadwalList(token, tanggal = todayDate)
                val pendaftaranResult = if (!token.isNullOrBlank()) {
                    repository.getRiwayatPendaftaran(token)
                } else null

                if (lombaResult.isFailure && jadwalResult.isFailure) {
                    val err = lombaResult.exceptionOrNull()?.localizedMessage
                        ?: jadwalResult.exceptionOrNull()?.localizedMessage
                        ?: "Gagal memuat data perlombaan dari server"
                    mutableUiState.update { it.copy(isLoading = false, errorMessage = err) }
                    return@launch
                }

                val lombas = lombaResult.getOrNull() ?: emptyList()
                val jadwals = jadwalResult.getOrNull() ?: emptyList()
                val registeredIds = pendaftaranResult?.getOrNull()
                    ?.filter {
                        val st = it.statusPendaftaran ?: it.status
                        st == null || !st.equals("Dibatalkan", ignoreCase = true)
                    }
                    ?.mapNotNull { it.idLomba ?: it.lomba?.idLomba }
                    ?.toSet() ?: emptySet()

                val scheduleModels = mapSchedules(
                    jadwals = jadwals,
                    lombas = lombas,
                    jadwalSuccess = jadwalResult.isSuccess,
                    todayDate = todayDate,
                )
                val registrationModels = mapRegistrations(lombas, registeredIds)

                mutableUiState.update { current ->
                    current.copy(
                        isLoading = false,
                        allSchedules = scheduleModels,
                        allRegistrations = registrationModels,
                    ).applyFilters()
                }
            } catch (e: Exception) {
                mutableUiState.update { it.copy(isLoading = false, errorMessage = e.localizedMessage) }
            }
        }
    }

    fun setFilter(filter: ScheduleFilter) {
        mutableUiState.update { it.copy(scheduleFilter = filter).applyFilters() }
    }

    fun setSearchQuery(query: String) {
        mutableUiState.update { it.copy(searchQuery = query).applyFilters() }
    }

    fun daftarLomba(idLomba: Long) {
        val token = authRepository.token ?: return
        if (uiState.value.isRegistering) return

        mutableUiState.update { it.copy(isRegistering = true, registrationSuccessMessage = null, errorMessage = null) }
        viewModelScope.launch {
            val result = repository.daftarLomba(token, idLomba)
            result.onSuccess { msg ->
                mutableUiState.update { current ->
                    val updatedRegs = current.allRegistrations.map {
                        if (it.idLomba == idLomba) it.copy(isRegistered = true) else it
                    }
                    current.copy(
                        isRegistering = false,
                        registeredLombaId = idLomba,
                        registrationSuccessMessage = msg,
                        allRegistrations = updatedRegs,
                    ).applyFilters()
                }
            }.onFailure { err ->
                val errMsg = err.message.orEmpty()
                val alreadyRegistered = errMsg.contains("sudah terdaftar", ignoreCase = true) ||
                        errMsg.contains("sudah mendaftar", ignoreCase = true) ||
                        errMsg.contains("telah terdaftar", ignoreCase = true)

                mutableUiState.update { current ->
                    val updatedRegs = if (alreadyRegistered) {
                        current.allRegistrations.map {
                            if (it.idLomba == idLomba) it.copy(isRegistered = true) else it
                        }
                    } else {
                        current.allRegistrations
                    }
                    current.copy(
                        isRegistering = false,
                        allRegistrations = updatedRegs,
                        errorMessage = err.message ?: "Gagal mengajukan pendaftaran",
                    ).applyFilters()
                }
            }
        }
    }

    fun clearEvents() {
        mutableUiState.update { it.copy(registrationSuccessMessage = null, errorMessage = null) }
    }

    private fun todayIsoDate(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun mapSchedules(
        jadwals: List<JadwalItem>,
        lombas: List<LombaItem>,
        jadwalSuccess: Boolean,
        todayDate: String,
    ): List<ScheduleItemUiModel> {
        if (jadwalSuccess) {
            val statusLookup = mutableMapOf<Long, String>()
            lombas.forEach { lomba ->
                lomba.jadwal?.forEach { j ->
                    j.idJadwal?.let { id ->
                        j.statusJadwal?.let { statusLookup[id] = it }
                    }
                }
            }

            return jadwals.map { item ->
                val rawStatus = statusLookup[item.idJadwal]
                val status = rawStatus.toScheduleStatus()
                val timeRange = listOfNotNull(item.waktuMulai?.take(5), item.waktuSelesai?.take(5))
                    .filter { it.isNotBlank() }
                    .joinToString(" - ")
                ScheduleItemUiModel(
                    idJadwal = item.idJadwal,
                    idLomba = item.idLomba,
                    name = item.namaLomba,
                    location = item.lokasi?.takeIf { it.isNotBlank() } ?: "-",
                    time = timeRange.ifBlank { "-" },
                    date = item.tanggal?.let { formatDate(it) } ?: "-",
                    status = status,
                    rawStatus = rawStatus,
                )
            }
        } else {
            return lombas.flatMap { lomba ->
                lomba.jadwal
                    ?.filter { j ->
                        j.tanggal?.trim()?.substringBefore('T')?.substringBefore(' ') == todayDate
                    }
                    ?.map { j ->
                        val timeRange = listOfNotNull(j.waktuMulai?.take(5), j.waktuSelesai?.take(5))
                            .filter { it.isNotBlank() }
                            .joinToString(" - ")
                        ScheduleItemUiModel(
                            idJadwal = j.idJadwal ?: 0L,
                            idLomba = lomba.idLomba,
                            name = lomba.namaLomba,
                            location = j.lokasi?.takeIf { it.isNotBlank() } ?: "-",
                            time = timeRange.ifBlank { "-" },
                            date = j.tanggal?.let { formatDate(it) } ?: "-",
                            status = j.statusJadwal.toScheduleStatus(),
                            rawStatus = j.statusJadwal,
                        )
                    } ?: emptyList()
            }
        }
    }

    private fun mapRegistrations(
        lombas: List<LombaItem>,
        registeredIds: Set<Long> = emptySet(),
    ): List<RegistrationItemUiModel> {
        return lombas.map { lomba ->
            val catName = lomba.kategori?.namaKategori.orEmpty()
            val category = catName.toRegistrationCategory()
            val jadwalItem = lomba.jadwal?.firstOrNull()
            val dateStr = jadwalItem?.tanggal?.let { formatDate(it) } ?: "-"

            val infoParts = mutableListOf<String>()
            val jenis = lomba.jenisPendaftaran
            if (!jenis.isNullOrBlank()) {
                val kapasitas = lomba.kapasitasPeserta
                if (kapasitas != null && kapasitas > 0) {
                    val label = if (jenis.equals("Beregu", ignoreCase = true)) "Tim" else "Peserta"
                    infoParts.add("$kapasitas $label")
                } else {
                    infoParts.add(jenis)
                }
            }
            val lokasi = jadwalItem?.lokasi
            if (!lokasi.isNullOrBlank()) {
                infoParts.add(lokasi)
            }
            val infoStr = if (infoParts.isNotEmpty()) {
                infoParts.joinToString(" · ")
            } else {
                lomba.deskripsi.orEmpty().ifBlank { "-" }
            }

            val isOpen = lomba.status.equals("Dibuka", ignoreCase = true)
            val isRegistered = lomba.sudahMendaftar || registeredIds.contains(lomba.idLomba)

            RegistrationItemUiModel(
                idLomba = lomba.idLomba,
                name = lomba.namaLomba,
                categoryName = catName.ifBlank { "Umum" },
                category = category,
                date = dateStr,
                info = infoStr,
                isOpen = isOpen,
                isRegistered = isRegistered,
            )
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

    private fun LombaUiState.applyFilters(): LombaUiState {
        val q = searchQuery.trim().lowercase()

        val filteredS = allSchedules.filter { s ->
            val matchQuery = q.isEmpty() || s.name.lowercase().contains(q) || s.location.lowercase().contains(q)
            val matchFilter = when (scheduleFilter) {
                ScheduleFilter.ALL -> true
                ScheduleFilter.UPCOMING -> s.rawStatus?.contains("segera", ignoreCase = true) == true || s.status == ScheduleStatus.SEGERA
                ScheduleFilter.DONE -> s.rawStatus?.contains("selesai", ignoreCase = true) == true || s.status == ScheduleStatus.SELESAI
            }
            matchQuery && matchFilter
        }

        val filteredR = allRegistrations.filter { r ->
            q.isEmpty() || r.name.lowercase().contains(q) || r.info.lowercase().contains(q)
        }

        return copy(filteredSchedules = filteredS, filteredRegistrations = filteredR)
    }
}
