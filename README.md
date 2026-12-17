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

Mobile Applications assignment, BSc Software Development (Year 3), ATU Sligo.
Adriana Prepeshniuk, S00273868.

## Features
- **Decks for any language:** create a deck (name and language), rename it or delete it with its cards and photos
- **Cards:** add, edit and delete cards with a word, its meaning, an optional pronunciation and an optional photo
- **Camera (CameraX):** take the card's photo in the app, check it ("Use this photo?") or retake it.
  Camera permission is asked only when the camera is first opened, with an explanation first
- **Study mode with Leitner spaced repetition:** five boxes, reviewed after 1, 2, 4, 7 and 14 days.
  A card you knew moves up a box; a card you missed goes back to Box 1. A results screen shows where each card went
- **Sensors:** wave a hand over the phone (proximity sensor) to reveal the answer; shake the phone
  (accelerometer) to shuffle the cards that are left. Each can be switched off in Settings; on a phone
  without that sensor its switch is disabled and the shortcut is not used
- **Daily reminder (WorkManager):** one notification a day at the chosen time, only when cards are due,
  and not while the battery is low
- **Settings (DataStore):** light, dark or system theme; reminder on/off and time; sensor switches;
  reset study progress; show the introduction again
- **Onboarding** on the first launch
- **Room database:** everything is still there after the app is closed and reopened
- **Material 3** light and dark theme; every screen works in portrait and landscape
  (two panes when the screen is wide), and nothing is lost when the phone is rotated

## Build and run
1. Open the project in Android Studio and let Gradle sync.
2. Run on an emulator or phone with Android 8.0 (API 26) or newer.
3. On the emulator, try the wave in Extended controls > Virtual sensors > Additional sensors:
   move Proximity from far to near while a card is showing on Study.
4. The emulator's sliders are too smooth for a shake, so send one from the Android Studio terminal
   while Study is open:
   ```
   adb emu sensor set acceleration 30:0:9.81
   adb emu sensor set acceleration 0:9.81:0
   ```

## How the app is built
- **Kotlin + Jetpack Compose**, Material 3
- **Navigation Compose**: one `NavHost` with string routes; only ids are passed between screens.
  The start screen (Onboarding or Home) is chosen at launch from a saved setting
- **MVVM**: each screen has a ViewModel that exposes its state as a `StateFlow`; screens collect it
  with `collectAsStateWithLifecycle()`. Route arguments reach ViewModels through `SavedStateHandle`
- **Room**: `Deck` and `Card` tables (a deck's cards are deleted with it), DAOs, and a repository
  interface that the ViewModels use. A small app container creates the database and repository once
- **DataStore (Preferences)** for settings
- **CameraX** (`LifecycleCameraController` + `PreviewView`); photos are saved in the app's private
  storage and deleted with their card. **Coil** shows them
- **Sensors**: the listeners are registered when the Study screen is visible and removed when it pauses
- **WorkManager**: a unique periodic job that counts due cards and shows the notification

```
ui/            screens, their ViewModels, shared components, navigation, theme
data/          Room entities, DAOs, database, repositories, Leitner rules, app container
sensors/       wave and shake detection, sensor availability
reminders/     reminder worker, scheduling and notification
```

## Tests
112 automated tests, all passing (last full run on a Pixel 7 emulator, API 35):

- **Unit tests** (69) (`app/src/test`): ViewModels tested with fake repositories, the Leitner and reminder
  rules, and the shake and wave detectors fed with sample sensor readings.
  Run with right-click on `test` > Run, or `gradlew testDebugUnitTest`
- **Instrumented tests** (43, `app/src/androidTest`, need an emulator or phone): Room DAO and DataStore tests,
  Compose UI tests for each screen, navigation tests that click through the real app (adding and deleting
  a card, a study session), and the reminder worker run with `TestListenableWorkerBuilder`.
  Run with `gradlew connectedDebugAndroidTest`. They pass in both portrait and landscape.
  If a UI test fails with `RootViewWithoutFocusException`, the emulator is usually showing an
  "isn't responding" message because the computer is low on memory: cold boot the emulator and run again

## Design
- **Clickable prototype** (Figma, view only, press a screen to move on):
  [open the prototype](https://www.figma.com/proto/uO53QjjZFXH9nEfhqNmkts/Flashcards-%E2%80%93-Wireframes---Prototype?node-id=1-37&starting-point-node-id=1%3A37)
- **Wireframes** (Figma, the five key screens):
  [open the wireframes](https://www.figma.com/design/yoXG4uMuDMX8ZHAOq2XXu4)
- **Detailed screens and prototype** (Figma file, 23 screens incl. landscape and dark):
  [open the design file](https://www.figma.com/design/uO53QjjZFXH9nEfhqNmkts)
- **Information architecture diagram** (Lucidchart): screens, navigation, start screen and the
  CRUD operations on each screen.
  [open the diagram](https://lucid.app/lucidchart/a7e016a0-2ad4-47bc-ab90-51d84254c5a4/edit?invitationId=inv_9291eb4c-dab1-4dfd-af0b-8e7ccc778784)
