package info.firozansari.movieapp.presentation.home

import com.google.common.truth.Truth.assertThat
import info.firozansari.movieapp.data.repository.MoviesRepository
import info.firozansari.movieapp.domain.responses.MovieListResponse
import info.firozansari.movieapp.domain.responses.MovieResult
import info.firozansari.movieapp.presentation.util.ErrorType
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
class HomeViewModelTest {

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
    fun `loads banner and feed sections on init`() = runTest {
        val movie = sampleMovie(id = 1, title = "Dune")
        val response = MovieListResponse(dates = null, page = 1, movieResults = listOf(movie), totalPages = 1, totalResults = 1)
        whenever(moviesRepository.fetchNowPlayingMovies()).thenReturn(Resource.Success(response))
        whenever(moviesRepository.fetchPopularMovies()).thenReturn(Resource.Success(response))
        whenever(moviesRepository.fetchPopularTvShows()).thenReturn(Resource.Success(response))
        whenever(moviesRepository.fetchTopRatedMovies()).thenReturn(Resource.Success(response))

        val viewModel = HomeViewModel(moviesRepository)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertThat(state.isLoading).isFalse()
        assertThat(state.errorMessage).isNull()
        assertThat(state.bannerMovie).isEqualTo(movie)
        assertThat(state.feeds).hasSize(4)
    }

    @Test
    fun `sets error state when all feeds fail`() = runTest {
        whenever(moviesRepository.fetchNowPlayingMovies()).thenReturn(Resource.Error("No internet", ErrorType.NETWORK))
        whenever(moviesRepository.fetchPopularMovies()).thenReturn(Resource.Error("No internet", ErrorType.NETWORK))
        whenever(moviesRepository.fetchPopularTvShows()).thenReturn(Resource.Error("No internet", ErrorType.NETWORK))
        whenever(moviesRepository.fetchTopRatedMovies()).thenReturn(Resource.Error("No internet", ErrorType.NETWORK))

        val viewModel = HomeViewModel(moviesRepository)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertThat(state.isLoading).isFalse()
        assertThat(state.feeds).isEmpty()
        assertThat(state.errorMessage).isEqualTo("No internet")
        assertThat(state.errorType).isEqualTo(ErrorType.NETWORK)
    }

    @Test
    fun `select preview and open detail emits navigation effect`() = runTest {
        val movie = sampleMovie(id = 42, title = "Inception")
        val response = MovieListResponse(dates = null, page = 1, movieResults = listOf(movie), totalPages = 1, totalResults = 1)
        whenever(moviesRepository.fetchNowPlayingMovies()).thenReturn(Resource.Success(response))
        whenever(moviesRepository.fetchPopularMovies()).thenReturn(Resource.Success(response))
        whenever(moviesRepository.fetchPopularTvShows()).thenReturn(Resource.Success(response))
        whenever(moviesRepository.fetchTopRatedMovies()).thenReturn(Resource.Success(response))

        val viewModel = HomeViewModel(moviesRepository)
        advanceUntilIdle()

        viewModel.onIntent(HomeIntent.SelectMediaForPreview(movie))
        assertThat(viewModel.uiState.value.selectedMediaForPreview).isEqualTo(movie)

        viewModel.onIntent(HomeIntent.OpenMediaDetail(mediaId = 42, isMovie = true))
        advanceUntilIdle()

        assertThat(viewModel.uiState.value.selectedMediaForPreview).isNull()
        val effect = viewModel.effect.first()
        assertThat(effect).isEqualTo(HomeEffect.NavigateToDetail(mediaId = 42, isMovie = true))
    }

    @Test
    fun `addToWatchlist prompts sign in when logged out`() = runTest {
        val movie = sampleMovie(id = 7, title = "Interstellar")
        val response = MovieListResponse(dates = null, page = 1, movieResults = listOf(movie), totalPages = 1, totalResults = 1)
        whenever(moviesRepository.fetchNowPlayingMovies()).thenReturn(Resource.Success(response))
        whenever(moviesRepository.fetchPopularMovies()).thenReturn(Resource.Success(response))
        whenever(moviesRepository.fetchPopularTvShows()).thenReturn(Resource.Success(response))
        whenever(moviesRepository.fetchTopRatedMovies()).thenReturn(Resource.Success(response))
        whenever(moviesRepository.getSessionId()).thenReturn(flowOf(null))
        whenever(moviesRepository.getAccountId()).thenReturn(flowOf(null))

        val viewModel = HomeViewModel(moviesRepository)
        advanceUntilIdle()

        viewModel.onIntent(HomeIntent.AddToWatchlist(movie))
        advanceUntilIdle()

        val effect = viewModel.effect.first() as HomeEffect.ShowMessage
        assertThat(effect.showLoginAction).isTrue()
    }

    private fun sampleMovie(id: Int, title: String) = MovieResult(
        id = id,
        title = title,
        genreIds = listOf(28),
        originalLanguage = "en",
        overview = "Overview",
        popularity = 10.0,
        voteAverage = 8.4,
        voteCount = 100
    )
}
