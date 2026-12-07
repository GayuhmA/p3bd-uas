package com.example.intentapp.login

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.intentapp.IntentApplication
import com.example.intentapp.auth.AuthApiException
import com.example.intentapp.auth.ForbiddenRoleException
import com.example.intentapp.auth.authMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class LoginUiState(
    val isLoading: Boolean = false,
    val isAuthenticated: Boolean = false,
    val error: String? = null,
)

class LoginViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = (application as IntentApplication).authRepository
    private val mutableState = MutableStateFlow(LoginUiState())
    val state = mutableState.asStateFlow()

    init {
        if (repository.hasSession) {
            mutableState.value = LoginUiState(isLoading = true)
            viewModelScope.launch {
                try {
                    repository.profile()
                    mutableState.value = LoginUiState(isAuthenticated = true)
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    val expired = (error is AuthApiException && error.status in listOf(401, 403)) || error is ForbiddenRoleException
                    mutableState.value = LoginUiState(error = if (expired) null else error.authMessage(application))
                }
            }
        }
    }

    fun login(username: String, password: String) {
        if (state.value.isLoading || state.value.isAuthenticated) return
        mutableState.value = LoginUiState(isLoading = true)
        viewModelScope.launch {
            try {
                repository.login(username, password)
                mutableState.value = LoginUiState(isAuthenticated = true)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                mutableState.value = LoginUiState(error = error.authMessage(getApplication()))
            }
        }
    }

    fun clearError() {
        mutableState.value = state.value.copy(error = null)
    }
}
