package ie.atu.photoflashcards.data

// Light or dark mode: follow the phone (SYSTEM), or always LIGHT / DARK
enum class ThemeSetting { SYSTEM, LIGHT, DARK }

// Everything the user can change in Settings, plus the "onboarding seen" flag.
// The default values are what a brand-new install starts with.
data class UserSettings(
    val theme: ThemeSetting = ThemeSetting.SYSTEM,
    val reminderEnabled: Boolean = true,
    val reminderHour: Int = 19,
    val reminderMinute: Int = 0,
    val waveToReveal: Boolean = true,
    val shakeToShuffle: Boolean = true,
    val onboardingSeen: Boolean = false,
)
