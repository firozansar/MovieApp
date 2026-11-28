# MovieApp

An Android application powered by [The Movie Database (TMDB)](https://www.themoviedb.org) API, built with **Kotlin**, **Jetpack Compose**, and **MVI (Model-View-Intent)** architecture.

<img src="static/Screenshot_1.png" width="500" />

---

## Features

- **Home Feed**: Featured hero banner with quick Play, Info, and My List actions, plus horizontal carousels for *Newly Launched*, *Popular Movies*, *Popular TV Shows*, and *Top Rated*.
- **Movies & TV Catalogs**: Infinite-scrolling 2-column grids powered by Jetpack Paging 3 with category filter chips (*Trending*, *Popular*, *Top Rated*, *Now Playing* for Movies; *Trending*, *Popular*, *Anime* for TV).
- **Debounced Search**: Real-time search with 500ms debounce, Movies / TV Shows tab switching, trending *Top Searches* list when idle, and a 3-column results grid.
- **Unified Media Detail & Trailer Player**: Rich detail view for both movies and TV shows featuring an embedded YouTube trailer player, cast carousel, expandable overview, TV season picker & episode list, additional videos, *Recommendations* & *More Like This* tabs, Watchlist/Favourites/Rating actions, and external links (IMDB, YouTube, Watch Providers).
- **TMDB Account & OAuth**: 5-step TMDB v4/v3 authentication via Chrome Custom Tabs, persisted with Jetpack DataStore, plus Watchlist, Rated, and Favourites management with All / Movies / TV filters.

---

## Architecture & Design Decisions

### 1. MVI (Model-View-Intent) with Unidirectional Data Flow
Every screen follows a strict Unidirectional Data Flow (UDF) backed by a lightweight base contract in `presentation/mvi/`:

```mermaid
flowchart LR
    UI["Compose Screen<br/>(Stateless UI)"] -- "dispatches UiIntent" --> VM["MviViewModel"]
    VM -- "calls" --> Repo["Repositories<br/>(API / Paging / DataStore / Room)"]
    Repo -- "returns Resource / Flow" --> VM
    VM -- "StateFlow&lt;UiState&gt;" --> UI
    VM -- "Channel&lt;UiEffect&gt;<br/>(one-off events)" --> Route["Compose Route"]
```

- **`UiState`**: Immutable data class representing the complete visual state of a screen, exposed via `StateFlow` and collected with `collectAsStateWithLifecycle()`.
- **`UiIntent`**: Sealed interface modeling every user interaction and lifecycle trigger dispatched through `viewModel.onIntent(...)`.
- **`UiEffect`**: Sealed interface for one-off side effects (navigation, snackbars, launching Chrome Custom Tabs) delivered via a buffered `Channel` exposed as `Flow` so events are never replayed on configuration changes.
- **Route / Screen Split**: Each feature separates a Hilt-wired `*Route` composable (collects state & handles effects) from a pure stateless `*Screen(state, onIntent)` composable for straightforward previews and UI testing.

### 2. Jetpack Compose & Navigation Compose
- **100% Compose UI**: Migrated completely off XML layouts, Fragments, ViewBinding/DataBinding, and RecyclerView adapters to Material 3 Compose with edge-to-edge rendering (`enableEdgeToEdge()`) and a dark cinematic theme (`presentation/ui/theme/`).
- **Single-Graph Navigation**: `MovieNavGraph` manages a 5-tab bottom navigation bar (*Home*, *Movies*, *TV*, *Search*, *Account*) and hides the bottom bar on detail destinations.
- **Unified Media Detail Screen**: Replaced separate half-duplicated Movie Detail, TV Detail, Player, and Season Picker fragments with one unified `MediaDetailScreen` / `MediaDetailViewModel`.
- **`SavedStateHandle` over Fragment Results**: Replaced fragile `FragmentResultListener` bundles and manual Dagger `@AssistedFactory` ViewModel boilerplate with typed Navigation Compose arguments read directly from `SavedStateHandle`.
- **Modal Preview Sheet**: Replaced `BottomSheetDialogFragment` with a reusable Material 3 `ModalBottomSheet` (`MediaPreviewBottomSheet`) driven directly by `UiState`.
- **YouTube Player Interop**: Embeds `YouTubePlayerView` inside Compose using `AndroidView`, with `LocalLifecycleOwner` and `DisposableEffect` managing lifecycle attachment and cleanup.

### 3. Reactive Data Layer (Kotlin Flow + Paging 3)
- Migrated all Paging 3 streams in `MoviesRepository` from `LiveData<PagingData<MovieResult>>` to `Flow<PagingData<MovieResult>>`.
- `MovieListViewModel` and `TvListViewModel` drive category switching reactively via `uiState.map { it.selectedCategory }.distinctUntilChanged().flatMapLatest { ... }.cachedIn(viewModelScope)` and render directly in Compose via `collectAsLazyPagingItems()`.
- Parallel API aggregation on `HomeViewModel` and `MediaDetailViewModel` uses structured concurrency (`coroutineScope` + `async`) with safe error handling (`Resource.Success` / `Resource.Error`).
- `AuthViewModel` replaces nested `LiveData` observers with a linear coroutine state machine for the multi-step TMDB OAuth handshake.

### 4. Dependency Injection & Persistence
- **Hilt** (`@HiltAndroidApp`, `@AndroidEntryPoint`, `@HiltViewModel`, `hiltViewModel()`) provides Retrofit services, repositories, Room database, and `SessionPrefs`.
- **Jetpack DataStore Preferences** (`SessionPrefs`) stores TMDB session ID, v4 access token, account ID, and username reactively as `Flow`.
- **Room** (`AppDatabase`, `FavoriteMoviesDAO`) provides local persistence support for favorite movies.

---

## Project Structure

```text
app/src/main/java/info/firozansari/movieapp/
├── data/
│   ├── api/                 # Retrofit services (TMDB v3 & v4), ApiClient, DTOs
│   ├── db/                  # Room AppDatabase & FavoriteMoviesDAO
│   ├── paging/              # Paging 3 PagingSource implementations
│   └── repository/          # BaseRepository, MoviesRepository, AuthRepository
├── di/                      # Hilt modules (AppModule, DbModule, NetworkModule)
├── domain/
│   ├── model/               # Local domain models
│   ├── requests/            # TMDB POST/DELETE request payloads
│   └── responses/           # Moshi-annotated API response models
└── presentation/
    ├── mvi/                 # UiState, UiIntent, UiEffect, MviViewModel
    ├── navigation/          # MovieNavGraph & bottom navigation routes
    ├── ui/
    │   ├── components/      # Shared Compose widgets & MediaPreviewBottomSheet
    │   └── theme/           # Material 3 dark theme (Color, Type, Theme)
    ├── home/                # HomeContract, HomeViewModel, HomeScreen
    ├── movielist/           # MovieListContract, MovieListViewModel, MovieListScreen
    ├── tvlist/              # TvListContract, TvListViewModel, TvListScreen
    ├── search/              # SearchContract, SearchViewModel, SearchScreen
    ├── detail/              # MediaDetailContract, MediaDetailViewModel, MediaDetailScreen
    ├── account/             # AccountContract, AccountViewModel, AccountScreen
    ├── auth/                # AuthContract, AuthViewModel, AuthScreen, AuthActivity
    ├── util/                # Resource, ErrorType, Helpers, SessionPrefs
    ├── Config.kt
    ├── MainActivity.kt
    └── MovieApp.kt
```

---

## Tech Stack

- **Language**: 100% [Kotlin](https://kotlinlang.org/) (2.1.21) + [Coroutines & Flow](https://github.com/Kotlin/kotlinx.coroutines)
- **UI**: [Jetpack Compose](https://developer.android.com/compose) (BOM `2025.05.00`), Material 3, Navigation Compose, Edge-to-Edge
- **Architecture**: MVI (`StateFlow` + `Channel`), Repository pattern
- **Dependency Injection**: [Hilt](https://dagger.dev/hilt/) + `hilt-navigation-compose` (KSP)
- **Pagination**: [Jetpack Paging 3](https://developer.android.com/topic/libraries/architecture/paging/v3-overview) (`paging-runtime-ktx`, `paging-compose`)
- **Networking & Serialization**: [Retrofit 2](https://square.github.io/retrofit/), [OkHttp 3](https://square.github.io/okhttp/), [Moshi](https://github.com/square/moshi) (KSP codegen), Gson
- **Image Loading**: [Coil Compose](https://coil-kt.github.io/coil/compose/)
- **Persistence**: [Jetpack DataStore](https://developer.android.com/topic/libraries/architecture/datastore), [Room](https://developer.android.com/training/data-storage/room) (KSP)
- **Media & Web**: [Android YouTube Player](https://github.com/PierfrancescoSoffritti/android-youtube-player), AndroidX Browser (Chrome Custom Tabs)
- **Logging & Debugging**: [Timber](https://github.com/JakeWharton/timber), [Stetho](http://facebook.github.io/stetho/)
- **Testing**: JUnit 4, Google Truth, Mockito / Mockito-Kotlin, `kotlinx-coroutines-test`, MockWebServer, Robolectric

    See `legacy` branch for XML views. 

---

## Getting Started

### Prerequisites
- Android Studio (Ladybug or newer recommended)
- **JDK 17 or JDK 21** (Gradle 8.13 / AGP 8.11; compileSdk 35, minSdk 26)
- A [TMDB API key / Read Access Token](https://www.themoviedb.org/settings/api)

### Setup
Add your TMDB API key to `local.properties` in the project root:

```properties
tmdb_api_key=YOUR_API_KEY
```

### Build & Test

```bash
# Build debug APK
./gradlew assembleDebug

# Run all unit tests
./gradlew testDebugUnitTest
```

### Test Suite Overview
Unit tests (`app/src/test/`) cover both the data layer and the MVI presentation layer:
- **API & Persistence**: `TMDBApiServiceV3Test`, `FavouriteMoviesDAOTest`, `MoviesRepositoryTest`
- **MVI ViewModels**: `HomeViewModelTest`, `SearchViewModelTest`, `MediaDetailViewModelTest`, `AccountViewModelTest`, `AuthViewModelTest`
