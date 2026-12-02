package io.appfactory.solararc.ui.viewmodel

import android.app.Activity
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.appfactory.solararc.AppContainer
import io.appfactory.solararc.platform.AccountState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AuthUiState(
    val accountState: AccountState = AccountState.SignedOut,
    val supportsCloudAccount: Boolean = true,
    val isFirebaseConfigured: Boolean = false,
    val isBusy: Boolean = false,
    val errorMessage: String? = null,
    val statusMessage: String? = null,
)

class AuthViewModel(private val container: AppContainer) : ViewModel() {
    private val isBusy = MutableStateFlow(false)
    private val errorMessage = MutableStateFlow<String?>(null)
    private val statusMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<AuthUiState> =
        combine(
            container.accountAuthRepository.accountState,
            isBusy,
            errorMessage,
            statusMessage,
        ) { account, busy, error, status ->
            AuthUiState(
                accountState = account,
                supportsCloudAccount = container.accountAuthRepository.supportsCloudAccount,
                isFirebaseConfigured = container.accountAuthRepository.isFirebaseConfigured,
                isBusy = busy,
                errorMessage = error,
                statusMessage = status,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue =
            AuthUiState(
                supportsCloudAccount = container.accountAuthRepository.supportsCloudAccount,
                isFirebaseConfigured = container.accountAuthRepository.isFirebaseConfigured,
            ),
        )

    fun signInWithGoogle(activity: Activity?, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            isBusy.value = true
            errorMessage.value = null
            container.accountAuthRepository
                .signInWithGoogle(activity)
                .onSuccess {
                    statusMessage.value = "Signed in as ${it.displayName}"
                    onSuccess()
                }
                .onFailure { err ->
                    errorMessage.value = err.message ?: "Google Sign-In could not be completed."
                }
            isBusy.value = false
        }
    }

    fun signInWithEmail(email: String, password: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            isBusy.value = true
            errorMessage.value = null
            container.accountAuthRepository
                .signInWithEmail(email, password)
                .onSuccess {
                    statusMessage.value = "Signed in as ${it.displayName}"
                    onSuccess()
                }
                .onFailure { err ->
                    errorMessage.value = err.message ?: "Unable to sign in."
                }
            isBusy.value = false
        }
    }

    fun signUpWithEmail(displayName: String, email: String, password: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            isBusy.value = true
            errorMessage.value = null
            container.accountAuthRepository
                .signUpWithEmail(displayName, email, password)
                .onSuccess {
                    statusMessage.value = "Welcome to SolarArc, ${it.displayName}"
                    onSuccess()
                }
                .onFailure { err ->
                    errorMessage.value = err.message ?: "Unable to create account."
                }
            isBusy.value = false
        }
    }

    fun sendPasswordReset(email: String) {
        viewModelScope.launch {
            isBusy.value = true
            errorMessage.value = null
            container.accountAuthRepository
                .sendPasswordReset(email)
                .onSuccess {
                    statusMessage.value = "Password reset link sent to ${email.trim()}"
                }
                .onFailure { err ->
                    errorMessage.value = err.message ?: "Could not send password reset email."
                }
            isBusy.value = false
        }
    }

    fun clearError() {
        errorMessage.value = null
    }

    fun clearStatusMessage() {
        statusMessage.value = null
    }

    companion object {
        fun factory(
            container: AppContainer,
            @Suppress("UNUSED_PARAMETER") context: Context,
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T = AuthViewModel(container) as T
            }
    }
}
