package ie.atu.photoflashcards.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import ie.atu.photoflashcards.ui.theme.PhotoFlashcardsTheme

// The deck dialog's state: whether it is open and what the user has typed so far.
// Held by HomeViewModel (New deck) and DeckDetailViewModel (Edit deck).
data class DeckDialogState(
    val isOpen: Boolean = false,
    val name: String = "",
    val language: String = "",
) {
    // Saving is only allowed when both fields have text
    val isValid: Boolean
        get() = name.isNotBlank() && language.isNotBlank()
}

/**
 * Dialog with a deck name and a language field.
 * Used for "New deck" on Home, and later for "Edit deck" on Deck detail.
 * It only shows values and reports clicks; the ViewModel holds the text.
 */
@Composable
fun DeckDialog(
    title: String,
    confirmText: String,
    name: String,
    language: String,
    isValid: Boolean,
    onNameChange: (String) -> Unit,
    onLanguageChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        // Tapping outside the dialog or pressing Back closes it without saving
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            // Scrolls if the space is small, e.g. in landscape with the keyboard open
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = onNameChange,
                    label = { Text("Deck name") },
                    placeholder = { Text("e.g. Bathroom") },
                    singleLine = true,
                    // Capital first letter; the keyboard's action key moves to the next field
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Next,
                    ),
                )
                OutlinedTextField(
                    value = language,
                    onValueChange = onLanguageChange,
                    label = { Text("Language") },
                    placeholder = { Text("e.g. Spanish") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Done,
                    ),
                    // The keyboard's Done key saves, but only when the form is valid
                    keyboardActions = KeyboardActions(onDone = { if (isValid) onConfirm() }),
                )
            }
        },
        confirmButton = {
            // Disabled until both fields have text
            Button(onClick = onConfirm, enabled = isValid) {
                Text(confirmText)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

@Preview
@Composable
private fun DeckDialogPreview() {
    PhotoFlashcardsTheme {
        DeckDialog(
            title = "New deck",
            confirmText = "Create",
            name = "",
            language = "Spanish",
            isValid = false,
            onNameChange = {},
            onLanguageChange = {},
            onConfirm = {},
            onDismiss = {},
        )
    }
}
