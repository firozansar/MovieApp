package info.firozansari.movieapp.presentation.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import info.firozansari.movieapp.data.repository.MoviesRepository
import info.firozansari.movieapp.domain.requests.AddToFavouriteRequest
import info.firozansari.movieapp.domain.requests.AddToWatchListRequest
import info.firozansari.movieapp.domain.requests.MediaRatingRequest
import info.firozansari.movieapp.domain.responses.VideoResult
import info.firozansari.movieapp.presentation.Config.IMDB_BASE_URL
import info.firozansari.movieapp.presentation.Config.MOVIE
import info.firozansari.movieapp.presentation.Config.TRAILER
import info.firozansari.movieapp.presentation.Config.TV
import info.firozansari.movieapp.presentation.Config.YOUTUBE
import info.firozansari.movieapp.presentation.Config.YOUTUBE_VIDEO_URL
import info.firozansari.movieapp.presentation.mvi.MviViewModel
import info.firozansari.movieapp.presentation.util.Resource
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MediaDetailViewModel @Inject constructor(
    private val movieRepo: MoviesRepository,
    savedStateHandle: SavedStateHandle
) : MviViewModel<MediaDetailUiState, MediaDetailIntent, MediaDetailEffect>(
    initialState = MediaDetailUiState(
        mediaId = savedStateHandle.get<Int>(ARG_MEDIA_ID) ?: 0,
        isMovie = savedStateHandle.get<Boolean>(ARG_IS_MOVIE) ?: true
    )
) {

    init {
        if (currentState.mediaId != 0) {
            fetchAllDetails()
        }
    }

    override fun handleIntent(intent: MediaDetailIntent) {
        when (intent) {
            MediaDetailIntent.Retry -> fetchAllDetails()
            MediaDetailIntent.BackClicked -> sendEffect { MediaDetailEffect.NavigateBack }
            MediaDetailIntent.ToggleOverviewExpanded -> {
                setState { copy(isOverviewExpanded = !isOverviewExpanded) }
            }

            is MediaDetailIntent.SelectTab -> {
                setState { copy(selectedTab = intent.tab) }
            }

            is MediaDetailIntent.SelectVideo -> {
                setState { copy(activeVideoKey = intent.videoKey) }
            }

            MediaDetailIntent.OpenSeasonPicker -> {
                if (currentState.seasons.isNotEmpty()) {
                    setState { copy(showSeasonPicker = true) }
                }
            }

            MediaDetailIntent.DismissSeasonPicker -> {
                setState { copy(showSeasonPicker = false) }
            }

            is MediaDetailIntent.SelectSeason -> {
                setState { copy(showSeasonPicker = false, selectedSeasonNumber = intent.seasonNumber) }
                fetchSeasonEpisodes(currentState.mediaId, intent.seasonNumber)
            }

            MediaDetailIntent.AddToWatchlist -> addToWatchlist()
            MediaDetailIntent.AddToFavourites -> addToFavourites()
            MediaDetailIntent.OpenRatingDialog -> openRatingDialog()
            MediaDetailIntent.DismissRatingDialog -> {
                setState { copy(showRatingDialog = false, isSubmittingRating = false) }
            }

            is MediaDetailIntent.SubmitRating -> submitRating(intent.ratingOutOfTen)
            MediaDetailIntent.OpenWatchProviders -> openWatchProviders()
            MediaDetailIntent.OpenOnImdb -> openOnImdb()
            MediaDetailIntent.OpenOnYoutube -> openOnYoutube()

            is MediaDetailIntent.SelectRelatedForPreview -> {
                setState { copy(selectedMediaForPreview = intent.media) }
            }

            MediaDetailIntent.DismissMediaPreview -> {
                setState { copy(selectedMediaForPreview = null) }
            }

            is MediaDetailIntent.OpenRelatedDetail -> {
                setState { copy(selectedMediaForPreview = null) }
                sendEffect { MediaDetailEffect.NavigateToDetail(intent.mediaId, intent.isMovie) }
            }
        }
    }

    private fun fetchAllDetails() {
        val id = currentState.mediaId
        val isMovie = currentState.isMovie
        viewModelScope.launch {
            setState { copy(isLoading = true, errorMessage = null, errorType = null) }
            coroutineScope {
                val castDef = async {
                    if (isMovie) movieRepo.fetchMovieCast(id) else movieRepo.fetchTvShowCast(id)
                }
                val recsDef = async {
                    if (isMovie) movieRepo.fetchRecommendedMovies(id) else movieRepo.fetchRecommendedTvShows(id)
                }
                val similarDef = async {
                    if (isMovie) movieRepo.fetchSimilarMovies(id) else movieRepo.fetchSimilarShows(id)
                }
                val providersDef = async {
                    if (isMovie) movieRepo.getMovieWatchProviders(id) else movieRepo.getTvWatchProviders(id)
                }

                if (isMovie) {
                    val detailResult = movieRepo.fetchMovieDetail(id)
                    when (detailResult) {
                        is Resource.Success -> {
                            val movie = detailResult.data
                            if (movie == null) {
                                setState { copy(isLoading = false, errorMessage = "Movie details unavailable") }
                                return@coroutineScope
                            }
                            val (primaryKey, moreVideos) = extractVideos(movie.videos.videosList)
                            setState {
                                copy(
                                    isLoading = false,
                                    title = movie.title,
                                    overview = movie.overview,
                                    releaseDate = movie.releaseDate,
                                    rating = movie.voteAverage,
                                    runtimeMinutes = movie.runtime,
                                    genres = movie.genres.map { it.name },
                                    backdropPath = movie.backdropPath ?: movie.posterPath,
                                    imdbId = movie.imdbId,
                                    activeVideoKey = primaryKey,
                                    moreVideos = moreVideos
                                )
                            }
                        }
                        is Resource.Error -> {
                            setState {
                                copy(
                                    isLoading = false,
                                    errorMessage = detailResult.message ?: "Something went wrong",
                                    errorType = detailResult.errorType
                                )
                            }
                            return@coroutineScope
                        }
                        is Resource.Loading -> Unit
                    }
                } else {
                    val detailResult = movieRepo.fetchTvShowDetail(id)
                    when (detailResult) {
                        is Resource.Success -> {
                            val tv = detailResult.data
                            if (tv == null) {
                                setState { copy(isLoading = false, errorMessage = "TV show details unavailable") }
                                return@coroutineScope
                            }
                            val (primaryKey, moreVideos) = extractVideos(tv.videos.videosList)
                            val initialSeason = tv.seasons.firstOrNull { it.seasonNumber > 0 }?.seasonNumber
                                ?: tv.seasons.firstOrNull()?.seasonNumber
                                ?: 1
                            setState {
                                copy(
                                    isLoading = false,
                                    title = tv.name,
                                    overview = tv.overview,
                                    releaseDate = tv.firstAirDate,
                                    rating = tv.voteAverage,
                                    runtimeMinutes = null,
                                    genres = tv.genres.map { it.name },
                                    backdropPath = tv.backdropPath.ifBlank { tv.posterPath },
                                    seasons = tv.seasons,
                                    selectedSeasonNumber = initialSeason,
                                    activeVideoKey = primaryKey,
                                    moreVideos = moreVideos
                                )
                            }
                            fetchSeasonEpisodes(id, initialSeason)
                        }
                        is Resource.Error -> {
                            setState {
                                copy(
                                    isLoading = false,
                                    errorMessage = detailResult.message ?: "Something went wrong",
                                    errorType = detailResult.errorType
                                )
                            }
                            return@coroutineScope
                        }
                        is Resource.Loading -> Unit
                    }
                }

                val cast = (castDef.await() as? Resource.Success)?.data?.cast.orEmpty()
                val recommendations = (recsDef.await() as? Resource.Success)?.data?.movieResults.orEmpty()
                val similar = (similarDef.await() as? Resource.Success)?.data?.movieResults.orEmpty()
                val providerLink = (providersDef.await() as? Resource.Success)?.data?.results?.iN?.link

                setState {
                    copy(
                        cast = cast,
                        recommendations = recommendations,
                        similar = similar,
                        watchProviderUrl = providerLink
                    )
                }
            }
        }
    }

    private fun extractVideos(allVideos: List<VideoResult>): Pair<String?, List<VideoResult>> {
        if (allVideos.isEmpty()) return null to emptyList()
        val trailer = allVideos.firstOrNull { it.type == TRAILER && it.site == YOUTUBE } ?: allVideos.first()
        val remaining = allVideos.filterNot { it.id == trailer.id }
        return trailer.key to remaining
    }

    private fun fetchSeasonEpisodes(tvId: Int, seasonNumber: Int) {
        viewModelScope.launch {
            setState { copy(isEpisodesLoading = true) }
            when (val result = movieRepo.fetchTvSeasonDetails(tvId, seasonNumber)) {
                is Resource.Success -> {
                    setState {
                        copy(
                            isEpisodesLoading = false,
                            episodes = result.data?.episodes.orEmpty()
                        )
                    }
                }
                is Resource.Error -> {
                    setState { copy(isEpisodesLoading = false, episodes = emptyList()) }
                    sendEffect { MediaDetailEffect.ShowMessage(result.message ?: "Failed to load episodes") }
                }
                is Resource.Loading -> Unit
            }
        }
    }

    private fun addToWatchlist() {
        viewModelScope.launch {
            val sessionId = movieRepo.getSessionId().first()
            val accountId = movieRepo.getAccountId().first()
            if (sessionId == null || accountId == null) {
                sendEffect { MediaDetailEffect.ShowMessage("Please sign in to use My List") }
                return@launch
            }
            val result = movieRepo.addToWatchList(
                accountId = accountId,
                sessionId = sessionId,
                addToWatchListRequest = AddToWatchListRequest(
                    mediaId = currentState.mediaId,
                    mediaType = if (currentState.isMovie) MOVIE else TV,
                    watchlist = true
                )
            )
            when (result) {
                is Resource.Success -> sendEffect { MediaDetailEffect.ShowMessage("Added to My List") }
                is Resource.Error -> sendEffect {
                    MediaDetailEffect.ShowMessage(result.message ?: "Something went wrong")
                }
                is Resource.Loading -> Unit
            }
        }
    }

    private fun addToFavourites() {
        viewModelScope.launch {
            val sessionId = movieRepo.getSessionId().first()
            val accountId = movieRepo.getAccountId().first()
            if (sessionId == null || accountId == null) {
                sendEffect { MediaDetailEffect.ShowMessage("Please sign in to add favourites") }
                return@launch
            }
            val result = movieRepo.addToFavourites(
                accountId = accountId,
                sessionId = sessionId,
                addToFavouriteRequest = AddToFavouriteRequest(
                    mediaId = currentState.mediaId,
                    mediaType = if (currentState.isMovie) MOVIE else TV,
                    favorite = true
                )
            )
            when (result) {
                is Resource.Success -> sendEffect { MediaDetailEffect.ShowMessage("Added to Favourites") }
                is Resource.Error -> sendEffect {
                    MediaDetailEffect.ShowMessage(result.message ?: "Something went wrong")
                }
                is Resource.Loading -> Unit
            }
        }
    }

    private fun openRatingDialog() {
        viewModelScope.launch {
            val sessionId = movieRepo.getSessionId().first()
            val accountId = movieRepo.getAccountId().first()
            if (sessionId != null && accountId != null) {
                setState { copy(showRatingDialog = true) }
            } else {
                sendEffect { MediaDetailEffect.ShowMessage("Please sign in to rate") }
            }
        }
    }

    private fun submitRating(ratingOutOfTen: Float) {
        viewModelScope.launch {
            val sessionId = movieRepo.getSessionId().first()
            if (sessionId == null) {
                setState { copy(showRatingDialog = false, isSubmittingRating = false) }
                sendEffect { MediaDetailEffect.ShowMessage("Please sign in to rate") }
                return@launch
            }
            setState { copy(isSubmittingRating = true) }
            val request = MediaRatingRequest(value = ratingOutOfTen.coerceIn(0.5f, 10.0f))
            val result = if (currentState.isMovie) {
                movieRepo.rateMovie(currentState.mediaId, sessionId, request)
            } else {
                movieRepo.rateTvShow(currentState.mediaId, sessionId, request)
            }
            when (result) {
                is Resource.Success -> {
                    setState { copy(showRatingDialog = false, isSubmittingRating = false) }
                    sendEffect { MediaDetailEffect.ShowMessage("Rated successfully") }
                }
                is Resource.Error -> {
                    setState { copy(isSubmittingRating = false) }
                    sendEffect { MediaDetailEffect.ShowMessage(result.message ?: "Failed to submit rating") }
                }
                is Resource.Loading -> Unit
            }
        }
    }

    private fun openWatchProviders() {
        val url = currentState.watchProviderUrl
        if (!url.isNullOrBlank()) {
            sendEffect { MediaDetailEffect.OpenExternalUrl(url) }
        } else {
            sendEffect { MediaDetailEffect.ShowMessage("Watch provider info not available") }
        }
    }

    private fun openOnImdb() {
        viewModelScope.launch {
            val imdbId = if (currentState.isMovie) {
                currentState.imdbId
            } else {
                movieRepo.getTvShowExternalIds(currentState.mediaId).data?.imdbId
            }
            if (!imdbId.isNullOrBlank()) {
                sendEffect { MediaDetailEffect.OpenExternalUrl(IMDB_BASE_URL + imdbId) }
            } else {
                sendEffect { MediaDetailEffect.ShowMessage("IMDB page not available") }
            }
        }
    }

    private fun openOnYoutube() {
        val key = currentState.activeVideoKey
        if (!key.isNullOrBlank()) {
            sendEffect { MediaDetailEffect.OpenExternalUrl(YOUTUBE_VIDEO_URL + key) }
        } else {
            sendEffect { MediaDetailEffect.ShowMessage("YouTube video not available") }
        }
    }

    companion object {
        const val ARG_MEDIA_ID = "mediaId"
        const val ARG_IS_MOVIE = "isMovie"
    }
}
