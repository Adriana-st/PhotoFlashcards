# Photo Flashcards

An Android app for learning everyday vocabulary in any language, using your
own photos and your own words.

Take a picture of something around you, type the word in the language you
are learning and its meaning in your own language, and review your cards a
few minutes a day with spaced repetition (Leitner boxes). Because you create
every card yourself, choosing the object, typing the word and adding the
pronunciation, making the card is already part of learning it.

Each deck can be used for its own language, so you can learn several languages side by
side. It is built for people who have moved to a new country and need the
words for the things around them, fast, with little time to study.

**Status:** in development. Decks and cards work end to end (create, read, update,
delete) and are saved on the phone; study mode, camera, sensors and reminders are next.

## Features
Done:
- Decks for any language: create a deck (name and language), rename it or delete it with its cards
- Cards: add, edit and delete cards with a word, its meaning and an optional pronunciation
- Home screen with today's due cards and every deck's card count, due count and progress
- Deck screen with stats (cards, due today, learned) and the deck's cards with their Leitner box
- Form validation: Save stays disabled until the word and meaning are filled in, with error messages
- Everything is stored in a Room database and is still there after the app is closed and reopened
- Material 3 light and dark theme; portrait and landscape layouts (two panes when the screen is wide)

Planned:
- Study mode with Leitner spaced repetition: cards you know come back less often
- Optional photo on each card (CameraX); text cards for words without a picture
- Wave over the proximity sensor to reveal the answer; shake the phone to shuffle
- Daily reminder when cards are due (WorkManager)
- Settings (theme, reminder) saved with DataStore

## Build and run
1. Open the project in Android Studio and let Gradle sync.
2. Run on an emulator or phone with Android 8.0 (API 26) or newer.

## How the app is built
- **Kotlin + Jetpack Compose**, Material 3
- **Navigation Compose**: one `NavHost` with string routes; only ids are passed between screens
- **MVVM**: each screen has a ViewModel that exposes its state as a `StateFlow`; screens collect it
  with `collectAsStateWithLifecycle()`. Route arguments reach ViewModels through `SavedStateHandle`
- **Room**: `Deck` and `Card` tables (a deck's cards are deleted with it), DAOs, and a repository
  interface that the ViewModels use. A small app container creates the database and repository once

```
ui/            screens, their ViewModels, shared components, navigation, theme
data/          Room entities, DAOs, database, repository, app container
```

## Tests
- **Unit tests** (`app/src/test`): ViewModels tested with a fake in-memory repository, and route tests.
  Run with right-click on `test` > Run, or `gradlew testDebugUnitTest`
- **Instrumented tests** (`app/src/androidTest`, need an emulator or phone): Room DAO tests on an
  in-memory database, Compose UI tests for each screen, and navigation tests that click through the
  real app, including adding and deleting a card. Run with `gradlew connectedDebugAndroidTest`

## Design
Clickable prototype (Figma): _https://www.figma.com/design/uO53QjjZFXH9nEfhqNmkts/Flashcards-%E2%80%93-Wireframes---Prototype?node-id=0-1&t=qw1Cag6WxQ7dAKGo-1_
