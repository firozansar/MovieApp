package info.firozansari.movieapp.presentation.movielist

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import dagger.hilt.android.lifecycle.HiltViewModel
import info.firozansari.movieapp.data.repository.MoviesRepository
import info.firozansari.movieapp.domain.responses.MovieResult
import info.firozansari.movieapp.presentation.mvi.MviViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class MovieListViewModel @Inject constructor(
    private val movieRepo: MoviesRepository,
    savedStateHandle: SavedStateHandle
) : MviViewModel<MovieListUiState, MovieListIntent, MovieListEffect>(
    initialState = MovieListUiState(
        selectedCategory = MovieCategory.fromCategoryName(savedStateHandle.get<String>("category"))
    )
) {

    val pagedMovies: Flow<PagingData<MovieResult>> = uiState
        .map { it.selectedCategory }
        .distinctUntilChanged()
        .flatMapLatest { category ->
            when (category) {
                MovieCategory.TRENDING -> movieRepo.fetchTrendingMoviesPaging()
                MovieCategory.POPULAR -> movieRepo.fetchPopularMoviesPaging()
                MovieCategory.TOP_RATED -> movieRepo.fetchTopRatedMoviesPaging()
                MovieCategory.NOW_PLAYING -> movieRepo.fetchNowPlayingMoviesPaging()
            }
        }
        .cachedIn(viewModelScope)

    override fun handleIntent(intent: MovieListIntent) {
        when (intent) {
            is MovieListIntent.SelectCategory -> {
                setState { copy(selectedCategory = intent.category) }
            }

            is MovieListIntent.MovieClicked -> {
                sendEffect { MovieListEffect.NavigateToMovieDetail(intent.movie.id) }
            }
        }
    }
}
