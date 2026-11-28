package info.firozansari.movieapp.presentation.account

import info.firozansari.movieapp.domain.responses.MovieResult
import info.firozansari.movieapp.presentation.mvi.UiEffect
import info.firozansari.movieapp.presentation.mvi.UiIntent
import info.firozansari.movieapp.presentation.mvi.UiState
import info.firozansari.movieapp.presentation.ui.components.isMovieMedia

enum class AccountMediaFilter(val label: String) {
    ALL("All"),
    MOVIES("Movies"),
    TV_SHOWS("TV Shows");

    fun matches(media: MovieResult): Boolean = when (this) {
        ALL -> true
        MOVIES -> media.isMovieMedia()
        TV_SHOWS -> !media.isMovieMedia()
    }
}

data class AccountUiState(
    val isCheckingSession: Boolean = true,
    val isLoggedIn: Boolean = false,
    val username: String = "",
    val isWatchlistLoading: Boolean = false,
    val isRatingsLoading: Boolean = false,
    val isFavouritesLoading: Boolean = false,
    val watchlist: List<MovieResult> = emptyList(),
    val ratings: List<MovieResult> = emptyList(),
    val favourites: List<MovieResult> = emptyList(),
    val watchlistFilter: AccountMediaFilter = AccountMediaFilter.ALL,
    val ratingsFilter: AccountMediaFilter = AccountMediaFilter.ALL,
    val favouritesFilter: AccountMediaFilter = AccountMediaFilter.ALL,
    val deletingKeys: Set<String> = emptySet(),
    val selectedMediaForPreview: MovieResult? = null
) : UiState {
    val filteredWatchlist: List<MovieResult>
        get() = watchlist.filter { watchlistFilter.matches(it) }

    val filteredRatings: List<MovieResult>
        get() = ratings.filter { ratingsFilter.matches(it) }

    val filteredFavourites: List<MovieResult>
        get() = favourites.filter { favouritesFilter.matches(it) }
}

sealed interface AccountIntent : UiIntent {
    data object Refresh : AccountIntent
    data object SignInClicked : AccountIntent
    data object LogoutClicked : AccountIntent
    data class SelectWatchlistFilter(val filter: AccountMediaFilter) : AccountIntent
    data class SelectRatingsFilter(val filter: AccountMediaFilter) : AccountIntent
    data class SelectFavouritesFilter(val filter: AccountMediaFilter) : AccountIntent
    data class RemoveFromWatchlist(val media: MovieResult) : AccountIntent
    data class DeleteRating(val media: MovieResult) : AccountIntent
    data class RemoveFromFavourites(val media: MovieResult) : AccountIntent
    data class SelectMediaForPreview(val media: MovieResult) : AccountIntent
    data object DismissMediaPreview : AccountIntent
    data class OpenMediaDetail(val mediaId: Int, val isMovie: Boolean) : AccountIntent
}

sealed interface AccountEffect : UiEffect {
    data object LaunchAuthFlow : AccountEffect
    data class NavigateToDetail(val mediaId: Int, val isMovie: Boolean) : AccountEffect
    data class ShowMessage(val message: String) : AccountEffect
}
