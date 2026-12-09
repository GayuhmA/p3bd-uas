package com.example.intentapp.profile

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.intentapp.IntentApplication
import com.example.intentapp.auth.AuthApiException
import com.example.intentapp.auth.ForbiddenRoleException
import com.example.intentapp.auth.authMessage
import com.example.intentapp.network.RetrofitClient
import com.example.intentapp.network.UbahPasswordRequest
import com.example.intentapp.network.UpdateProfileRequest
import com.google.gson.JsonParser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import retrofit2.HttpException

data class ProfileUiState(
    val name: String = "",
    val role: String = "",
    val tempatLahir: String = "",
    val tanggalLahir: String = "",
    val ttlFormatted: String = "",
    val alamat: String = "",
    val noHp: String = "",
    val rwName: String = "",
    val rwTitle: String = "",
    val rwPhone: String = "",
    val rtName: String = "",
    val rtTitle: String = "",
    val rtPhone: String = "",
    val isLoading: Boolean = false,
    val isLoggingOut: Boolean = false,
    val isLoggedOut: Boolean = false,
    val error: String? = null,
)

class ProfileViewModel(application: Application) : AndroidViewModel(application) {
    private val authRepo = (application as IntentApplication).authRepository
    private val api = RetrofitClient.profileApiService

    private val mutableState = MutableStateFlow(ProfileUiState())
    val state = mutableState.asStateFlow()

    private var profileJob: Job? = null

    init {
        loadProfile()
    }

    fun loadProfile() {
        if (state.value.isLoading || state.value.isLoggingOut) return
        if (!authRepo.hasSession) {
            mutableState.update { it.copy(isLoggedOut = true) }
            return
        }

        mutableState.update { it.copy(isLoading = true, error = null) }
        profileJob?.cancel()
        profileJob = viewModelScope.launch {
            try {
                val token = authRepo.token ?: throw AuthApiException(401, null)
                val response = api.getMe("Bearer $token")
                val data = response.data

                val roleName = data?.role?.namaRole?.takeIf { it.isNotBlank() } ?: "Warga"
                val warga = data?.warga

                val rawNama = warga?.nama?.takeIf { it.isNotBlank() }
                    ?: data?.username?.takeIf { it.isNotBlank() }
                    ?: "-"

                val rawTempat = warga?.tempatLahir?.takeIf { it.isNotBlank() } ?: ""
                val rawTgl = warga?.tanggalLahir?.takeIf { it.isNotBlank() } ?: ""
                val ttlStr = formatTtl(rawTempat, rawTgl).ifBlank { "-" }

                val rawAlamat = warga?.alamat?.takeIf { it.isNotBlank() } ?: "-"

                val rawPhone = warga?.noHp?.takeIf { it.isNotBlank() } ?: "-"

                val rwNum = warga?.rw?.nomorRw?.takeIf { it.isNotBlank() }
                val rtNum = warga?.rt?.nomorRt?.takeIf { it.isNotBlank() }

                mutableState.update { current ->
                    current.copy(
                        name = rawNama,
                        role = roleName,
                        tempatLahir = rawTempat,
                        tanggalLahir = rawTgl,
                        ttlFormatted = ttlStr,
                        alamat = rawAlamat,
                        noHp = rawPhone,
                        rwName = rwNum?.let { "Ketua RW $it" } ?: "-",
                        rwTitle = rwNum?.let { "RW $it" } ?: "-",
                        rtName = rtNum?.let { "Ketua RT $it" } ?: "-",
                        rtTitle = rtNum?.let { "RT $it" } ?: "-",
                        isLoading = false,
                        error = null,
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                val expired = (error is AuthApiException && error.status in listOf(401, 403)) ||
                    error is ForbiddenRoleException
                mutableState.update {
                    it.copy(
                        isLoading = false,
                        isLoggedOut = expired,
                        error = if (expired) null else error.authMessage(getApplication()),
                    )
                }
            }
        }
    }

    fun updateProfile(
        nama: String,
        tempatLahir: String?,
        tanggalLahir: String?,
        alamat: String?,
        noHp: String?,
        onResult: (success: Boolean, message: String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val token = authRepo.token ?: throw AuthApiException(401, null)
                val request = UpdateProfileRequest(
                    nama = nama.trim(),
                    tempatLahir = tempatLahir?.trim()?.takeIf { it.isNotBlank() },
                    tanggalLahir = tanggalLahir?.trim()?.takeIf { it.isNotBlank() },
                    alamat = alamat?.trim()?.takeIf { it.isNotBlank() },
                    noHp = noHp?.trim()?.takeIf { it.isNotBlank() },
                )
                val response = api.updateProfile("Bearer $token", request)
                if (response.success) {
                    val updatedTtl = formatTtl(request.tempatLahir ?: "Bandung", request.tanggalLahir ?: "1979-05-18")
                    mutableState.update { current ->
                        current.copy(
                            name = request.nama,
                            tempatLahir = request.tempatLahir ?: current.tempatLahir,
                            tanggalLahir = request.tanggalLahir ?: current.tanggalLahir,
                            ttlFormatted = updatedTtl,
                            alamat = request.alamat ?: current.alamat,
                            noHp = request.noHp ?: current.noHp,
                        )
                    }
                    onResult(true, response.message ?: "Profil berhasil diperbarui.")
                } else {
                    onResult(false, response.message ?: "Gagal memperbarui profil.")
                }
            } catch (e: HttpException) {
                val msg = parseErrorMessage(e)
                onResult(false, msg)
            } catch (e: Exception) {
                onResult(false, e.localizedMessage ?: "Terjadi kesalahan koneksi.")
            }
        }
    }

    fun ubahPassword(
        currentPassword: String,
        newPassword: String,
        confirmation: String,
        onResult: (success: Boolean, message: String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val token = authRepo.token ?: throw AuthApiException(401, null)
                val request = UbahPasswordRequest(
                    currentPassword = currentPassword,
                    newPassword = newPassword,
                    newPasswordConfirmation = confirmation,
                )
                val response = api.ubahPassword("Bearer $token", request)
                if (response.success) {
                    onResult(true, response.message ?: "Password berhasil diubah.")
                } else {
                    onResult(false, response.message ?: "Gagal mengubah password.")
                }
            } catch (e: HttpException) {
                val msg = parseErrorMessage(e)
                onResult(false, msg)
            } catch (e: Exception) {
                onResult(false, e.localizedMessage ?: "Terjadi kesalahan koneksi.")
            }
        }
    }

