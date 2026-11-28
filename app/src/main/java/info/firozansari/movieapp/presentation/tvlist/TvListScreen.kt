package info.firozansari.movieapp.presentation.tvlist

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import info.firozansari.movieapp.domain.responses.MovieResult
import info.firozansari.movieapp.presentation.ui.components.ErrorStateView
import info.firozansari.movieapp.presentation.ui.components.FullScreenLoading
import info.firozansari.movieapp.presentation.ui.components.MediaPosterCard
import info.firozansari.movieapp.presentation.ui.components.resolveErrorType
import info.firozansari.movieapp.presentation.ui.theme.BrandPrimary
import info.firozansari.movieapp.presentation.ui.theme.SurfaceBlack
import info.firozansari.movieapp.presentation.ui.theme.SurfaceCard
import info.firozansari.movieapp.presentation.ui.theme.TextPrimary
import info.firozansari.movieapp.presentation.ui.theme.TextSecondary
import info.firozansari.movieapp.presentation.util.ErrorType

@Composable
fun TvListRoute(
    onNavigateToTvDetail: (tvId: Int) -> Unit,
    viewModel: TvListViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val pagedTvShows = viewModel.pagedTvShows.collectAsLazyPagingItems()

    LaunchedEffect(Unit) {
        viewModel.effect.collect { effect ->
            when (effect) {
                is TvListEffect.NavigateToTvDetail -> onNavigateToTvDetail(effect.tvId)
            }
        }
    }

    TvListScreen(
        state = state,
        pagedTvShows = pagedTvShows,
        onIntent = viewModel::onIntent
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TvListScreen(
    state: TvListUiState,
    pagedTvShows: LazyPagingItems<MovieResult>,
    onIntent: (TvListIntent) -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = "TV Shows", style = MaterialTheme.typography.titleLarge) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = SurfaceBlack,
                    titleContentColor = TextPrimary
                )
            )
        },
        containerColor = SurfaceBlack
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(TvCategory.entries) { category ->
                    val selected = category == state.selectedCategory
                    FilterChip(
                        selected = selected,
                        onClick = { onIntent(TvListIntent.SelectCategory(category)) },
                        label = { Text(category.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BrandPrimary,
                            selectedLabelColor = Color.White,
                            containerColor = SurfaceCard,
                            labelColor = TextSecondary
                        )
                    )
                }
            }

            when (val refreshState = pagedTvShows.loadState.refresh) {
                is LoadState.Loading -> FullScreenLoading()
                is LoadState.Error -> {
                    val errorType = resolveErrorType(refreshState.error)
                    ErrorStateView(
                        title = if (errorType == ErrorType.NETWORK) "Connection Error" else "Oops.. Something went wrong",
                        description = if (errorType == ErrorType.NETWORK) {
                            "Please check your internet connection"
                        } else {
                            "Please try again"
                        },
                        isNetworkError = errorType == ErrorType.NETWORK,
                        onRetry = { pagedTvShows.retry() }
                    )
                }
                is LoadState.NotLoading -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        contentPadding = PaddingValues(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(
                            count = pagedTvShows.itemCount,
                            key = { index -> "${state.selectedCategory.name}_${pagedTvShows.peek(index)?.id ?: index}_$index" }
                        ) { index ->
                            pagedTvShows[index]?.let { show ->
                                MediaPosterCard(
                                    movie = show,
                                    onClick = { onIntent(TvListIntent.TvShowClicked(show)) }
                                )
                            }
                        }

                        when (pagedTvShows.loadState.append) {
                            is LoadState.Loading -> {
                                item(span = { GridItemSpan(2) }) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp)
                                    ) {
                                        CircularProgressIndicator(color = BrandPrimary)
                                    }
                                }
                            }
                            is LoadState.Error -> {
                                item(span = { GridItemSpan(2) }) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp)
                                    ) {
                                        TextButton(onClick = { pagedTvShows.retry() }) {
                                            Text("Failed to load more. Tap to retry", color = BrandPrimary)
                                        }
                                    }
                                }
                            }
                            is LoadState.NotLoading -> Unit
                        }
                    }
                }
            }
        }
    }
}
