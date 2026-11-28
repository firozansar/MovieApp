package info.firozansari.movieapp.presentation.auth

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.browser.customtabs.CustomTabsIntent
import androidx.core.net.toUri
import dagger.hilt.android.AndroidEntryPoint
import info.firozansari.movieapp.presentation.MainActivity
import info.firozansari.movieapp.presentation.ui.theme.MovieAppTheme

@AndroidEntryPoint
class AuthActivity : ComponentActivity() {

    private val authViewModel: AuthViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.BLACK)
        )
        authViewModel.onIntent(AuthIntent.CheckExistingSession)
        setContent {
            MovieAppTheme {
                AuthRoute(
                    viewModel = authViewModel,
                    onLaunchCustomTab = { url ->
                        CustomTabsIntent.Builder()
                            .setShowTitle(true)
                            .build()
                            .launchUrl(this, url.toUri())
                    },
                    onNavigateToMain = {
                        startActivity(
                            Intent(this, MainActivity::class.java).apply {
                                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                            }
                        )
                        finish()
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        authViewModel.onIntent(AuthIntent.HandleAuthCallback(intent.data?.toString()))
    }

    override fun onResume() {
        super.onResume()
        authViewModel.onIntent(AuthIntent.ResumeFromCustomTab)
    }
}
