package info.firozansari.movieapp.presentation.detail

import info.firozansari.movieapp.domain.responses.Cast
import info.firozansari.movieapp.domain.responses.Episode
import info.firozansari.movieapp.domain.responses.MovieResult
import info.firozansari.movieapp.domain.responses.Season
import info.firozansari.movieapp.domain.responses.VideoResult
import info.firozansari.movieapp.presentation.mvi.UiEffect
import info.firozansari.movieapp.presentation.mvi.UiIntent
import info.firozansari.movieapp.presentation.mvi.UiState
import info.firozansari.movieapp.presentation.util.ErrorType

enum class DetailTab(val label: String) {
    RECOMMENDATIONS("Recommendations"),
    SIMILAR("More Like This")
}

data class MediaDetailUiState(
    val mediaId: Int = 0,
    val isMovie: Boolean = true,
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val errorType: ErrorType? = null,
    val title: String = "",
    val overview: String = "",
    val releaseDate: String? = null,
    val rating: Double = 0.0,
    val runtimeMinutes: Int? = null,
    val genres: List<String> = emptyList(),
    val backdropPath: String? = null,
    val imdbId: String? = null,
    val activeVideoKey: String? = null,
    val moreVideos: List<VideoResult> = emptyList(),
    val watchProviderUrl: String? = null,
    val cast: List<Cast> = emptyList(),
    val seasons: List<Season> = emptyList(),
    val selectedSeasonNumber: Int = 1,
    val episodes: List<Episode> = emptyList(),
    val isEpisodesLoading: Boolean = false,
    val recommendations: List<MovieResult> = emptyList(),
    val similar: List<MovieResult> = emptyList(),
    val selectedTab: DetailTab = DetailTab.RECOMMENDATIONS,
    val isOverviewExpanded: Boolean = false,
    val showSeasonPicker: Boolean = false,
    val showRatingDialog: Boolean = false,
    val isSubmittingRating: Boolean = false,
    val selectedMediaForPreview: MovieResult? = null
) : UiState

sealed interface MediaDetailIntent : UiIntent {
    data object Retry : MediaDetailIntent
    data object BackClicked : MediaDetailIntent
    data object ToggleOverviewExpanded : MediaDetailIntent
    data class SelectTab(val tab: DetailTab) : MediaDetailIntent
    data class SelectVideo(val videoKey: String) : MediaDetailIntent
    data object OpenSeasonPicker : MediaDetailIntent
    data object DismissSeasonPicker : MediaDetailIntent
    data class SelectSeason(val seasonNumber: Int) : MediaDetailIntent
    data object AddToWatchlist : MediaDetailIntent
    data object AddToFavourites : MediaDetailIntent
    data object OpenRatingDialog : MediaDetailIntent
    data object DismissRatingDialog : MediaDetailIntent
    data class SubmitRating(val ratingOutOfTen: Float) : MediaDetailIntent
    data object OpenWatchProviders : MediaDetailIntent
    data object OpenOnImdb : MediaDetailIntent
    data object OpenOnYoutube : MediaDetailIntent
    data class SelectRelatedForPreview(val media: MovieResult) : MediaDetailIntent
    data object DismissMediaPreview : MediaDetailIntent
    data class OpenRelatedDetail(val mediaId: Int, val isMovie: Boolean) : MediaDetailIntent
}

sealed interface MediaDetailEffect : UiEffect {
    data object NavigateBack : MediaDetailEffect
    data class NavigateToDetail(val mediaId: Int, val isMovie: Boolean) : MediaDetailEffect
    data class OpenExternalUrl(val url: String) : MediaDetailEffect
    data class ShowMessage(val message: String) : MediaDetailEffect
}
