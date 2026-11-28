package info.firozansari.movieapp.presentation.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import info.firozansari.movieapp.data.api.response.HomeFeed
import info.firozansari.movieapp.domain.responses.MovieResult
import info.firozansari.movieapp.presentation.Config.TMDB_IMAGE_BASE_URL_W780
import info.firozansari.movieapp.presentation.ui.components.ErrorStateView
import info.firozansari.movieapp.presentation.ui.components.FullScreenLoading
import info.firozansari.movieapp.presentation.ui.components.MediaPosterCard
import info.firozansari.movieapp.presentation.ui.components.MediaPreviewBottomSheet
import info.firozansari.movieapp.presentation.ui.components.displayTitle
import info.firozansari.movieapp.presentation.ui.components.isMovieMedia
import info.firozansari.movieapp.presentation.ui.theme.BrandPrimary
import info.firozansari.movieapp.presentation.ui.theme.SurfaceBlack
import info.firozansari.movieapp.presentation.ui.theme.TextPrimary
import info.firozansari.movieapp.presentation.ui.theme.TextSecondary
import info.firozansari.movieapp.presentation.util.ErrorType
import info.firozansari.movieapp.presentation.util.Helpers

@Composable
fun HomeRoute(
    onNavigateToDetail: (mediaId: Int, isMovie: Boolean) -> Unit,
    onNavigateToCategory: (category: String) -> Unit,
    onNavigateToAccount: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.effect.collect { effect ->
            when (effect) {
                is HomeEffect.NavigateToDetail -> onNavigateToDetail(effect.mediaId, effect.isMovie)
                is HomeEffect.NavigateToCategory -> onNavigateToCategory(effect.category)
                is HomeEffect.ShowMessage -> {
                    val result = snackbarHostState.showSnackbar(
                        message = effect.message,
                        actionLabel = if (effect.showLoginAction) "Sign In" else null,
                        duration = SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed && effect.showLoginAction) {
                        onNavigateToAccount()
                    }
                }
            }
        }
    }

    HomeScreen(
        state = state,
        snackbarHostState = snackbarHostState,
        onIntent = viewModel::onIntent
    )
}

@Composable
fun HomeScreen(
    state: HomeUiState,
    snackbarHostState: SnackbarHostState,
    onIntent: (HomeIntent) -> Unit
) {
    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = SurfaceBlack
    ) { innerPadding ->
        when {
            state.isLoading -> FullScreenLoading(modifier = Modifier.padding(innerPadding))

            state.errorMessage != null && state.feeds.isEmpty() -> {
                ErrorStateView(
                    title = if (state.errorType == ErrorType.NETWORK) "Connection Error" else "Oops... Something went wrong",
                    description = state.errorMessage,
                    isNetworkError = state.errorType == ErrorType.NETWORK,
                    onRetry = { onIntent(HomeIntent.Retry) },
                    modifier = Modifier.padding(innerPadding)
                )
            }

            else -> {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = innerPadding.calculateBottomPadding() + 24.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    state.bannerMovie?.let { banner ->
                        item(key = "hero_banner") {
                            HeroBannerSection(
                                movie = banner,
                                onPlayClick = {
                                    onIntent(HomeIntent.OpenMediaDetail(banner.id, banner.isMovieMedia()))
                                },
                                onInfoClick = {
                                    onIntent(HomeIntent.SelectMediaForPreview(banner))
                                },
                                onAddToListClick = {
                                    onIntent(HomeIntent.AddToWatchlist(banner))
                                }
                            )
                        }
                    }

                    items(items = state.feeds, key = { it.title }) { feed ->
                        HomeFeedRow(
                            feed = feed,
                            onPosterClick = { onIntent(HomeIntent.SelectMediaForPreview(it)) },
                            onSeeAllClick = { onIntent(HomeIntent.SeeAllCategory(feed.title)) }
                        )
                    }
                }
            }
        }

        state.selectedMediaForPreview?.let { media ->
            MediaPreviewBottomSheet(
                media = media,
                onDismiss = { onIntent(HomeIntent.DismissMediaPreview) },
                onPlayClick = { id, isMovie -> onIntent(HomeIntent.OpenMediaDetail(id, isMovie)) },
                onAddToWatchlistClick = { onIntent(HomeIntent.AddToWatchlist(it)) }
            )
        }
    }
}

@Composable
private fun HeroBannerSection(
    movie: MovieResult,
    onPlayClick: () -> Unit,
    onInfoClick: () -> Unit,
    onAddToListClick: () -> Unit
) {
    val genres = remember(movie.genreIds) {
        Helpers.getMovieGenreListFromIds(movie.genreIds).joinToString("  •  ") { it.name }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(440.dp)
    ) {
        AsyncImage(
            model = (movie.posterPath ?: movie.backdropPath)?.let { TMDB_IMAGE_BASE_URL_W780 + it },
            contentDescription = movie.displayTitle(),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.45f),
                            Color.Transparent,
                            SurfaceBlack.copy(alpha = 0.85f),
                            SurfaceBlack
                        )
                    )
                )
        )
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp)
        ) {
            Text(
                text = movie.displayTitle(),
                style = MaterialTheme.typography.headlineLarge,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (genres.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = genres,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(onClick = onAddToListClick) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("My List")
                }
                Button(
                    onClick = onPlayClick,
                    colors = ButtonDefaults.buttonColors(containerColor = BrandPrimary)
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Play")
                }
                OutlinedButton(onClick = onInfoClick) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Info")
                }
            }
        }
    }
}

@Composable
private fun HomeFeedRow(
    feed: HomeFeed,
    onPosterClick: (MovieResult) -> Unit,
    onSeeAllClick: () -> Unit
) {
    Column(modifier = Modifier.padding(top = 12.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Text(
                text = feed.title,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
            TextButton(onClick = onSeeAllClick) {
                Text(text = "See All", color = BrandPrimary)
            }
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(items = feed.list, key = { "${feed.title}_${it.id}" }) { media ->
                MediaPosterCard(
                    movie = media,
                    onClick = { onPosterClick(media) },
                    modifier = Modifier.width(122.dp)
                )
            }
        }
    }
}
