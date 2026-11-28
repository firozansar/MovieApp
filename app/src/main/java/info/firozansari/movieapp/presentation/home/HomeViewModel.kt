package info.firozansari.movieapp.presentation.home

import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import info.firozansari.movieapp.data.api.response.HomeFeed
import info.firozansari.movieapp.data.repository.MoviesRepository
import info.firozansari.movieapp.domain.requests.AddToWatchListRequest
import info.firozansari.movieapp.domain.responses.MovieResult
import info.firozansari.movieapp.presentation.Config.MOVIE
import info.firozansari.movieapp.presentation.Config.NEWLY_LAUNCHED
import info.firozansari.movieapp.presentation.Config.POPULAR_MOVIES
import info.firozansari.movieapp.presentation.Config.POPULAR_TV_SHOWS
import info.firozansari.movieapp.presentation.Config.TOP_RATED_MOVIES
import info.firozansari.movieapp.presentation.Config.TV
import info.firozansari.movieapp.presentation.mvi.MviViewModel
import info.firozansari.movieapp.presentation.ui.components.isMovieMedia
import info.firozansari.movieapp.presentation.util.ErrorType
import info.firozansari.movieapp.presentation.util.Resource
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val movieRepo: MoviesRepository
) : MviViewModel<HomeUiState, HomeIntent, HomeEffect>(HomeUiState()) {

    init {
        onIntent(HomeIntent.LoadFeed)
    }

    override fun handleIntent(intent: HomeIntent) {
        when (intent) {
            HomeIntent.LoadFeed,
            HomeIntent.Retry -> fetchAllFeedLists()

            is HomeIntent.SelectMediaForPreview -> {
                setState { copy(selectedMediaForPreview = intent.media) }
            }

            HomeIntent.DismissMediaPreview -> {
                setState { copy(selectedMediaForPreview = null) }
            }

            is HomeIntent.OpenMediaDetail -> {
                setState { copy(selectedMediaForPreview = null) }
                sendEffect { HomeEffect.NavigateToDetail(intent.mediaId, intent.isMovie) }
            }

            is HomeIntent.SeeAllCategory -> {
                sendEffect { HomeEffect.NavigateToCategory(intent.category) }
            }

            is HomeIntent.AddToWatchlist -> addToWatchlist(intent.media)
        }
    }

    private fun fetchAllFeedLists() {
        viewModelScope.launch {
            setState { copy(isLoading = true, errorMessage = null, errorType = null) }
            try {
                coroutineScope {
                    val nowPlayingDef = async { movieRepo.fetchNowPlayingMovies() }
                    val popularMoviesDef = async { movieRepo.fetchPopularMovies() }
                    val popularTvDef = async { movieRepo.fetchPopularTvShows() }
                    val topRatedDef = async { movieRepo.fetchTopRatedMovies() }

                    val nowPlaying = nowPlayingDef.await()
                    val popularMovies = popularMoviesDef.await()
                    val popularTv = popularTvDef.await()
                    val topRated = topRatedDef.await()

                    val feeds = mutableListOf<HomeFeed>()
                    nowPlaying.data?.movieResults?.takeIf { it.isNotEmpty() }?.let {
                        feeds.add(HomeFeed(NEWLY_LAUNCHED, it))
                    }
                    popularMovies.data?.movieResults?.takeIf { it.isNotEmpty() }?.let {
                        feeds.add(HomeFeed(POPULAR_MOVIES, it))
                    }
                    popularTv.data?.movieResults?.takeIf { it.isNotEmpty() }?.let {
                        feeds.add(HomeFeed(POPULAR_TV_SHOWS, it))
                    }
                    topRated.data?.movieResults?.takeIf { it.isNotEmpty() }?.let {
                        feeds.add(HomeFeed(TOP_RATED_MOVIES, it))
                    }

                    if (feeds.isEmpty()) {
                        val firstError = listOf(nowPlaying, popularMovies, popularTv, topRated)
                            .filterIsInstance<Resource.Error<*>>()
                            .firstOrNull()
                        setState {
                            copy(
                                isLoading = false,
                                errorMessage = firstError?.message ?: "Something went wrong",
                                errorType = firstError?.errorType ?: ErrorType.UNKNOWN
                            )
                        }
                    } else {
                        val bannerCandidates = nowPlaying.data?.movieResults.orEmpty()
                        val banner = bannerCandidates.firstOrNull() ?: feeds.first().list.firstOrNull()
                        setState {
                            copy(
                                isLoading = false,
                                bannerMovie = banner,
                                feeds = feeds,
                                errorMessage = null,
                                errorType = null
                            )
                        }
                    }
                }
            } catch (throwable: Throwable) {
                setState {
                    copy(
                        isLoading = false,
                        errorMessage = throwable.message ?: "Something went wrong",
                        errorType = ErrorType.UNKNOWN
                    )
                }
            }
        }
    }

    private fun addToWatchlist(media: MovieResult) {
        viewModelScope.launch {
            val sessionId = movieRepo.getSessionId().first()
            val accountId = movieRepo.getAccountId().first()
            if (sessionId != null && accountId != null) {
                val result = movieRepo.addToWatchList(
                    accountId = accountId,
                    sessionId = sessionId,
                    addToWatchListRequest = AddToWatchListRequest(
                        mediaId = media.id,
                        mediaType = if (media.isMovieMedia()) MOVIE else TV,
                        watchlist = true
                    )
                )
                when (result) {
                    is Resource.Success -> sendEffect { HomeEffect.ShowMessage("Added to My List") }
                    is Resource.Error -> sendEffect {
                        HomeEffect.ShowMessage(result.message ?: "Something went wrong")
                    }
                    is Resource.Loading -> Unit
                }
            } else {
                sendEffect {
                    HomeEffect.ShowMessage(
                        message = "Please sign in to save to My List",
                        showLoginAction = true
                    )
                }
            }
        }
    }
}
