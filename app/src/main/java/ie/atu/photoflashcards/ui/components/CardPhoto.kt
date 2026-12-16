package ie.atu.photoflashcards.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import java.io.File

// Shows a card's photo from its file. Coil's AsyncImage loads it in the background, sized for the screen,
// and turns it the right way up (phone cameras save photos sideways with a note saying how to rotate them).
@Composable
fun CardPhoto(
    path: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    AsyncImage(
        model = File(path),
        contentDescription = contentDescription,
        modifier = modifier,
        contentScale = contentScale,
    )
}
