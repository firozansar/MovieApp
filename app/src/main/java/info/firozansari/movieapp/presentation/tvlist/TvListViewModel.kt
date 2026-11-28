package info.firozansari.movieapp.presentation.tvlist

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
class TvListViewModel @Inject constructor(
    private val movieRepo: MoviesRepository,
    savedStateHandle: SavedStateHandle
) : MviViewModel<TvListUiState, TvListIntent, TvListEffect>(
    initialState = TvListUiState(
        selectedCategory = TvCategory.fromCategoryName(savedStateHandle.get<String>("category"))
    )
) {

    val pagedTvShows: Flow<PagingData<MovieResult>> = uiState
        .map { it.selectedCategory }
        .distinctUntilChanged()
        .flatMapLatest { category ->
            when (category) {
                TvCategory.TRENDING -> movieRepo.fetchTrendingTvShowsPaging()
                TvCategory.POPULAR -> movieRepo.fetchPopularTvShowsPaging()
                TvCategory.ANIME -> movieRepo.fetchAnimeSeriesPaging()
            }
        }
        .cachedIn(viewModelScope)

    override fun handleIntent(intent: TvListIntent) {
        when (intent) {
            is TvListIntent.SelectCategory -> {
                setState { copy(selectedCategory = intent.category) }
            }

            is TvListIntent.TvShowClicked -> {
                sendEffect { TvListEffect.NavigateToTvDetail(intent.tvShow.id) }
            }
        }
    }
}
