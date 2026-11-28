package info.firozansari.movieapp.presentation.search

import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import info.firozansari.movieapp.data.repository.MoviesRepository
import info.firozansari.movieapp.domain.requests.AddToWatchListRequest
import info.firozansari.movieapp.domain.responses.MovieResult
import info.firozansari.movieapp.presentation.Config.MOVIE
import info.firozansari.movieapp.presentation.Config.TV
import info.firozansari.movieapp.presentation.mvi.MviViewModel
import info.firozansari.movieapp.presentation.ui.components.isMovieMedia
import info.firozansari.movieapp.presentation.util.Resource
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val moviesRepo: MoviesRepository
) : MviViewModel<SearchUiState, SearchIntent, SearchEffect>(SearchUiState()) {

    private var searchJob: Job? = null

    init {
        fetchTrending(isMovie = true)
    }

    override fun handleIntent(intent: SearchIntent) {
        when (intent) {
            is SearchIntent.QueryChanged -> onQueryChanged(intent.query)
            SearchIntent.ClearQuery -> {
                searchJob?.cancel()
                setState {
                    copy(
                        query = "",
                        isSearching = false,
                        hasSearched = false,
                        searchResults = emptyList(),
                        errorMessage = null,
                        errorType = null
                    )
                }
                fetchTrending(isMovie = currentState.mediaType.isMovie)
            }

            is SearchIntent.SelectMediaType -> {
                if (intent.mediaType == currentState.mediaType) return
                setState { copy(mediaType = intent.mediaType, errorMessage = null, errorType = null) }
                val trimmed = currentState.query.trim()
                if (trimmed.isNotEmpty()) {
                    performSearch(isMovie = intent.mediaType.isMovie, query = trimmed, debounceMs = 0L)
                } else {
                    fetchTrending(isMovie = intent.mediaType.isMovie)
                }
            }

            SearchIntent.Retry -> {
                val trimmed = currentState.query.trim()
                if (trimmed.isNotEmpty()) {
                    performSearch(isMovie = currentState.mediaType.isMovie, query = trimmed, debounceMs = 0L)
                } else {
                    fetchTrending(isMovie = currentState.mediaType.isMovie)
                }
            }

            is SearchIntent.SelectMediaForPreview -> {
                setState { copy(selectedMediaForPreview = intent.media) }
            }

            SearchIntent.DismissMediaPreview -> {
                setState { copy(selectedMediaForPreview = null) }
            }

            is SearchIntent.OpenMediaDetail -> {
                setState { copy(selectedMediaForPreview = null) }
                sendEffect { SearchEffect.NavigateToDetail(intent.mediaId, intent.isMovie) }
            }

            is SearchIntent.AddToWatchlist -> addToWatchlist(intent.media)
        }
    }

    private fun onQueryChanged(rawQuery: String) {
        setState { copy(query = rawQuery, errorMessage = null, errorType = null) }
        val trimmed = rawQuery.trim()
        if (trimmed.isEmpty()) {
            searchJob?.cancel()
            setState { copy(isSearching = false, hasSearched = false, searchResults = emptyList()) }
            fetchTrending(isMovie = currentState.mediaType.isMovie)
        } else {
            performSearch(isMovie = currentState.mediaType.isMovie, query = trimmed, debounceMs = SEARCH_DEBOUNCE_MS)
        }
    }

    private fun fetchTrending(isMovie: Boolean) {
        viewModelScope.launch {
            setState { copy(isLoadingTrending = true, errorMessage = null, errorType = null) }
            val result = if (isMovie) {
                moviesRepo.fetchTrendingMovies()
            } else {
                moviesRepo.fetchTrendingTvShows()
            }
            when (result) {
                is Resource.Success -> {
                    setState {
                        copy(
                            isLoadingTrending = false,
                            trendingItems = result.data?.movieResults.orEmpty(),
                            errorMessage = null,
                            errorType = null
                        )
                    }
                }
                is Resource.Error -> {
                    setState {
                        copy(
                            isLoadingTrending = false,
                            errorMessage = result.message ?: "Something went wrong",
                            errorType = result.errorType
                        )
                    }
                }
                is Resource.Loading -> Unit
            }
        }
    }

    private fun performSearch(isMovie: Boolean, query: String, debounceMs: Long) {
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            setState { copy(isSearching = true, errorMessage = null, errorType = null) }
            if (debounceMs > 0L) {
                delay(debounceMs)
            }
            val result = if (isMovie) {
                moviesRepo.fetchSearchedMovies(query)
            } else {
                moviesRepo.fetchSearchedTvShows(query)
            }
            when (result) {
                is Resource.Success -> {
                    setState {
                        copy(
                            isSearching = false,
                            hasSearched = true,
                            searchResults = result.data?.movieResults.orEmpty(),
                            errorMessage = null,
                            errorType = null
                        )
                    }
                }
                is Resource.Error -> {
                    setState {
                        copy(
                            isSearching = false,
                            hasSearched = true,
                            errorMessage = result.message ?: "Something went wrong",
                            errorType = result.errorType
                        )
                    }
                }
                is Resource.Loading -> Unit
            }
        }
    }

    private fun addToWatchlist(media: MovieResult) {
        viewModelScope.launch {
            val sessionId = moviesRepo.getSessionId().first()
            val accountId = moviesRepo.getAccountId().first()
            if (sessionId != null && accountId != null) {
                val result = moviesRepo.addToWatchList(
                    accountId = accountId,
                    sessionId = sessionId,
                    addToWatchListRequest = AddToWatchListRequest(
                        mediaId = media.id,
                        mediaType = if (media.isMovieMedia()) MOVIE else TV,
                        watchlist = true
                    )
                )
                when (result) {
                    is Resource.Success -> sendEffect { SearchEffect.ShowMessage("Added to My List") }
                    is Resource.Error -> sendEffect {
                        SearchEffect.ShowMessage(result.message ?: "Something went wrong")
                    }
                    is Resource.Loading -> Unit
                }
            } else {
                sendEffect {
                    SearchEffect.ShowMessage(
                        message = "Please sign in to save to My List",
                        showLoginAction = true
                    )
                }
            }
        }
    }

    companion object {
        const val SEARCH_DEBOUNCE_MS = 500L
    }
}
