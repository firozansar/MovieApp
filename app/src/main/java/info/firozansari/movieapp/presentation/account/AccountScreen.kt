package info.firozansari.movieapp.presentation.account

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import info.firozansari.movieapp.BuildConfig
import info.firozansari.movieapp.domain.responses.MovieResult
import info.firozansari.movieapp.presentation.Config.TMDB_POSTER_IMAGE_BASE_URL_W342
import info.firozansari.movieapp.presentation.ui.components.FullScreenLoading
import info.firozansari.movieapp.presentation.ui.components.MediaPreviewBottomSheet
import info.firozansari.movieapp.presentation.ui.components.RatingBadge
import info.firozansari.movieapp.presentation.ui.components.displayTitle
import info.firozansari.movieapp.presentation.ui.components.formatRating
import info.firozansari.movieapp.presentation.ui.theme.BrandPrimary
import info.firozansari.movieapp.presentation.ui.theme.DividerColor
import info.firozansari.movieapp.presentation.ui.theme.HeartRed
import info.firozansari.movieapp.presentation.ui.theme.SurfaceBlack
import info.firozansari.movieapp.presentation.ui.theme.SurfaceCard
import info.firozansari.movieapp.presentation.ui.theme.TextPrimary
import info.firozansari.movieapp.presentation.ui.theme.TextSecondary

