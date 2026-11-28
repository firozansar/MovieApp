package info.firozansari.movieapp.presentation.movielist

import info.firozansari.movieapp.domain.responses.MovieResult
import info.firozansari.movieapp.presentation.Config.NEWLY_LAUNCHED
import info.firozansari.movieapp.presentation.Config.POPULAR_MOVIES
import info.firozansari.movieapp.presentation.Config.TOP_RATED_MOVIES
import info.firozansari.movieapp.presentation.Config.TRENDING_MOVIES
import info.firozansari.movieapp.presentation.mvi.UiEffect
import info.firozansari.movieapp.presentation.mvi.UiIntent
import info.firozansari.movieapp.presentation.mvi.UiState

enum class MovieCategory(val label: String) {
    TRENDING(TRENDING_MOVIES),
    POPULAR(POPULAR_MOVIES),
    TOP_RATED(TOP_RATED_MOVIES),
    NOW_PLAYING(NEWLY_LAUNCHED);

    companion object {
        fun fromCategoryName(name: String?): MovieCategory =
            entries.firstOrNull { it.label.equals(name, ignoreCase = true) || it.name.equals(name, ignoreCase = true) }
                ?: TRENDING
    }
}

data class MovieListUiState(
    val selectedCategory: MovieCategory = MovieCategory.TRENDING
) : UiState

sealed interface MovieListIntent : UiIntent {
    data class SelectCategory(val category: MovieCategory) : MovieListIntent
    data class MovieClicked(val movie: MovieResult) : MovieListIntent
}

sealed interface MovieListEffect : UiEffect {
    data class NavigateToMovieDetail(val movieId: Int) : MovieListEffect
}
