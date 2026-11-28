package info.firozansari.movieapp.presentation.auth

import com.google.common.truth.Truth.assertThat
import info.firozansari.movieapp.data.repository.AuthRepository
import info.firozansari.movieapp.domain.responses.AccessTokenResponse
import info.firozansari.movieapp.domain.responses.AccountDetailsResponse
import info.firozansari.movieapp.domain.responses.Avatar
import info.firozansari.movieapp.domain.responses.Gravatar
import info.firozansari.movieapp.domain.responses.RequestTokenResponse
import info.firozansari.movieapp.domain.responses.SessionResponse
import info.firozansari.movieapp.domain.responses.Tmdb
import info.firozansari.movieapp.presentation.Config.TMDB_AUTHENTICATION_WEB_PAGE_REDIRECT_URL
import info.firozansari.movieapp.presentation.util.Resource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var authRepo: AuthRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        authRepo = mock()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `redirects immediately when session already exists`() = runTest {
        whenever(authRepo.getSessionId()).thenReturn(flowOf("existing_session"))
        whenever(authRepo.getAccountId()).thenReturn(flowOf(42))

        val viewModel = AuthViewModel(authRepo)
        viewModel.onIntent(AuthIntent.CheckExistingSession)
        advanceUntilIdle()

        assertThat(viewModel.effect.first()).isEqualTo(AuthEffect.NavigateToMain)
    }

    @Test
    fun `completes full OAuth flow from sign in to navigation`() = runTest {
        whenever(authRepo.requestToken()).thenReturn(
            Resource.Success(RequestTokenResponse(requestToken = "req_123", statusCode = 1, statusMessage = "ok", success = true))
        )
        whenever(authRepo.requestUserAccessToken("req_123")).thenReturn(
            Resource.Success(AccessTokenResponse(accessToken = "acc_456", accountId = "acc_id", statusCode = 1, statusMessage = "ok", success = true))
        )
        whenever(authRepo.createSession("acc_456")).thenReturn(
            Resource.Success(SessionResponse(sessionId = "sess_789", success = true))
        )
        whenever(authRepo.getUserDetail("sess_789")).thenReturn(
            Resource.Success(
                AccountDetailsResponse(
                    avatar = Avatar(Gravatar(""), Tmdb(null)),
                    id = 101,
                    includeAdult = false,
                    name = "Firoz",
                    username = "firoz"
                )
            )
        )

        val viewModel = AuthViewModel(authRepo)
        viewModel.onIntent(AuthIntent.SignInClicked)
        advanceUntilIdle()

        assertThat(viewModel.effect.first()).isEqualTo(
            AuthEffect.LaunchCustomTab(TMDB_AUTHENTICATION_WEB_PAGE_REDIRECT_URL + "req_123")
        )
        assertThat(viewModel.uiState.value.isAwaitingApproval).isTrue()

        viewModel.onIntent(AuthIntent.HandleAuthCallback("android://callback"))
        advanceUntilIdle()

        verify(authRepo).saveAccessToken("acc_456")
        verify(authRepo).saveSessionId("sess_789")
        verify(authRepo).saveAccountId(101)
        verify(authRepo).saveUserName("firoz")
        assertThat(viewModel.uiState.value.isLoading).isFalse()
        assertThat(viewModel.effect.first()).isEqualTo(AuthEffect.NavigateToMain)
    }
}
