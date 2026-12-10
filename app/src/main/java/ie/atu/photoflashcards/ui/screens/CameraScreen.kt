package ie.atu.photoflashcards.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import ie.atu.photoflashcards.R
import ie.atu.photoflashcards.ui.theme.PhotoFlashcardsTheme

@Composable
fun CameraScreen(
    onBack: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Take photo") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(Modifier.padding(innerPadding).padding(16.dp)) {
            Text("Camera preview will go here")
            // For now "Use photo" just goes back; later it will return the saved photo's path
            Button(onClick = onBack) { Text("Use photo") }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun CameraScreenPreview() {
    PhotoFlashcardsTheme {
        CameraScreen(onBack = {})
    }
}