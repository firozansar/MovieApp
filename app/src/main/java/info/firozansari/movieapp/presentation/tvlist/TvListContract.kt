package info.firozansari.movieapp.presentation.tvlist

import info.firozansari.movieapp.domain.responses.MovieResult
import info.firozansari.movieapp.presentation.Config.ANIME_SERIES
import info.firozansari.movieapp.presentation.Config.POPULAR_TV_SHOWS
import info.firozansari.movieapp.presentation.Config.TRENDING_TV_SHOWS
import info.firozansari.movieapp.presentation.mvi.UiEffect
import info.firozansari.movieapp.presentation.mvi.UiIntent
import info.firozansari.movieapp.presentation.mvi.UiState

enum class TvCategory(val label: String) {
    TRENDING(TRENDING_TV_SHOWS),
    POPULAR(POPULAR_TV_SHOWS),
    ANIME(ANIME_SERIES);

    companion object {
        fun fromCategoryName(name: String?): TvCategory =
            entries.firstOrNull { it.label.equals(name, ignoreCase = true) || it.name.equals(name, ignoreCase = true) }
                ?: TRENDING
    }
}

data class TvListUiState(
    val selectedCategory: TvCategory = TvCategory.TRENDING
) : UiState

sealed interface TvListIntent : UiIntent {
    data class SelectCategory(val category: TvCategory) : TvListIntent
    data class TvShowClicked(val tvShow: MovieResult) : TvListIntent
}

sealed interface TvListEffect : UiEffect {
    data class NavigateToTvDetail(val tvId: Int) : TvListEffect
}
