package ie.atu.photoflashcards

import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import ie.atu.photoflashcards.ui.navigation.AppNavHost
import ie.atu.photoflashcards.ui.theme.PhotoFlashcardsTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PhotoFlashcardsTheme {
                AppNavHost()
            }
        }
    }
}

// Previews the whole app as it opens: the NavHost shows its start screen (Home)
@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun AppPreview() {
    PhotoFlashcardsTheme {
        AppNavHost()
    }
}

@Preview(showBackground = true, showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun AppDarkPreview() {
    PhotoFlashcardsTheme {
        AppNavHost()
    }
}