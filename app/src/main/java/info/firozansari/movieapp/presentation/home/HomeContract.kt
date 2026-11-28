package info.firozansari.movieapp.presentation.home

import info.firozansari.movieapp.data.api.response.HomeFeed
import info.firozansari.movieapp.domain.responses.MovieResult
import info.firozansari.movieapp.presentation.mvi.UiEffect
import info.firozansari.movieapp.presentation.mvi.UiIntent
import info.firozansari.movieapp.presentation.mvi.UiState
import info.firozansari.movieapp.presentation.util.ErrorType

data class HomeUiState(
    val isLoading: Boolean = true,
    val bannerMovie: MovieResult? = null,
    val feeds: List<HomeFeed> = emptyList(),
    val selectedMediaForPreview: MovieResult? = null,
    val errorMessage: String? = null,
    val errorType: ErrorType? = null
) : UiState

sealed interface HomeIntent : UiIntent {
    data object LoadFeed : HomeIntent
    data object Retry : HomeIntent
    data class SelectMediaForPreview(val media: MovieResult) : HomeIntent
    data object DismissMediaPreview : HomeIntent
    data class OpenMediaDetail(val mediaId: Int, val isMovie: Boolean) : HomeIntent
    data class SeeAllCategory(val category: String) : HomeIntent
    data class AddToWatchlist(val media: MovieResult) : HomeIntent
}

sealed interface HomeEffect : UiEffect {
    data class NavigateToDetail(val mediaId: Int, val isMovie: Boolean) : HomeEffect
    data class NavigateToCategory(val category: String) : HomeEffect
    data class ShowMessage(val message: String, val showLoginAction: Boolean = false) : HomeEffect
}
