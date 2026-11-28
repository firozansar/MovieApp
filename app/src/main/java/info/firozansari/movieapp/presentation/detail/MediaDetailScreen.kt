package info.firozansari.movieapp.presentation.detail

import androidx.browser.customtabs.CustomTabsIntent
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.net.toUri
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.YouTubePlayer
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.listeners.AbstractYouTubePlayerListener
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.views.YouTubePlayerView
import info.firozansari.movieapp.domain.responses.Cast
import info.firozansari.movieapp.domain.responses.Episode
import info.firozansari.movieapp.domain.responses.Season
import info.firozansari.movieapp.domain.responses.VideoResult
import info.firozansari.movieapp.presentation.Config.TMDB_CAST_IMAGE_BASE_URL_W185
import info.firozansari.movieapp.presentation.Config.TMDB_IMAGE_BASE_URL_W500
import info.firozansari.movieapp.presentation.Config.TMDB_IMAGE_BASE_URL_W780
import info.firozansari.movieapp.presentation.ui.components.ErrorStateView
import info.firozansari.movieapp.presentation.ui.components.FullScreenLoading
import info.firozansari.movieapp.presentation.ui.components.MediaPosterCard
import info.firozansari.movieapp.presentation.ui.components.MediaPreviewBottomSheet
import info.firozansari.movieapp.presentation.ui.components.RatingBadge
import info.firozansari.movieapp.presentation.ui.components.formatRating
import info.firozansari.movieapp.presentation.ui.components.formatReleaseYear
import info.firozansari.movieapp.presentation.ui.theme.BrandPrimary
import info.firozansari.movieapp.presentation.ui.theme.DividerColor
import info.firozansari.movieapp.presentation.ui.theme.StarGold
import info.firozansari.movieapp.presentation.ui.theme.SurfaceBlack
import info.firozansari.movieapp.presentation.ui.theme.SurfaceCard
import info.firozansari.movieapp.presentation.ui.theme.SurfaceDark
import info.firozansari.movieapp.presentation.ui.theme.TextPrimary
import info.firozansari.movieapp.presentation.ui.theme.TextSecondary
import info.firozansari.movieapp.presentation.util.ErrorType
import kotlin.math.roundToInt