@Composable
fun AccountRoute(
    onLaunchAuthFlow: () -> Unit,
    onNavigateToDetail: (mediaId: Int, isMovie: Boolean) -> Unit,
    viewModel: AccountViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.effect.collect { effect ->
            when (effect) {
                AccountEffect.LaunchAuthFlow -> onLaunchAuthFlow()
                is AccountEffect.NavigateToDetail -> onNavigateToDetail(effect.mediaId, effect.isMovie)
                is AccountEffect.ShowMessage -> snackbarHostState.showSnackbar(effect.message)
            }
        }
    }

    AccountScreen(
        state = state,
        snackbarHostState = snackbarHostState,
        onIntent = viewModel::onIntent
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountScreen(
    state: AccountUiState,
    snackbarHostState: SnackbarHostState,
    onIntent: (AccountIntent) -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = "Account", style = MaterialTheme.typography.titleLarge) },
                actions = {
                    if (state.isLoggedIn) {
                        IconButton(onClick = { onIntent(AccountIntent.LogoutClicked) }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = "Log out",
                                tint = TextPrimary
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = SurfaceBlack,
                    titleContentColor = TextPrimary
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = SurfaceBlack
    ) { innerPadding ->
        when {
            state.isCheckingSession -> FullScreenLoading(modifier = Modifier.padding(innerPadding))

            !state.isLoggedIn -> {
                NotSignedInView(
                    onSignInClick = { onIntent(AccountIntent.SignInClicked) },
                    modifier = Modifier.padding(innerPadding)
                )
            }

            else -> {
                LazyColumn(
                    contentPadding = PaddingValues(
                        top = innerPadding.calculateTopPadding() + 8.dp,
                        bottom = innerPadding.calculateBottomPadding() + 28.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item(key = "profile_header") {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(SurfaceCard)
                                .padding(16.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AccountCircle,
                                contentDescription = null,
                                tint = BrandPrimary,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = state.username.ifBlank { "TMDB User" },
                                    style = MaterialTheme.typography.titleLarge
                                )
                                Text(
                                    text = "Connected with TMDB",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }

                    item(key = "watchlist_section") {
                        AccountMediaSection(
                            title = "Watchlist",
                            items = state.filteredWatchlist,
                            isLoading = state.isWatchlistLoading,
                            selectedFilter = state.watchlistFilter,
                            emptyMessage = "Your watchlist is empty.",
                            keyPrefix = "watchlist",
                            deletingKeys = state.deletingKeys,
                            showUserRating = false,
                            onFilterSelected = { onIntent(AccountIntent.SelectWatchlistFilter(it)) },
                            onItemClick = { onIntent(AccountIntent.SelectMediaForPreview(it)) },
                            onDeleteClick = { onIntent(AccountIntent.RemoveFromWatchlist(it)) }
                        )
                    }

                    item(key = "ratings_section") {
                        AccountMediaSection(
                            title = "Rated",
                            items = state.filteredRatings,
                            isLoading = state.isRatingsLoading,
                            selectedFilter = state.ratingsFilter,
                            emptyMessage = "You haven't rated anything yet.",
                            keyPrefix = "rating",
                            deletingKeys = state.deletingKeys,
                            showUserRating = true,
                            onFilterSelected = { onIntent(AccountIntent.SelectRatingsFilter(it)) },
                            onItemClick = { onIntent(AccountIntent.SelectMediaForPreview(it)) },
                            onDeleteClick = { onIntent(AccountIntent.DeleteRating(it)) }
                        )
                    }

                    item(key = "favourites_section") {
                        AccountMediaSection(
                            title = "Favourites",
                            items = state.filteredFavourites,
                            isLoading = state.isFavouritesLoading,
                            selectedFilter = state.favouritesFilter,
                            emptyMessage = "No favourites added yet.",
                            keyPrefix = "favourite",
                            deletingKeys = state.deletingKeys,
                            showUserRating = false,
                            onFilterSelected = { onIntent(AccountIntent.SelectFavouritesFilter(it)) },
                            onItemClick = { onIntent(AccountIntent.SelectMediaForPreview(it)) },
                            onDeleteClick = { onIntent(AccountIntent.RemoveFromFavourites(it)) }
                        )
                    }

                    item(key = "footer") {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            HorizontalDivider(color = DividerColor)
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Data provided by The Movie Database (TMDB)",
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Version ${BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }
        }

        state.selectedMediaForPreview?.let { media ->
            MediaPreviewBottomSheet(
                media = media,
                onDismiss = { onIntent(AccountIntent.DismissMediaPreview) },
                onPlayClick = { id, isMovie ->
                    onIntent(AccountIntent.OpenMediaDetail(id, isMovie))
                },
                onAddToWatchlistClick = { onIntent(AccountIntent.DismissMediaPreview) }
            )
        }
    }
}

@Composable
private fun NotSignedInView(
    onSignInClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .fillMaxSize()
            .padding(28.dp)
    ) {
        Icon(
            imageVector = Icons.Default.AccountCircle,
            contentDescription = null,
            tint = BrandPrimary,
            modifier = Modifier.size(84.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Sign in to TMDB",
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Sign in to maintain your own movie & TV lists, favourites, and ratings.",
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(24.dp))
        Button(
            onClick = onSignInClick,
            colors = ButtonDefaults.buttonColors(containerColor = BrandPrimary),
            modifier = Modifier.fillMaxWidth(0.7f)
        ) {
            Text("Sign In")
        }
    }
}

@Composable
private fun AccountMediaSection(
    title: String,
    items: List<MovieResult>,
    isLoading: Boolean,
    selectedFilter: AccountMediaFilter,
    emptyMessage: String,
    keyPrefix: String,
    deletingKeys: Set<String>,
    showUserRating: Boolean,
    onFilterSelected: (AccountMediaFilter) -> Unit,
    onItemClick: (MovieResult) -> Unit,
    onDeleteClick: (MovieResult) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                AccountMediaFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = selectedFilter == filter,
                        onClick = { onFilterSelected(filter) },
                        label = { Text(filter.label, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BrandPrimary,
                            selectedLabelColor = Color.White,
                            containerColor = SurfaceCard,
                            labelColor = TextSecondary
                        )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        when {
            isLoading -> {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                ) {
                    CircularProgressIndicator(color = BrandPrimary, modifier = Modifier.size(28.dp))
                }
            }

            items.isEmpty() -> {
                Text(
                    text = emptyMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                )
            }

            else -> {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(items = items, key = { "${keyPrefix}_${it.id}" }) { media ->
                        val isDeleting = "${keyPrefix}_${media.id}" in deletingKeys
                        Box(
                            modifier = Modifier
                                .width(120.dp)
                                .aspectRatio(0.67f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(SurfaceCard)
                                .clickable { onItemClick(media) }
                        ) {
                            AsyncImage(
                                model = media.posterPath?.let { TMDB_POSTER_IMAGE_BASE_URL_W342 + it },
                                contentDescription = media.displayTitle(),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            val ratingText = if (showUserRating && media.ratingByYou != null) {
                                "${media.ratingByYou}/10"
                            } else {
                                formatRating(media.voteAverage)
                            }
                            RatingBadge(
                                rating = ratingText,
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(6.dp)
                            )
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp)
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.72f))
                                    .clickable(enabled = !isDeleting) { onDeleteClick(media) }
                            ) {
                                if (isDeleting) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(16.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.DeleteOutline,
                                        contentDescription = "Remove",
                                        tint = HeartRed,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
