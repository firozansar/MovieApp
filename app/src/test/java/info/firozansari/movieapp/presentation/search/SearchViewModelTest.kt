package info.firozansari.movieapp.presentation.search

import com.google.common.truth.Truth.assertThat
import info.firozansari.movieapp.data.repository.MoviesRepository
import info.firozansari.movieapp.domain.responses.MovieListResponse
import info.firozansari.movieapp.domain.responses.MovieResult
import info.firozansari.movieapp.presentation.util.Resource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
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

@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelTest {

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
    fun `fetches trending movies on init`() = runTest {
        val movie = sampleMedia(id = 1, title = "Matrix")
        whenever(moviesRepository.fetchTrendingMovies()).thenReturn(
            Resource.Success(MovieListResponse(null, 1, listOf(movie), 1, 1))
        )

        val viewModel = SearchViewModel(moviesRepository)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertThat(state.isLoadingTrending).isFalse()
        assertThat(state.trendingItems).containsExactly(movie)
    }

    @Test
    fun `debounces search query and updates search results`() = runTest {
        val trending = sampleMedia(id = 1, title = "Matrix")
        val searchHit = sampleMedia(id = 2, title = "Batman")
        whenever(moviesRepository.fetchTrendingMovies()).thenReturn(
            Resource.Success(MovieListResponse(null, 1, listOf(trending), 1, 1))
        )
        whenever(moviesRepository.fetchSearchedMovies("Batman")).thenReturn(
            Resource.Success(MovieListResponse(null, 1, listOf(searchHit), 1, 1))
        )

        val viewModel = SearchViewModel(moviesRepository)
        advanceUntilIdle()

        viewModel.onIntent(SearchIntent.QueryChanged("Batman"))
        advanceTimeBy(SearchViewModel.SEARCH_DEBOUNCE_MS + 50)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertThat(state.query).isEqualTo("Batman")
        assertThat(state.isSearching).isFalse()
        assertThat(state.hasSearched).isTrue()
        assertThat(state.searchResults).containsExactly(searchHit)
    }

    @Test
    fun `switching tab to TV shows fetches trending TV when query is empty`() = runTest {
        val tvShow = sampleMedia(id = 10, title = null, tvName = "Dark")
        whenever(moviesRepository.fetchTrendingMovies()).thenReturn(
            Resource.Success(MovieListResponse(null, 1, emptyList(), 1, 0))
        )
        whenever(moviesRepository.fetchTrendingTvShows()).thenReturn(
            Resource.Success(MovieListResponse(null, 1, listOf(tvShow), 1, 1))
        )

        val viewModel = SearchViewModel(moviesRepository)
        advanceUntilIdle()

        viewModel.onIntent(SearchIntent.SelectMediaType(SearchMediaType.TV_SHOWS))
        advanceUntilIdle()

        verify(moviesRepository).fetchTrendingTvShows()
        assertThat(viewModel.uiState.value.mediaType).isEqualTo(SearchMediaType.TV_SHOWS)
        assertThat(viewModel.uiState.value.trendingItems).containsExactly(tvShow)
    }

    @Test
    fun `clear query resets search state`() = runTest {
        whenever(moviesRepository.fetchTrendingMovies()).thenReturn(
            Resource.Success(MovieListResponse(null, 1, emptyList(), 1, 0))
        )
        whenever(moviesRepository.fetchSearchedMovies("Avatar")).thenReturn(
            Resource.Success(MovieListResponse(null, 1, listOf(sampleMedia(3, "Avatar")), 1, 1))
        )

        val viewModel = SearchViewModel(moviesRepository)
        advanceUntilIdle()

        viewModel.onIntent(SearchIntent.QueryChanged("Avatar"))
        advanceUntilIdle()
        viewModel.onIntent(SearchIntent.ClearQuery)
        advanceUntilIdle()

        assertThat(viewModel.uiState.value.query).isEmpty()
        assertThat(viewModel.uiState.value.searchResults).isEmpty()
        assertThat(viewModel.uiState.value.hasSearched).isFalse()
    }

    private fun sampleMedia(id: Int, title: String?, tvName: String? = null) = MovieResult(
        id = id,
        title = title,
        tvShowName = tvName,
        genreIds = listOf(18),
        originalLanguage = "en",
        overview = "Overview",
        popularity = 25.0,
        voteAverage = 8.0,
        voteCount = 200
    )
}
