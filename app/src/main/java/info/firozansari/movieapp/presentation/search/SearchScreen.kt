package info.firozansari.movieapp.presentation.search

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import info.firozansari.movieapp.domain.responses.MovieResult
import info.firozansari.movieapp.presentation.Config.TMDB_IMAGE_BASE_URL_W500
import info.firozansari.movieapp.presentation.ui.components.ErrorStateView
import info.firozansari.movieapp.presentation.ui.components.FullScreenLoading
import info.firozansari.movieapp.presentation.ui.components.MediaPosterCard
import info.firozansari.movieapp.presentation.ui.components.MediaPreviewBottomSheet
import info.firozansari.movieapp.presentation.ui.components.RatingBadge
import info.firozansari.movieapp.presentation.ui.components.displayReleaseDate
import info.firozansari.movieapp.presentation.ui.components.displayTitle
import info.firozansari.movieapp.presentation.ui.components.formatRating
import info.firozansari.movieapp.presentation.ui.components.formatReleaseYear
import info.firozansari.movieapp.presentation.ui.theme.BrandPrimary
import info.firozansari.movieapp.presentation.ui.theme.DividerColor
import info.firozansari.movieapp.presentation.ui.theme.SurfaceBlack
import info.firozansari.movieapp.presentation.ui.theme.SurfaceCard
import info.firozansari.movieapp.presentation.ui.theme.TextPrimary
import info.firozansari.movieapp.presentation.ui.theme.TextSecondary
import info.firozansari.movieapp.presentation.util.ErrorType

@Composable
fun SearchRoute(
    onNavigateToDetail: (mediaId: Int, isMovie: Boolean) -> Unit,
    onNavigateToAccount: () -> Unit,
    viewModel: SearchViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.effect.collect { effect ->
            when (effect) {
                is SearchEffect.NavigateToDetail -> onNavigateToDetail(effect.mediaId, effect.isMovie)
                is SearchEffect.ShowMessage -> {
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

    SearchScreen(
        state = state,
        snackbarHostState = snackbarHostState,
        onIntent = viewModel::onIntent
    )
}

@Composable
fun SearchScreen(
    state: SearchUiState,
    snackbarHostState: SnackbarHostState,
    onIntent: (SearchIntent) -> Unit
) {
    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = SurfaceBlack
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            OutlinedTextField(
                value = state.query,
                onValueChange = { onIntent(SearchIntent.QueryChanged(it)) },
                placeholder = { Text("Search movies or TV shows...", color = TextSecondary) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = TextSecondary
                    )
                },
                trailingIcon = {
                    if (state.query.isNotEmpty()) {
                        IconButton(onClick = { onIntent(SearchIntent.ClearQuery) }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Clear search",
                                tint = TextPrimary
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = BrandPrimary,
                    unfocusedBorderColor = DividerColor,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    focusedContainerColor = SurfaceCard,
                    unfocusedContainerColor = SurfaceCard
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Text(
                    text = if (state.isShowingSearchResults) "Search Results" else "Top Searches",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                TabRow(
                    selectedTabIndex = state.mediaType.ordinal,
                    containerColor = Color.Transparent,
                    contentColor = BrandPrimary,
                    divider = {},
                    indicator = { tabPositions ->
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[state.mediaType.ordinal]),
                            color = BrandPrimary
                        )
                    },
                    modifier = Modifier.width(190.dp)
                ) {
                    SearchMediaType.entries.forEach { tabType ->
                        Tab(
                            selected = state.mediaType == tabType,
                            onClick = { onIntent(SearchIntent.SelectMediaType(tabType)) },
                            text = {
                                Text(
                                    text = tabType.label,
                                    color = if (state.mediaType == tabType) BrandPrimary else TextSecondary,
                                    maxLines = 1
                                )
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            when {
                state.isSearching || (!state.isShowingSearchResults && state.isLoadingTrending) -> {
                    FullScreenLoading()
                }

                state.errorMessage != null -> {
                    ErrorStateView(
                        title = if (state.errorType == ErrorType.NETWORK) "Connection Error" else "Oops...",
                        description = state.errorMessage,
                        isNetworkError = state.errorType == ErrorType.NETWORK,
                        onRetry = { onIntent(SearchIntent.Retry) }
                    )
                }

                state.isShowingSearchResults -> {
                    if (state.hasSearched && state.searchResults.isEmpty()) {
                        EmptySearchResultsView()
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(3),
                            contentPadding = PaddingValues(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(items = state.searchResults, key = { it.id }) { media ->
                                MediaPosterCard(
                                    movie = media,
                                    onClick = { onIntent(SearchIntent.SelectMediaForPreview(media)) }
                                )
                            }
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(items = state.trendingItems, key = { it.id }) { media ->
                            TopSearchRow(
                                media = media,
                                onClick = { onIntent(SearchIntent.SelectMediaForPreview(media)) }
                            )
                        }
                    }
                }
            }
        }

        state.selectedMediaForPreview?.let { media ->
            MediaPreviewBottomSheet(
                media = media,
                onDismiss = { onIntent(SearchIntent.DismissMediaPreview) },
                onPlayClick = { id, isMovie ->
                    onIntent(SearchIntent.OpenMediaDetail(id, isMovie))
                },
                onAddToWatchlistClick = { onIntent(SearchIntent.AddToWatchlist(it)) }
            )
        }
    }
}

@Composable
private fun TopSearchRow(
    media: MovieResult,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(SurfaceCard)
            .clickable(onClick = onClick)
            .padding(8.dp)
    ) {
        AsyncImage(
            model = (media.backdropPath ?: media.posterPath)?.let { TMDB_IMAGE_BASE_URL_W500 + it },
            contentDescription = media.displayTitle(),
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .width(120.dp)
                .height(72.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(SurfaceBlack)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = media.displayTitle(),
                style = MaterialTheme.typography.titleSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = formatReleaseYear(media.displayReleaseDate()),
                    style = MaterialTheme.typography.labelSmall
                )
                RatingBadge(rating = formatRating(media.voteAverage))
            }
        }
        Icon(
            imageVector = Icons.Default.PlayCircleOutline,
            contentDescription = "Preview",
            tint = TextPrimary,
            modifier = Modifier
                .padding(horizontal = 8.dp)
                .size(28.dp)
        )
    }
}

@Composable
private fun EmptySearchResultsView() {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Outlined.SearchOff,
                contentDescription = null,
                tint = TextSecondary,
                modifier = Modifier.size(64.dp)
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Oops... no results found!",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Try searching with a different title or switch tabs.",
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}
