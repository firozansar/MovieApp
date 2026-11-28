package info.firozansari.movieapp.presentation.mvi

/**
 * Marker interface for immutable UI state rendered by a Compose screen.
 */
interface UiState

/**
 * Marker interface for user actions or lifecycle intents sent from the UI to the ViewModel.
 */
interface UiIntent

/**
 * Marker interface for one-off side effects (navigation, snackbars, external links).
 */
interface UiEffect
