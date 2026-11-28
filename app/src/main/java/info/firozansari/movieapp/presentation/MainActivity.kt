package info.firozansari.movieapp.presentation

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dagger.hilt.android.AndroidEntryPoint
import info.firozansari.movieapp.presentation.navigation.MovieAppRoot
import info.firozansari.movieapp.presentation.ui.theme.MovieAppTheme

/**
 * Main entry activity hosting the Jetpack Compose navigation graph.
 * @author Firoz Ansari
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.BLACK)
        )
        setContent {
            MovieAppTheme {
                MovieAppRoot()
            }
        }
    }
}
