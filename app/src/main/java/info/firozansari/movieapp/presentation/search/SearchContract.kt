package info.firozansari.movieapp.presentation.search

import info.firozansari.movieapp.domain.responses.MovieResult
import info.firozansari.movieapp.presentation.mvi.UiEffect
import info.firozansari.movieapp.presentation.mvi.UiIntent
import info.firozansari.movieapp.presentation.mvi.UiState
import info.firozansari.movieapp.presentation.util.ErrorType

enum class SearchMediaType(val label: String) {
    MOVIES("Movies"),
    TV_SHOWS("TV Shows");

    val isMovie: Boolean get() = this == MOVIES
}

data class SearchUiState(
    val query: String = "",
    val mediaType: SearchMediaType = SearchMediaType.MOVIES,
    val isLoadingTrending: Boolean = true,
    val isSearching: Boolean = false,
    val trendingItems: List<MovieResult> = emptyList(),
    val searchResults: List<MovieResult> = emptyList(),
    val hasSearched: Boolean = false,
    val errorMessage: String? = null,
    val errorType: ErrorType? = null,
    val selectedMediaForPreview: MovieResult? = null
) : UiState {
    val isShowingSearchResults: Boolean get() = query.isNotBlank()
}

sealed interface SearchIntent : UiIntent {
    data class QueryChanged(val query: String) : SearchIntent
    data object ClearQuery : SearchIntent
    data class SelectMediaType(val mediaType: SearchMediaType) : SearchIntent
    data object Retry : SearchIntent
    data class SelectMediaForPreview(val media: MovieResult) : SearchIntent
    data object DismissMediaPreview : SearchIntent
    data class OpenMediaDetail(val mediaId: Int, val isMovie: Boolean) : SearchIntent
    data class AddToWatchlist(val media: MovieResult) : SearchIntent
}

sealed interface SearchEffect : UiEffect {
    data class NavigateToDetail(val mediaId: Int, val isMovie: Boolean) : SearchEffect
    data class ShowMessage(val message: String, val showLoginAction: Boolean = false) : SearchEffect
}
