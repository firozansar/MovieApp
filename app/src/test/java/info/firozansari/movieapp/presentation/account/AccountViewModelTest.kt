package info.firozansari.movieapp.presentation.account

import com.google.common.truth.Truth.assertThat
import info.firozansari.movieapp.data.repository.AuthRepository
import info.firozansari.movieapp.data.repository.MoviesRepository
import info.firozansari.movieapp.domain.responses.MovieListResponse
import info.firozansari.movieapp.domain.responses.MovieResult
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
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import retrofit2.Response

@OptIn(ExperimentalCoroutinesApi::class)
class AccountViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var authRepo: AuthRepository
    private lateinit var moviesRepo: MoviesRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        authRepo = mock()
        moviesRepo = mock()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `shows logged out state when session is absent`() = runTest {
        whenever(authRepo.getSessionId()).thenReturn(flowOf(null))

        val viewModel = AccountViewModel(authRepo, moviesRepo)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertThat(state.isCheckingSession).isFalse()
        assertThat(state.isLoggedIn).isFalse()
    }

    @Test
    fun `loads account lists and filters movies vs tv shows`() = runTest {
        val movie = MovieResult(
            id = 1,
            title = "Oppenheimer",
            genreIds = listOf(18),
            originalLanguage = "en",
            overview = "",
            popularity = 50.0,
            voteAverage = 8.3,
            voteCount = 100
        )
        val tv = MovieResult(
            id = 2,
            title = null,
            tvShowName = "Severance",
            genreIds = listOf(18),
            originalLanguage = "en",
            overview = "",
            popularity = 50.0,
            voteAverage = 8.7,
            voteCount = 100
        )
        val movieResp = Response.success(MovieListResponse(null, 1, listOf(movie), 1, 1))
        val tvResp = Response.success(MovieListResponse(null, 1, listOf(tv), 1, 1))

        whenever(authRepo.getSessionId()).thenReturn(flowOf("sid"))
        whenever(authRepo.getAccountId()).thenReturn(flowOf(99))
        whenever(authRepo.getUserName()).thenReturn(flowOf("firoz"))
        whenever(authRepo.getMoviesWatchList(99, "sid")).thenReturn(flowOf(movieResp))
        whenever(authRepo.getTvShowsWatchList(99, "sid")).thenReturn(flowOf(tvResp))
        whenever(authRepo.getRatedMovies(99, "sid")).thenReturn(flowOf(movieResp))
        whenever(authRepo.getRatedTvShows(99, "sid")).thenReturn(flowOf(tvResp))
        whenever(authRepo.getFavouriteMovies(99, "sid")).thenReturn(flowOf(movieResp))
        whenever(authRepo.getFavouriteTvShows(99, "sid")).thenReturn(flowOf(tvResp))

        val viewModel = AccountViewModel(authRepo, moviesRepo)
        advanceUntilIdle()

        assertThat(viewModel.uiState.value.isLoggedIn).isTrue()
        assertThat(viewModel.uiState.value.username).isEqualTo("firoz")
        assertThat(viewModel.uiState.value.filteredWatchlist).containsExactly(movie, tv)

        viewModel.onIntent(AccountIntent.SelectWatchlistFilter(AccountMediaFilter.MOVIES))
        assertThat(viewModel.uiState.value.filteredWatchlist).containsExactly(movie)

        viewModel.onIntent(AccountIntent.SelectWatchlistFilter(AccountMediaFilter.TV_SHOWS))
        assertThat(viewModel.uiState.value.filteredWatchlist).containsExactly(tv)

        viewModel.onIntent(AccountIntent.LogoutClicked)
        advanceUntilIdle()
        verify(authRepo).clearSessionPrefs()
        assertThat(viewModel.uiState.value.isLoggedIn).isFalse()
        assertThat(viewModel.effect.first()).isEqualTo(AccountEffect.ShowMessage("Successfully logged out"))
    }
}