@Composable
fun MediaDetailRoute(
    onNavigateBack: () -> Unit,
    onNavigateToDetail: (mediaId: Int, isMovie: Boolean) -> Unit,
    viewModel: MediaDetailViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        viewModel.effect.collect { effect ->
            when (effect) {
                MediaDetailEffect.NavigateBack -> onNavigateBack()
                is MediaDetailEffect.NavigateToDetail -> onNavigateToDetail(effect.mediaId, effect.isMovie)
                is MediaDetailEffect.OpenExternalUrl -> {
                    CustomTabsIntent.Builder()
                        .setShowTitle(true)
                        .build()
                        .launchUrl(context, effect.url.toUri())
                }
                is MediaDetailEffect.ShowMessage -> snackbarHostState.showSnackbar(effect.message)
            }
        }
    }

    MediaDetailScreen(
        state = state,
        snackbarHostState = snackbarHostState,
        onIntent = viewModel::onIntent
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MediaDetailScreen(
    state: MediaDetailUiState,
    snackbarHostState: SnackbarHostState,
    onIntent: (MediaDetailIntent) -> Unit
) {
    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = SurfaceBlack
    ) { innerPadding ->
        when {
            state.isLoading -> FullScreenLoading(modifier = Modifier.padding(innerPadding))

            state.errorMessage != null -> {
                ErrorStateView(
                    title = if (state.errorType == ErrorType.NETWORK) "Connection Error" else "Oops...",
                    description = state.errorMessage,
                    isNetworkError = state.errorType == ErrorType.NETWORK,
                    onRetry = { onIntent(MediaDetailIntent.Retry) },
                    modifier = Modifier.padding(innerPadding)
                )
            }

            else -> {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = innerPadding.calculateBottomPadding() + 32.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                ) {
                    item(key = "player_header") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                                .background(SurfaceCard)
                        ) {
                            if (!state.activeVideoKey.isNullOrBlank()) {
                                YouTubeTrailerPlayer(
                                    videoKey = state.activeVideoKey,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                AsyncImage(
                                    model = state.backdropPath?.let { TMDB_IMAGE_BASE_URL_W780 + it },
                                    contentDescription = state.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            IconButton(
                                onClick = { onIntent(MediaDetailIntent.BackClicked) },
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(10.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.6f))
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back",
                                    tint = Color.White
                                )
                            }
                        }
                    }

                    item(key = "metadata") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        ) {
                            Text(
                                text = state.title,
                                style = MaterialTheme.typography.headlineMedium,
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = formatReleaseYear(state.releaseDate),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                state.runtimeMinutes?.takeIf { it > 0 }?.let { runtime ->
                                    Text(
                                        text = "•  ${runtime / 60}h ${runtime % 60}m",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                                RatingBadge(rating = formatRating(state.rating))
                            }
                            if (state.genres.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = state.genres.joinToString("  •  "),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = BrandPrimary
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = state.overview.ifBlank { "No overview available." },
                                style = MaterialTheme.typography.bodyLarge,
                                color = TextSecondary,
                                maxLines = if (state.isOverviewExpanded) Int.MAX_VALUE else 4,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.clickable {
                                    onIntent(MediaDetailIntent.ToggleOverviewExpanded)
                                }
                            )
                            Spacer(modifier = Modifier.height(16.dp))

                            ActionButtonsBar(
                                onWatchlistClick = { onIntent(MediaDetailIntent.AddToWatchlist) },
                                onFavouriteClick = { onIntent(MediaDetailIntent.AddToFavourites) },
                                onRateClick = { onIntent(MediaDetailIntent.OpenRatingDialog) },
                                onOpenImdbClick = { onIntent(MediaDetailIntent.OpenOnImdb) },
                                onOpenYoutubeClick = { onIntent(MediaDetailIntent.OpenOnYoutube) }
                            )

                            Spacer(modifier = Modifier.height(12.dp))
                            OutlinedButton(
                                onClick = { onIntent(MediaDetailIntent.OpenWatchProviders) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Where to Watch")
                            }
                        }
                    }

                    if (state.cast.isNotEmpty()) {
                        item(key = "cast_section") {
                            CastSection(cast = state.cast)
                        }
                    }

                    if (!state.isMovie && state.seasons.isNotEmpty()) {
                        item(key = "episodes_header") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(text = "Episodes", style = MaterialTheme.typography.titleMedium)
                                    OutlinedButton(onClick = { onIntent(MediaDetailIntent.OpenSeasonPicker) }) {
                                        Text("Season ${state.selectedSeasonNumber}")
                                        Icon(
                                            imageVector = Icons.Default.ArrowDropDown,
                                            contentDescription = null
                                        )
                                    }
                                }
                            }
                        }

                        if (state.isEpisodesLoading) {
                            item(key = "episodes_loading") {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(20.dp)
                                ) {
                                    CircularProgressIndicator(color = BrandPrimary)
                                }
                            }
                        } else if (state.episodes.isEmpty()) {
                            item(key = "episodes_empty") {
                                Text(
                                    text = "No episodes available for this season.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                )
                            }
                        } else {
                            items(items = state.episodes, key = { "ep_${it.id}" }) { episode ->
                                EpisodeRow(episode = episode)
                            }
                        }
                    }

                    if (state.moreVideos.isNotEmpty()) {
                        item(key = "more_videos") {
                            MoreVideosSection(
                                videos = state.moreVideos,
                                onVideoClick = { onIntent(MediaDetailIntent.SelectVideo(it.key)) }
                            )
                        }
                    }

                    item(key = "related_tabs") {
                        Column(modifier = Modifier.padding(top = 16.dp)) {
                            TabRow(
                                selectedTabIndex = state.selectedTab.ordinal,
                                containerColor = SurfaceBlack,
                                contentColor = BrandPrimary,
                                divider = { HorizontalDivider(color = DividerColor) },
                                indicator = { tabPositions ->
                                    TabRowDefaults.SecondaryIndicator(
                                        modifier = Modifier.tabIndicatorOffset(tabPositions[state.selectedTab.ordinal]),
                                        color = BrandPrimary
                                    )
                                }
                            ) {
                                DetailTab.entries.forEach { tab ->
                                    Tab(
                                        selected = state.selectedTab == tab,
                                        onClick = { onIntent(MediaDetailIntent.SelectTab(tab)) },
                                        text = {
                                            Text(
                                                text = tab.label,
                                                color = if (state.selectedTab == tab) BrandPrimary else TextSecondary
                                            )
                                        }
                                    )
                                }
                            }

                            val relatedItems = when (state.selectedTab) {
                                DetailTab.RECOMMENDATIONS -> state.recommendations
                                DetailTab.SIMILAR -> state.similar
                            }
                            if (relatedItems.isEmpty()) {
                                Text(
                                    text = "No related titles found.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(16.dp)
                                )
                            } else {
                                LazyRow(
                                    contentPadding = PaddingValues(16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    items(items = relatedItems, key = { "rel_${state.selectedTab.name}_${it.id}" }) { media ->
                                        MediaPosterCard(
                                            movie = media,
                                            onClick = { onIntent(MediaDetailIntent.SelectRelatedForPreview(media)) },
                                            modifier = Modifier.width(120.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (state.showSeasonPicker) {
            SeasonPickerBottomSheet(
                seasons = state.seasons,
                selectedSeasonNumber = state.selectedSeasonNumber,
                onSelectSeason = { onIntent(MediaDetailIntent.SelectSeason(it)) },
                onDismiss = { onIntent(MediaDetailIntent.DismissSeasonPicker) }
            )
        }

        if (state.showRatingDialog) {
            RatingDialog(
                mediaTitle = state.title,
                isSubmitting = state.isSubmittingRating,
                onDismiss = { onIntent(MediaDetailIntent.DismissRatingDialog) },
                onSubmit = { onIntent(MediaDetailIntent.SubmitRating(it)) }
            )
        }

        state.selectedMediaForPreview?.let { media ->
            MediaPreviewBottomSheet(
                media = media,
                onDismiss = { onIntent(MediaDetailIntent.DismissMediaPreview) },
                onPlayClick = { id, isMovie ->
                    onIntent(MediaDetailIntent.OpenRelatedDetail(id, isMovie))
                },
                onAddToWatchlistClick = { onIntent(MediaDetailIntent.DismissMediaPreview) }
            )
        }
    }
}

@Composable
private fun YouTubeTrailerPlayer(
    videoKey: String,
    modifier: Modifier = Modifier
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    var playerRef by remember { mutableStateOf<YouTubePlayer?>(null) }
    var currentLoadedKey by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(videoKey, playerRef) {
        val player = playerRef ?: return@LaunchedEffect
        if (currentLoadedKey != videoKey) {
            currentLoadedKey = videoKey
            player.cueVideo(videoKey, 0f)
        }
    }

    var viewRef by remember { mutableStateOf<YouTubePlayerView?>(null) }

    DisposableEffect(lifecycleOwner) {
        onDispose {
            viewRef?.let {
                lifecycleOwner.lifecycle.removeObserver(it)
                it.release()
            }
            viewRef = null
            playerRef = null
        }
    }

    AndroidView(
        factory = { context ->
            YouTubePlayerView(context).apply {
                lifecycleOwner.lifecycle.addObserver(this)
                addYouTubePlayerListener(object : AbstractYouTubePlayerListener() {
                    override fun onReady(youTubePlayer: YouTubePlayer) {
                        playerRef = youTubePlayer
                        currentLoadedKey = videoKey
                        youTubePlayer.cueVideo(videoKey, 0f)
                    }
                })
                viewRef = this
            }
        },
        modifier = modifier
    )
}

@Composable
private fun ActionButtonsBar(
    onWatchlistClick: () -> Unit,
    onFavouriteClick: () -> Unit,
    onRateClick: () -> Unit,
    onOpenImdbClick: () -> Unit,
    onOpenYoutubeClick: () -> Unit
) {
    var openWithExpanded by remember { mutableStateOf(false) }

    Row(
        horizontalArrangement = Arrangement.SpaceEvenly,
        modifier = Modifier.fillMaxWidth()
    ) {
        ActionIconItem(icon = Icons.Default.Add, label = "My List", onClick = onWatchlistClick)
        ActionIconItem(icon = Icons.Default.FavoriteBorder, label = "Favourite", onClick = onFavouriteClick)
        ActionIconItem(icon = Icons.Default.StarOutline, label = "Rate", onClick = onRateClick)
        Box {
            ActionIconItem(
                icon = Icons.AutoMirrored.Filled.OpenInNew,
                label = "Open With",
                onClick = { openWithExpanded = true }
            )
            DropdownMenu(
                expanded = openWithExpanded,
                onDismissRequest = { openWithExpanded = false },
                containerColor = SurfaceCard
            ) {
                DropdownMenuItem(
                    text = { Text("Open on IMDB", color = TextPrimary) },
                    onClick = {
                        openWithExpanded = false
                        onOpenImdbClick()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Open on YouTube", color = TextPrimary) },
                    onClick = {
                        openWithExpanded = false
                        onOpenYoutubeClick()
                    }
                )
            }
        }
    }
}

@Composable
private fun ActionIconItem(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = TextPrimary)
        Spacer(modifier = Modifier.height(4.dp))
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
    }
}

@Composable
private fun CastSection(cast: List<Cast>) {
    Column(modifier = Modifier.padding(top = 8.dp)) {
        Text(
            text = "Cast",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(items = cast, key = { it.creditId }) { member ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.width(86.dp)
                ) {
                    AsyncImage(
                        model = member.profilePath?.let { TMDB_CAST_IMAGE_BASE_URL_W185 + it },
                        contentDescription = member.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(SurfaceCard)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = member.name,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = member.character,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun EpisodeRow(episode: Episode) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(SurfaceCard)
            .padding(10.dp)
    ) {
        AsyncImage(
            model = episode.stillPath?.let { TMDB_IMAGE_BASE_URL_W500 + it },
            contentDescription = episode.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .width(116.dp)
                .height(68.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(SurfaceBlack)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "${episode.episodeNumber}. ${episode.name}",
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (episode.overview.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = episode.overview,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun MoreVideosSection(
    videos: List<VideoResult>,
    onVideoClick: (VideoResult) -> Unit
) {
    Column(modifier = Modifier.padding(top = 12.dp)) {
        Text(
            text = "More Videos",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(items = videos, key = { it.id }) { video ->
                Column(
                    modifier = Modifier
                        .width(180.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(SurfaceCard)
                        .clickable { onVideoClick(video) }
                        .padding(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            tint = BrandPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = video.type,
                            style = MaterialTheme.typography.labelMedium,
                            color = BrandPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = video.name,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SeasonPickerBottomSheet(
    seasons: List<Season>,
    selectedSeasonNumber: Int,
    onSelectSeason: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SurfaceDark
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = "Select Season",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(bottom = 12.dp)
            )
            seasons.forEach { season ->
                val isSelected = season.seasonNumber == selectedSeasonNumber
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isSelected) BrandPrimary.copy(alpha = 0.2f) else Color.Transparent)
                        .clickable { onSelectSeason(season.seasonNumber) }
                        .padding(horizontal = 12.dp, vertical = 14.dp)
                ) {
                    Text(
                        text = season.name.ifBlank { "Season ${season.seasonNumber}" },
                        style = MaterialTheme.typography.titleSmall,
                        color = if (isSelected) BrandPrimary else TextPrimary
                    )
                    Text(
                        text = "${season.episodeCount} episodes",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
    }
}

@Composable
private fun RatingDialog(
    mediaTitle: String,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (Float) -> Unit
) {
    var sliderValue by remember { mutableFloatStateOf(7.0f) }
    val snappedValue = (sliderValue * 2).roundToInt() / 2f

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        containerColor = SurfaceDark,
        title = { Text(text = "Rate $mediaTitle", color = TextPrimary) },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        tint = StarGold,
                        modifier = Modifier.size(32.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "$snappedValue / 10",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Slider(
                    value = sliderValue,
                    onValueChange = { sliderValue = it },
                    valueRange = 0.5f..10.0f,
                    steps = 18,
                    colors = SliderDefaults.colors(
                        thumbColor = BrandPrimary,
                        activeTrackColor = BrandPrimary
                    )
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(snappedValue) },
                enabled = !isSubmitting,
                colors = ButtonDefaults.buttonColors(containerColor = BrandPrimary)
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                } else {
                    Text("Submit")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSubmitting) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}
