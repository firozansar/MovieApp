package info.firozansari.movieapp.presentation.auth

import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import info.firozansari.movieapp.data.repository.AuthRepository
import info.firozansari.movieapp.presentation.Config.TMDB_AUTHENTICATION_WEB_PAGE_REDIRECT_URL
import info.firozansari.movieapp.presentation.mvi.MviViewModel
import info.firozansari.movieapp.presentation.util.Resource
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * MVI ViewModel managing the 5-step TMDB v4/v3 authentication flow:
 * 1. Request v4 request token
 * 2. Redirect user to TMDB approval URL via Chrome Custom Tab
 * 3. Receive deep-link callback -> exchange for user access token
 * 4. Convert v4 access token to v3 session ID
 * 5. Fetch & persist account details, then navigate to MainActivity
 */
@HiltViewModel
class AuthViewModel @Inject constructor(
    private val authRepo: AuthRepository
) : MviViewModel<AuthUiState, AuthIntent, AuthEffect>(AuthUiState()) {

    private var pendingRequestToken: String? = null
    private var callbackReceived: Boolean = false

    override fun handleIntent(intent: AuthIntent) {
        when (intent) {
            AuthIntent.CheckExistingSession -> checkExistingSession()
            AuthIntent.SignInClicked -> startAuthFlow()
            AuthIntent.SkipClicked -> sendEffect { AuthEffect.NavigateToMain }
            is AuthIntent.HandleAuthCallback -> completeAuthFlow(intent.callbackUri)
            AuthIntent.ResumeFromCustomTab -> handleResume()
        }
    }

    private fun checkExistingSession() {
        viewModelScope.launch {
            val sessionId = authRepo.getSessionId().first()
            val accountId = authRepo.getAccountId().first()
            if (sessionId != null && accountId != null) {
                sendEffect { AuthEffect.NavigateToMain }
            }
        }
    }

    private fun startAuthFlow() {
        viewModelScope.launch {
            callbackReceived = false
            setState { copy(isLoading = true, isAwaitingApproval = false, errorMessage = null) }
            when (val tokenResult = authRepo.requestToken()) {
                is Resource.Success -> {
                    val token = tokenResult.data?.requestToken
                    if (token.isNullOrBlank()) {
                        failAuth("Could not generate authentication token")
                    } else {
                        pendingRequestToken = token
                        setState { copy(isLoading = true, isAwaitingApproval = true) }
                        sendEffect {
                            AuthEffect.LaunchCustomTab(
                                TMDB_AUTHENTICATION_WEB_PAGE_REDIRECT_URL + token
                            )
                        }
                    }
                }
                is Resource.Error -> failAuth(tokenResult.message ?: "Authentication failed")
                is Resource.Loading -> Unit
            }
        }
    }

    private fun completeAuthFlow(callbackUri: String?) {
        callbackReceived = true
        val token = pendingRequestToken
        if (callbackUri == null || token.isNullOrBlank()) {
            failAuth("Authentication approval denied")
            return
        }

        viewModelScope.launch {
            setState { copy(isLoading = true, isAwaitingApproval = false, errorMessage = null) }

            val accessResult = authRepo.requestUserAccessToken(token)
            val accessToken = (accessResult as? Resource.Success)?.data?.accessToken
            if (accessToken == null) {
                failAuth(accessResult.message ?: "Failed to obtain access token")
                return@launch
            }
            authRepo.saveAccessToken(accessToken)

            val sessionResult = authRepo.createSession(accessToken)
            val sessionId = (sessionResult as? Resource.Success)?.data?.sessionId
            if (sessionId == null) {
                failAuth(sessionResult.message ?: "Failed to create session")
                return@launch
            }
            authRepo.saveSessionId(sessionId)

            val accountResult = authRepo.getUserDetail(sessionId)
            val account = (accountResult as? Resource.Success)?.data
            if (account == null) {
                failAuth(accountResult.message ?: "Failed to load account details")
                return@launch
            }

            authRepo.saveAccountId(account.id)
            authRepo.saveUserName(account.username)
            setState { copy(isLoading = false, isAwaitingApproval = false, errorMessage = null) }
            sendEffect { AuthEffect.NavigateToMain }
        }
    }

    private fun handleResume() {
        if (currentState.isAwaitingApproval && !callbackReceived) {
            failAuth("Authentication approval denied")
        }
    }

    private fun failAuth(message: String) {
        setState { copy(isLoading = false, isAwaitingApproval = false, errorMessage = message) }
        sendEffect { AuthEffect.ShowMessage(message) }
    }
}
