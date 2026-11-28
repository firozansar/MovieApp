package info.firozansari.movieapp.presentation.detail

import androidx.lifecycle.SavedStateHandle
import com.google.common.truth.Truth.assertThat
import info.firozansari.movieapp.data.repository.MoviesRepository
import info.firozansari.movieapp.domain.responses.Genre
import info.firozansari.movieapp.domain.responses.MediaCastResponse
import info.firozansari.movieapp.domain.responses.MovieDetailResponse
import info.firozansari.movieapp.domain.responses.MovieListResponse
import info.firozansari.movieapp.domain.responses.VideoResult
import info.firozansari.movieapp.domain.responses.Videos
import info.firozansari.movieapp.domain.responses.WatchProvidersResponse
import info.firozansari.movieapp.presentation.Config.IMDB_BASE_URL
import info.firozansari.movieapp.presentation.Config.YOUTUBE_VIDEO_URL
import info.firozansari.movieapp.presentation.util.Resource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever

@OptIn(ExperimentalCoroutinesApi::class)
class MediaDetailViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var moviesRepository: MoviesRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        moviesRepository = mock()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `loads movie details, selects trailer key, and handles UI intents`() = runTest {
        val movieId = 550
        val trailer = VideoResult(
            id = "v1",
            key = "yt_trailer_key",
            name = "Official Trailer",
            official = true,
            publishedAt = "2024-01-01",
            site = "YouTube",
            size = 1080,
            type = "Trailer"
        )
        val clip = trailer.copy(id = "v2", key = "yt_clip_key", name = "Behind the scenes", type = "Clip")
        val detail = MovieDetailResponse(
            adult = false,
            backdropPath = "/backdrop.jpg",
            belongsToCollection = null,
            budget = 1000,
            genres = listOf(Genre(18, "Drama")),
            homepage = "",
            id = movieId,
            imdbId = "tt0137523",
            originalLanguage = "en",
            originalTitle = "Fight Club",
            overview = "An insomniac office worker...",
            popularity = 99.0,
            posterPath = "/poster.jpg",
            releaseDate = "1999-10-15",
            revenue = 10000L,
            runtime = 139,
            status = "Released",
            tagline = "",
            title = "Fight Club",
            video = false,
            videos = Videos(listOf(clip, trailer)),
            voteAverage = 8.4,
            voteCount = 25000
        )

        whenever(moviesRepository.fetchMovieDetail(movieId)).thenReturn(Resource.Success(detail))
        whenever(moviesRepository.fetchMovieCast(movieId)).thenReturn(Resource.Success(MediaCastResponse(emptyList(), movieId)))
        whenever(moviesRepository.fetchRecommendedMovies(movieId)).thenReturn(Resource.Success(MovieListResponse(null, 1, emptyList(), 1, 0)))
        whenever(moviesRepository.fetchSimilarMovies(movieId)).thenReturn(Resource.Success(MovieListResponse(null, 1, emptyList(), 1, 0)))
        whenever(moviesRepository.getMovieWatchProviders(movieId)).thenReturn(Resource.Error("Not found"))

        val savedStateHandle = SavedStateHandle(
            mapOf(
                MediaDetailViewModel.ARG_MEDIA_ID to movieId,
                MediaDetailViewModel.ARG_IS_MOVIE to true
            )
        )
        val viewModel = MediaDetailViewModel(moviesRepository, savedStateHandle)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertThat(state.isLoading).isFalse()
        assertThat(state.title).isEqualTo("Fight Club")
        assertThat(state.activeVideoKey).isEqualTo("yt_trailer_key")
        assertThat(state.moreVideos).containsExactly(clip)
        assertThat(state.genres).containsExactly("Drama")

        viewModel.onIntent(MediaDetailIntent.ToggleOverviewExpanded)
        assertThat(viewModel.uiState.value.isOverviewExpanded).isTrue()

        viewModel.onIntent(MediaDetailIntent.SelectTab(DetailTab.SIMILAR))
        assertThat(viewModel.uiState.value.selectedTab).isEqualTo(DetailTab.SIMILAR)

        viewModel.onIntent(MediaDetailIntent.OpenOnImdb)
        advanceUntilIdle()
        assertThat(viewModel.effect.first()).isEqualTo(
            MediaDetailEffect.OpenExternalUrl(IMDB_BASE_URL + "tt0137523")
        )

        viewModel.onIntent(MediaDetailIntent.OpenOnYoutube)
        advanceUntilIdle()
        assertThat(viewModel.effect.first()).isEqualTo(
            MediaDetailEffect.OpenExternalUrl(YOUTUBE_VIDEO_URL + "yt_trailer_key")
        )
    }

    @Test
    fun `openRatingDialog shows message when user is not logged in`() = runTest {
        val movieId = 100
        whenever(moviesRepository.fetchMovieDetail(movieId)).thenReturn(Resource.Error("err"))
        whenever(moviesRepository.fetchMovieCast(movieId)).thenReturn(Resource.Error("err"))
        whenever(moviesRepository.fetchRecommendedMovies(movieId)).thenReturn(Resource.Error("err"))
        whenever(moviesRepository.fetchSimilarMovies(movieId)).thenReturn(Resource.Error("err"))
        whenever(moviesRepository.getMovieWatchProviders(movieId)).thenReturn(Resource.Error("err"))
        whenever(moviesRepository.getSessionId()).thenReturn(flowOf(null))
        whenever(moviesRepository.getAccountId()).thenReturn(flowOf(null))

        val savedStateHandle = SavedStateHandle(
            mapOf(
                MediaDetailViewModel.ARG_MEDIA_ID to movieId,
                MediaDetailViewModel.ARG_IS_MOVIE to true
            )
        )
        val viewModel = MediaDetailViewModel(moviesRepository, savedStateHandle)
        advanceUntilIdle()

        viewModel.onIntent(MediaDetailIntent.OpenRatingDialog)
        advanceUntilIdle()

        assertThat(viewModel.uiState.value.showRatingDialog).isFalse()
        assertThat(viewModel.effect.first()).isEqualTo(
            MediaDetailEffect.ShowMessage("Please sign in to rate")
        )
    }
}
