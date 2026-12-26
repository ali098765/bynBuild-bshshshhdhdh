# Nabd AI – changes applied to the supplied project

This is an in-place update of the supplied `bynBuild-procedure-main` project. The existing audio, Gemini Live, floating-caption, transcript, settings, and Quick Settings implementations have been retained rather than replaced with a new application.

## Updated

- Android application ID: `com.nabdai.translator`.
- Project name: `NabdAI`.
- App label and notification branding: `نبض الترجمة`.
- Build targets: compile/target SDK 35, minimum SDK 29, Java 17, version 1.0.0.
- Kotlin 2.0.21, Compose compiler plugin, serialization plugin, Compose BOM and Material 3 dependencies are configured alongside the original UI dependencies.
- Debug and release builds are non-minified; release uses the debug signing key so GitHub Actions can produce an installable APK without a custom keystore.
- GitHub Actions builds on pushes to `main`/`master` and on manual dispatch, then uploads the APK as an artifact.
- Arabic is the default application locale and the initial translation target; the previous Chinese default and implicit two-way pairing were removed for new/default settings.
- Gemini API key storage now uses Android Keystore-backed `EncryptedSharedPreferences`, migrating the old plaintext preference when possible and retaining a compatibility fallback for devices where Keystore setup fails.
- System audio capture excludes Nabd AI's own UID to reduce feedback loops.
- Audio processing now applies a gentle 75 Hz high-pass filter before adaptive quiet-speech gain and the existing soft limiter.
- Silence warning threshold is set to approximately 6 seconds (about 60 x 100 ms chunks).
- Gemini WebSocket client ping interval is 20 seconds and connect timeout is 12 seconds.
- Added Nabd AI adaptive launcher icons and a dedicated status-bar icon.

## Important implementation notes

- The supplied project uses its existing Android Views/ViewBinding UI. Compose and Material 3 build support has been added, but the existing screens have not been rewritten into a new Compose application; keeping the supplied project intact was prioritized.
- Android playback capture remains subject to each source app's capture policy and DRM restrictions. It cannot capture protected playback that Android/the source app blocks.
- The requested model identifiers and any Google voice-catalog endpoint must be verified against the API models and features enabled for the user's Google project. The app does not fabricate access to unavailable models or a nonexistent 2,000-voice catalog.
- A full Android Gradle build could not be run in this environment because no Android SDK/Gradle installation was available and the Gradle distribution could not be downloaded. XML resources were parsed successfully; the GitHub Actions workflow is configured to perform the actual SDK build and APK signature check.

## Additional Nabd AI integration in this pass

- Added persistent selectable processing modes (Turbo/Balanced/Accurate), six translation styles, four voice personas, ten curated voice choices, four overlay style IDs, and four accent palette IDs.
- Added six named profiles and shared visual palette constants for future screen/service use.
- Added advanced Arabic settings controls for those choices, dialogue-only behavior, voice-focus toggle, ghost fade preference, original-text preference, manual gain, playback queue latency, recap duration, auto-reconnect preference, and transcript retention preference.
- Translation instructions now incorporate the selected translation style, dialogue-only preference, context/overlap/quiet-speech guidance, and voice persona; the chosen prebuilt voice is sent in the Live speech configuration.
- Audio capture chunk duration now follows the selected 100/150/200 ms processing mode, with the existing chunk-size control adding a bounded adjustment.
- Manual input gain (-6 to +14 dB) is applied before the soft limiter; playback queue duration is bounded by the configured maximum delay.
- Added an in-memory recap buffer utility and Arabic two-line subtitle formatter.
- Added a reusable Compose Material 3 Nabd theme that enforces RTL and supports the four accent presets; existing native Views screens remain in place to avoid replacing the supplied app architecture.
- Corrected Arabic app label and application class branding, and applied the requested singleTop/configuration-change window settings.

## Final integration pass

- The app is now system/app-playback-only: the settings screen no longer offers microphone capture, the startup flow no longer requests microphone permission, the manifest no longer declares RECORD_AUDIO, and legacy saved microphone selections are migrated to system playback capture (Android 10+).
- Floating caption rendering now applies the Arabic subtitle formatter so the visible caption is limited to two balanced lines while the transcript history keeps the complete text.
- Dubbing playback now has optional adaptive catch-up: when the queued audio materially exceeds its configured latency threshold, AudioTrack playback rate eases upward (capped at 1.38x) and returns gradually to normal as the queue drains. Devices that reject runtime playback-rate changes fall back to normal rate.
- Native Android theme defaults were changed from light to the requested deep-purple dark palette.
- Added quick access from the home screen to the glossary and recap screens.
- User glossary entries are now included in each new Gemini session instruction (up to 100 entries / 6,000 characters), with a guard against forcing glossary matches when context disagrees.
- The settings screen now exposes the supported Gemini Live model family choices: Gemini 4 Live Translate, Gemini 4 Live, and Gemini 3.8 Live.
- Static validation: all 38 Android XML resources parse successfully; the pure Kotlin recap/subtitle formatter compiles and its test cases return no more than two display lines. Kotlin compiler parsing of the edited Android source files reports no syntax/parser errors, but full type/build validation still requires Android SDK and Gradle.
