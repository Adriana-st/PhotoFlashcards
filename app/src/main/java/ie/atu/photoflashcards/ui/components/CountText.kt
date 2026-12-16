package ie.atu.photoflashcards.ui.components

// "1 card", "2 cards": adds an "s" unless the count is 1
fun countText(count: Int, word: String): String =
    if (count == 1) "1 $word" else "$count ${word}s"
