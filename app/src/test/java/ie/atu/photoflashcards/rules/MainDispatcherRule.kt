package ie.atu.photoflashcards.rules

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.rules.TestWatcher
import org.junit.runner.Description

/**
 * JUnit rule for ViewModel tests. viewModelScope runs on Android's Main (UI) thread,
 * which doesn't exist in a unit test on the computer. This rule swaps in a test dispatcher
 * before each test and puts the real one back afterwards.
 */
@OptIn(ExperimentalCoroutinesApi::class) // setMain and resetMain are marked experimental
class MainDispatcherRule(
    // Unconfined: coroutines run straight away, so a test can check the result on the next line
    private val testDispatcher: TestDispatcher = UnconfinedTestDispatcher(),
) : TestWatcher() {

    override fun starting(description: Description) {
        Dispatchers.setMain(testDispatcher)
    }

    override fun finished(description: Description) {
        Dispatchers.resetMain()
    }
}
