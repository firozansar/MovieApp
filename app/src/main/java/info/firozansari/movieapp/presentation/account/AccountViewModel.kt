package info.firozansari.movieapp.presentation.account

import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import info.firozansari.movieapp.data.repository.AuthRepository
import info.firozansari.movieapp.data.repository.MoviesRepository
import info.firozansari.movieapp.domain.requests.AddToFavouriteRequest
import info.firozansari.movieapp.domain.requests.AddToWatchListRequest
import info.firozansari.movieapp.domain.responses.MovieResult
import info.firozansari.movieapp.presentation.Config.MOVIE
import info.firozansari.movieapp.presentation.Config.TV
import info.firozansari.movieapp.presentation.mvi.MviViewModel
import info.firozansari.movieapp.presentation.ui.components.isMovieMedia
import info.firozansari.movieapp.presentation.util.Resource
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.zip
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AccountViewModel @Inject constructor(
    private val authRepo: AuthRepository,
    private val moviesRepo: MoviesRepository
) : MviViewModel<AccountUiState, AccountIntent, AccountEffect>(AccountUiState()) {

    private var sessionId: String? = null
    private var accountId: Int? = null

    init {
        observeSession()
    }

    override fun handleIntent(intent: AccountIntent) {
        when (intent) {
            AccountIntent.Refresh -> {
                val sid = sessionId
                val aid = accountId
                if (sid != null && aid != null) {
                    fetchAllAccountLists(aid, sid)
                }
            }

            AccountIntent.SignInClicked -> sendEffect { AccountEffect.LaunchAuthFlow }

            AccountIntent.LogoutClicked -> logout()

            is AccountIntent.SelectWatchlistFilter -> {
                setState { copy(watchlistFilter = intent.filter) }
            }

            is AccountIntent.SelectRatingsFilter -> {
                setState { copy(ratingsFilter = intent.filter) }
            }

            is AccountIntent.SelectFavouritesFilter -> {
                setState { copy(favouritesFilter = intent.filter) }
            }

            is AccountIntent.RemoveFromWatchlist -> removeFromWatchlist(intent.media)
            is AccountIntent.DeleteRating -> deleteRating(intent.media)
            is AccountIntent.RemoveFromFavourites -> removeFromFavourites(intent.media)

            is AccountIntent.SelectMediaForPreview -> {
                setState { copy(selectedMediaForPreview = intent.media) }
            }

            AccountIntent.DismissMediaPreview -> {
                setState { copy(selectedMediaForPreview = null) }
            }

            is AccountIntent.OpenMediaDetail -> {
                setState { copy(selectedMediaForPreview = null) }
                sendEffect { AccountEffect.NavigateToDetail(intent.mediaId, intent.isMovie) }
            }
        }
    }

    private fun observeSession() {
        viewModelScope.launch {
            authRepo.getSessionId().collect { sid ->
                sessionId = sid
                if (sid != null) {
                    val aid = authRepo.getAccountId().first()
                    val name = authRepo.getUserName().first().orEmpty()
                    accountId = aid
                    setState {
                        copy(
                            isCheckingSession = false,
                            isLoggedIn = true,
                            username = name
                        )
                    }
                    if (aid != null) {
                        fetchAllAccountLists(aid, sid)
                    }
                } else {
                    accountId = null
                    setState {
                        copy(
                            isCheckingSession = false,
                            isLoggedIn = false,
                            username = "",
                            watchlist = emptyList(),
                            ratings = emptyList(),
                            favourites = emptyList()
                        )
                    }
                }
            }
        }
    }

    private fun fetchAllAccountLists(accountId: Int, sessionId: String) {
        fetchWatchlist(accountId, sessionId)
        fetchRatings(accountId, sessionId)
        fetchFavourites(accountId, sessionId)
    }

    private fun fetchWatchlist(accountId: Int, sessionId: String) {
        viewModelScope.launch {
            setState { copy(isWatchlistLoading = true) }
            authRepo.getMoviesWatchList(accountId, sessionId)
                .zip(authRepo.getTvShowsWatchList(accountId, sessionId)) { movies, tv ->
                    buildList {
                        addAll(movies.body()?.movieResults.orEmpty())
                        addAll(tv.body()?.movieResults.orEmpty())
                    }
                }
                .catch { throwable ->
                    setState { copy(isWatchlistLoading = false) }
                    sendEffect { AccountEffect.ShowMessage(throwable.message ?: "Failed to load watchlist") }
                }
                .collect { items ->
                    setState { copy(isWatchlistLoading = false, watchlist = items) }
                }
        }
    }

    private fun fetchRatings(accountId: Int, sessionId: String) {
        viewModelScope.launch {
            setState { copy(isRatingsLoading = true) }
            authRepo.getRatedMovies(accountId, sessionId)
                .zip(authRepo.getRatedTvShows(accountId, sessionId)) { movies, tv ->
                    buildList {
                        addAll(movies.body()?.movieResults.orEmpty())
                        addAll(tv.body()?.movieResults.orEmpty())
                    }
                }
                .catch { throwable ->
                    setState { copy(isRatingsLoading = false) }
                    sendEffect { AccountEffect.ShowMessage(throwable.message ?: "Failed to load ratings") }
                }
                .collect { items ->
                    setState { copy(isRatingsLoading = false, ratings = items) }
                }
        }
    }

    private fun fetchFavourites(accountId: Int, sessionId: String) {
        viewModelScope.launch {
            setState { copy(isFavouritesLoading = true) }
            authRepo.getFavouriteMovies(accountId, sessionId)
                .zip(authRepo.getFavouriteTvShows(accountId, sessionId)) { movies, tv ->
                    buildList {
                        addAll(movies.body()?.movieResults.orEmpty())
                        addAll(tv.body()?.movieResults.orEmpty())
                    }
                }
                .catch { throwable ->
                    setState { copy(isFavouritesLoading = false) }
                    sendEffect { AccountEffect.ShowMessage(throwable.message ?: "Failed to load favourites") }
                }
                .collect { items ->
                    setState { copy(isFavouritesLoading = false, favourites = items) }
                }
        }
    }

    private fun removeFromWatchlist(media: MovieResult) {
        val sid = sessionId ?: return
        val aid = accountId ?: return
        val key = "watchlist_${media.id}"
        viewModelScope.launch {
            setState { copy(deletingKeys = deletingKeys + key) }
            val result = moviesRepo.addToWatchList(
                accountId = aid,
                sessionId = sid,
                addToWatchListRequest = AddToWatchListRequest(
                    mediaId = media.id,
                    mediaType = if (media.isMovieMedia()) MOVIE else TV,
                    watchlist = false
                )
            )
            when (result) {
                is Resource.Success -> {
                    setState {
                        copy(
                            watchlist = watchlist.filterNot { it.id == media.id },
                            deletingKeys = deletingKeys - key
                        )
                    }
                    sendEffect { AccountEffect.ShowMessage("Removed from Watchlist") }
                }
                is Resource.Error -> {
                    setState { copy(deletingKeys = deletingKeys - key) }
                    sendEffect { AccountEffect.ShowMessage(result.message ?: "Failed to remove item") }
                }
                is Resource.Loading -> Unit
            }
        }
    }

    private fun deleteRating(media: MovieResult) {
        val sid = sessionId ?: return
        val key = "rating_${media.id}"
        viewModelScope.launch {
            setState { copy(deletingKeys = deletingKeys + key) }
            val result = moviesRepo.deleteRating(
                mediaId = media.id,
                isMovie = media.isMovieMedia(),
                sessionId = sid
            )
            when (result) {
                is Resource.Success -> {
                    setState {
                        copy(
                            ratings = ratings.filterNot { it.id == media.id },
                            deletingKeys = deletingKeys - key
                        )
                    }
                    sendEffect { AccountEffect.ShowMessage("Rating deleted") }
                }
                is Resource.Error -> {
                    setState { copy(deletingKeys = deletingKeys - key) }
                    sendEffect { AccountEffect.ShowMessage(result.message ?: "Failed to delete rating") }
                }
                is Resource.Loading -> Unit
            }
        }
    }

    private fun removeFromFavourites(media: MovieResult) {
        val sid = sessionId ?: return
        val aid = accountId ?: return
        val key = "favourite_${media.id}"
        viewModelScope.launch {
            setState { copy(deletingKeys = deletingKeys + key) }
            val result = moviesRepo.addToFavourites(
                accountId = aid,
                sessionId = sid,
                addToFavouriteRequest = AddToFavouriteRequest(
                    mediaId = media.id,
                    mediaType = if (media.isMovieMedia()) MOVIE else TV,
                    favorite = false
                )
            )
            when (result) {
                is Resource.Success -> {
                    setState {
                        copy(
                            favourites = favourites.filterNot { it.id == media.id },
                            deletingKeys = deletingKeys - key
                        )
                    }
                    sendEffect { AccountEffect.ShowMessage("Removed from Favourites") }
                }
                is Resource.Error -> {
                    setState { copy(deletingKeys = deletingKeys - key) }
                    sendEffect { AccountEffect.ShowMessage(result.message ?: "Failed to remove item") }
                }
                is Resource.Loading -> Unit
            }
        }
    }

    private fun logout() {
        viewModelScope.launch {
            authRepo.clearSessionPrefs()
            sessionId = null
            accountId = null
            setState {
                copy(
                    isLoggedIn = false,
                    username = "",
                    watchlist = emptyList(),
                    ratings = emptyList(),
                    favourites = emptyList()
                )
            }
            sendEffect { AccountEffect.ShowMessage("Successfully logged out") }
        }
    }
}