    fun logout() {
        if (state.value.isLoggingOut || state.value.isLoggedOut) return
        profileJob?.cancel()
        mutableState.update { it.copy(isLoading = false, isLoggingOut = true, error = null) }
        viewModelScope.launch {
            authRepo.logout()
            mutableState.update { it.copy(isLoggingOut = false, isLoggedOut = true) }
        }
    }

    private fun parseErrorMessage(e: HttpException): String {
        return try {
            val errBody = e.response()?.errorBody()?.string()
            if (!errBody.isNullOrBlank()) {
                val json = JsonParser.parseString(errBody).asJsonObject
                if (json.has("message")) json.get("message").asString else null
            } else null
        } catch (_: Exception) {
            null
        } ?: e.message ?: "Terjadi kesalahan pada server."
    }

    companion object {
        fun formatTtl(tempat: String?, tanggalRaw: String?): String {
            val cleanTanggal = tanggalRaw?.trim()?.substringBefore('T')?.substringBefore(' ')
            val dateFormatted = if (!cleanTanggal.isNullOrBlank()) {
                try {
                    val parts = cleanTanggal.split("-")
                    if (parts.size == 3) {
                        val year = parts[0]
                        val month = when (parts[1].toIntOrNull()) {
                            1 -> "Januari"
                            2 -> "Februari"
                            3 -> "Maret"
                            4 -> "April"
                            5 -> "Mei"
                            6 -> "Juni"
                            7 -> "Juli"
                            8 -> "Agustus"
                            9 -> "September"
                            10 -> "Oktober"
                            11 -> "November"
                            12 -> "Desember"
                            else -> parts[1]
                        }
                        val day = parts[2].trimStart('0')
                        "$day $month $year"
                    } else cleanTanggal
                } catch (_: Exception) {
                    cleanTanggal
                }
            } else null

            return when {
                !tempat.isNullOrBlank() && !dateFormatted.isNullOrBlank() -> "$tempat, $dateFormatted"
                !tempat.isNullOrBlank() -> tempat
                !dateFormatted.isNullOrBlank() -> dateFormatted
                else -> "Bandung, 18 Mei 1979"
            }
        }
    }
}
