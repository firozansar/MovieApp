package info.firozansari.movieapp.presentation.auth

import info.firozansari.movieapp.presentation.mvi.UiEffect
import info.firozansari.movieapp.presentation.mvi.UiIntent
import info.firozansari.movieapp.presentation.mvi.UiState

data class AuthUiState(
    val isLoading: Boolean = false,
    val isAwaitingApproval: Boolean = false,
    val errorMessage: String? = null
) : UiState

sealed interface AuthIntent : UiIntent {
    data object CheckExistingSession : AuthIntent
    data object SignInClicked : AuthIntent
    data object SkipClicked : AuthIntent
    data class HandleAuthCallback(val callbackUri: String?) : AuthIntent
    data object ResumeFromCustomTab : AuthIntent
}

sealed interface AuthEffect : UiEffect {
    data class LaunchCustomTab(val url: String) : AuthEffect
    data object NavigateToMain : AuthEffect
    data class ShowMessage(val message: String) : AuthEffect
}
