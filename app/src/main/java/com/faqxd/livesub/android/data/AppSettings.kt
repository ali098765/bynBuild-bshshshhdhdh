package com.faqxd.livesub.android.data

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import androidx.core.content.edit
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/** What the caption areas show; persisted by [key]. */
enum class CaptionMode(val key: String) {
    /** Translation only. */
    TRANSLATION("translation"),
    /** Translation on top, original transcript below. */
    BOTH("both"),
    /** Original (source-language) transcript only, in the main caption style. */
    ORIGINAL("original");

    /** The mode after this one, for the overlay's cycle button. */
    fun next(): CaptionMode = values()[(ordinal + 1) % values().size]

    companion object {
        fun fromKey(key: String?): CaptionMode? = values().firstOrNull { it.key == key }
    }
}

/**
 * Persisted application settings.
 *
 * Direct port of `settings.py:AppSettings`. Stored in `SharedPreferences`
 * (`gemini-live-translate.json` equivalent on Android is the prefs file
 * `livebuddy_settings`).
 *
 * Properties:
 *  - apiKey              — Google Gemini API key (encrypted with Android Keystore
 *                          via EncryptedSharedPreferences, with a compatibility fallback).
 *  - apiBase             — Override for the API base URL (proxy / regional mirror).
 *  - targetLanguage      — BCP-47 code, e.g. "zh-CN", "es", "ja".
 *  - audioSource         — "mic" or "system" (loopback via MediaProjection).
 *  - capturePackage      — System audio only: the one app whose playback is
 *                          captured (package name), or "" for all apps.
 *  - fontSize            — Caption font size in sp.
 *  - bgOpacity           — 0..1 background alpha for the overlay card.
 *  - playTranslation     — Whether to play the translated audio locally.
 *  - echoTargetLanguage  — Whether the model also repeats input that is
 *                          already in the target language (API field).
 *  - playbackVolume      — 0..1 playback volume.
 *  - captionMode         — Translation only, both, or the source-language
 *                          transcript only ([CaptionMode]).
 *  - showLatestOnly      — Whether the overlay shows only the newest caption
 *                          (current sentence) instead of the full history.
 *  - latestSentenceCount — Sentences shown in latest-only mode (1..3).
 *  - liveModel           — Gemini Live model override.
 *  - pairLanguage        — Other language of a two-way conversation, or ""
 *                          for one-way translation (no direction swap).
 *  - liveDirection       — Two-way only: "a2b" outputs the target language,
 *                          "b2a" outputs the pair language.
 *  - autoTwoWay          — Two-way only: translate both ways at once, one
 *                          Live session per output language, instead of
 *                          swapping the direction by hand.
 */
data class AppSettings(
    var apiKey: String = "",
    var apiBase: String = DEFAULT_API_BASE,
    var targetLanguage: String = "ar",
    /** Arabic output style: msa (Netflix-style MSA) or baghdadi Iraqi. */
    var arabicDialect: String = "msa",
    var audioSource: String = "system",
    var capturePackage: String = "",
    var fontSize: Int = 16,
    var bgOpacity: Float = 0.6f,
    var playTranslation: Boolean = false,
    var echoTargetLanguage: Boolean = false,
    var playbackVolume: Float = 0.8f,
    var captionMode: CaptionMode = CaptionMode.TRANSLATION,
    var showLatestOnly: Boolean = false,
    var latestSentenceCount: Int = 2,
    var liveModel: String = DEFAULT_LIVE_MODEL,
    var pairLanguage: String = "",
    var liveDirection: String = "a2b",
    var autoTwoWay: Boolean = false,
    /** Audio chunk control: 0 = minimum practical 20 ms, 100 = 120 ms. */
    var audioChunkSize: Int = 0,
    /** Send-queue latency budget: 0 = minimum practical 100 ms, up to 1800 ms. */
    var maximumLatencyQueue: Int = 0,
    /** Input sensitivity: 0 = maximum practical quiet-sound pickup, 100 = normal gain. */
    var audioInputSensitivity: Int = 0,
    // Persisted overlay geometry in WindowManager px; MIN_VALUE = unset.
    var overlayX: Int = Int.MIN_VALUE,
    var overlayY: Int = Int.MIN_VALUE,
    var overlayWidth: Int = Int.MIN_VALUE,
    var overlayHeight: Int = Int.MIN_VALUE,
    var speedMode: String = "BALANCED",
    var translationStyle: String = "NETFLIX_MSA",
    var voicePersona: String = "CINEMA_CALM",
    var femaleVoice: String = "Aoede",
    var overlayStyle: String = "NETFLIX_CLEAN",
    var accentPreset: String = "PURPLE_LUXE",
    var dialogueOnly: Boolean = true,
    var voiceFocusFilter: Boolean = true,
    var manualGainDb: Int = 0,
    var maxQueueDelayMs: Int = 1200,
    var dubbingSpeedSync: Boolean = true,
    var autoReconnect: Boolean = true,
    var saveHistory: Boolean = true,
    var recapSeconds: Int = 30,
    var ghostAutoFade: Boolean = false,
    var showOriginalText: Boolean = false,
) {
    val normalizedTargetLanguage: String
        get() = normalizeTargetLanguage(targetLanguage)

    /** The two-way pair language, or null for one-way translation. */
    val normalizedPairLanguage: String?
        get() = pairLanguage.takeIf { it.isNotBlank() }?.let { normalizeTargetLanguage(it) }

    /** The language the model translates into for the current direction. */
    val effectiveTargetLanguage: String
        get() = normalizedPairLanguage
            ?.takeIf { liveDirection == "b2a" && canToggleDirection }
            ?: normalizedTargetLanguage

    /**
     * Whether the direction swap exists: only for a two-way pair of two
     * different languages. One-way translation just has an output language.
     */
    val canToggleDirection: Boolean
        get() = normalizedPairLanguage.let { it != null && it != normalizedTargetLanguage }

    /** Both directions at once (two sessions); needs a two-way pair. */
    val isAutoTwoWay: Boolean
        get() = autoTwoWay && canToggleDirection

    /** Whether the ⇄ swap is offered: a two-way pair translated one way at a time. */
    val canSwapDirection: Boolean
        get() = canToggleDirection && !autoTwoWay

    /**
     * Output language of each Live session: just the current direction's,
     * or in automatic two-way mode the target language and then the pair
     * language.
     */
    val sessionTargets: List<String>
        get() = if (isAutoTwoWay) {
            listOfNotNull(normalizedTargetLanguage, normalizedPairLanguage)
        } else {
            listOf(effectiveTargetLanguage)
        }

    /** Flip Live direction (a2b ↔ b2a) in place. */
    fun toggleDirection() {
        liveDirection = if (liveDirection == "b2a") "a2b" else "b2a"
    }

    /**
     * Human-readable direction badge shared by the main screen, the overlay
     * and the minimized pill: "中 → EN" (or reversed) for a two-way pair,
     * "中 ⇄ EN" when both ways run at once, or just "→ EN" for one-way
     * translation, whatever the source.
     */
    fun directionLabel(): String {
        val targetName = Languages.shortNameFor(normalizedTargetLanguage)
        val pair = normalizedPairLanguage
        if (pair == null || !canToggleDirection) return "→ $targetName"
        val pairName = Languages.shortNameFor(pair)
        if (autoTwoWay) return "$targetName ⇄ $pairName"
        return if (liveDirection == "b2a") "$targetName → $pairName" else "$pairName → $targetName"
    }

    companion object {
        const val DEFAULT_API_BASE = "https://generativelanguage.googleapis.com"
        const val SIMPLIFIED_CHINESE = "zh-CN"
        const val DEFAULT_LIVE_MODEL = "gemini-4-live-translate"
        /** The default before [DEFAULT_LIVE_MODEL]; see [migrateLiveModel]. */
        private const val PREVIOUS_DEFAULT_LIVE_MODEL = "gemini-3.5-live-translate-preview"
        /**
         * Version mark written by [save]; prefs without one read as 0.
         *  - 1: saved by a build whose default model is Gemini 4.
         */
        private const val SETTINGS_VERSION = 1
        /** Upper bound of [latestSentenceCount]. */
        const val MAX_LATEST_SENTENCES = 3
        const val MAX_AUDIO_CHUNK_SETTING = 100
        const val MAX_LATENCY_QUEUE_SETTING = 1800
        const val MAX_AUDIO_SENSITIVITY_SETTING = 100
        val FEMALE_VOICES = setOf("Aoede", "Despina", "Sulafat", "Vindemiatrix", "Leda", "Callirrhoe", "Kore", "Autonoe", "Achernar", "Erinome")
        /** 0 means 20 ms, then each setting step adds 1 ms. */
        fun audioChunkMillis(value: Int): Int = 20 + value.coerceIn(0, MAX_AUDIO_CHUNK_SETTING)
        /** 0 means a 100 ms practical queue budget. */
        fun latencyQueueMillis(value: Int): Int = 100 + value.coerceIn(0, MAX_LATENCY_QUEUE_SETTING)
        private const val PREFS_NAME = "livebuddy_settings"

        /** Backing preferences file for [load] / [save]; also for change listeners. */
        fun prefs(context: Context): SharedPreferences =
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        private fun secureKeyPrefs(context: Context): SharedPreferences {
            val masterKey = MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            return EncryptedSharedPreferences.create(
                context,
                "nabd_secure_keys",
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
            )
        }

        private fun readSecureApiKey(context: Context, prefs: SharedPreferences): String {
            return try {
                val secure = secureKeyPrefs(context)
                val value = secure.getString("gemini_api_key", null)
                if (value != null) value else {
                    // One-time migration from the original project's plaintext preference.
                    val legacy = prefs.getString("api_key", "") ?: ""
                    if (legacy.isNotBlank()) secure.edit().putString("gemini_api_key", legacy).apply()
                    prefs.edit().remove("api_key").apply()
                    legacy
                }
            } catch (_: Exception) {
                // Compatibility fallback for devices where Android Keystore is unavailable.
                prefs.getString("api_key", "") ?: ""
            }
        }

        private fun writeSecureApiKey(context: Context, value: String, prefs: SharedPreferences) {
            try {
                secureKeyPrefs(context).edit().putString("gemini_api_key", value).apply()
                prefs.edit().remove("api_key").apply()
            } catch (_: Exception) {
                // Keep the app usable on unsupported/locked-down Keystore implementations.
                prefs.edit().putString("api_key", value).apply()
            }
        }

        fun load(context: Context): AppSettings {
            val prefs = prefs(context)
            val savedApiKey = readSecureApiKey(context, prefs)
            val oldMode = prefs.getString("mode", "live") ?: "live"
            val rawTargetLanguage = prefs.getString("target_language", "ar")
                ?: "ar"
            val migratedTargetLanguage = when (oldMode) {
                "bili_zh_en" -> "en"
                "bili_zh_jp" -> "ja"
                else -> rawTargetLanguage
            }
            val oldBiliModel = prefs.getString("bili_model", null)
            val rawLiveModel = prefs.getString(
                "live_model",
                oldBiliModel ?: DEFAULT_LIVE_MODEL,
            ) ?: DEFAULT_LIVE_MODEL
            val rawDirection = prefs.getString(
                "live_direction",
                prefs.getString("bili_direction", "a2b"),
            ) ?: "a2b"
            // Migrate older defaults that may have been persisted on a
            // previous install (see migrateLiveModel).
            val liveModel = migrateLiveModel(rawLiveModel, prefs.getInt("settings_version", 0))
            // Nabd AI captures app/system playback only. Migrate legacy
            // microphone selections to the supported system-audio source.
            val audioSource = "system"
            return AppSettings(
                apiKey = savedApiKey,
                apiBase = prefs.getString("api_base", DEFAULT_API_BASE) ?: DEFAULT_API_BASE,
                targetLanguage = normalizeTargetLanguage(migratedTargetLanguage),
                arabicDialect = prefs.getString("arabic_dialect", "msa")
                    ?.takeIf { it == "baghdadi" || it == "msa" } ?: "msa",
                audioSource = audioSource,
                capturePackage = prefs.getString("capture_package", "") ?: "",
                fontSize = prefs.getInt("font_size", 16),
                bgOpacity = prefs.getFloat("bg_opacity", 0.6f),
                // "echo_target" historically controlled both local playback
                // and the API's same-language echo. It now feeds
                // playTranslation only; the API flag moved to its own key.
                playTranslation = prefs.getBoolean("echo_target", false),
                echoTargetLanguage = prefs.getBoolean("echo_same_language", false),
                playbackVolume = prefs.getFloat("playback_volume", 0.8f),
                // "show_original" (a boolean) predates the three-way mode.
                captionMode = CaptionMode.fromKey(prefs.getString("caption_mode", null))
                    ?: if (prefs.getBoolean("show_original", false)) CaptionMode.BOTH
                    else CaptionMode.TRANSLATION,
                showLatestOnly = prefs.getBoolean("latest_only", false),
                latestSentenceCount = prefs.getInt("latest_sentence_count", 1)
                    .coerceIn(1, MAX_LATEST_SENTENCES),
                liveModel = liveModel,
                // One-way unless a pair language is set. Before this setting
                // existed a target other than Simplified Chinese was always
                // swappable with it; saved setups keep that pair.
                pairLanguage = prefs.getString("pair_language", "") ?: "",
                liveDirection = normalizeDirection(rawDirection),
                autoTwoWay = prefs.getBoolean("auto_two_way", false),
                audioChunkSize = prefs.getInt("audio_chunk_size", 0).coerceIn(0, MAX_AUDIO_CHUNK_SETTING),
                maximumLatencyQueue = prefs.getInt("maximum_latency_queue", 0).coerceIn(0, MAX_LATENCY_QUEUE_SETTING),
                audioInputSensitivity = prefs.getInt("audio_input_sensitivity", 0).coerceIn(0, MAX_AUDIO_SENSITIVITY_SETTING),
                overlayX = prefs.getInt("overlay_x", Int.MIN_VALUE),
                overlayY = prefs.getInt("overlay_y", Int.MIN_VALUE),
                overlayWidth = prefs.getInt("overlay_width", Int.MIN_VALUE),
                overlayHeight = prefs.getInt("overlay_height", Int.MIN_VALUE),
                speedMode = prefs.getString("speed_mode", "BALANCED") ?: "BALANCED",
                translationStyle = prefs.getString("translation_style", "NETFLIX_MSA") ?: "NETFLIX_MSA",
                voicePersona = prefs.getString("voice_persona", "CINEMA_CALM") ?: "CINEMA_CALM",
                femaleVoice = prefs.getString("female_voice", "Aoede") ?: "Aoede",
                overlayStyle = prefs.getString("overlay_style", "NETFLIX_CLEAN") ?: "NETFLIX_CLEAN",
                accentPreset = prefs.getString("accent_preset", "PURPLE_LUXE") ?: "PURPLE_LUXE",
                dialogueOnly = prefs.getBoolean("dialogue_only", true),
                voiceFocusFilter = prefs.getBoolean("voice_focus_filter", true),
                manualGainDb = prefs.getInt("manual_gain_db", 0).coerceIn(-6, 14),
                maxQueueDelayMs = prefs.getInt("max_queue_delay_ms", 1200).coerceIn(100, 5000),
                dubbingSpeedSync = prefs.getBoolean("dubbing_speed_sync", true),
                autoReconnect = prefs.getBoolean("auto_reconnect", true),
                saveHistory = prefs.getBoolean("save_history", true),
                recapSeconds = prefs.getInt("recap_seconds", 30).coerceIn(10, 60),
                ghostAutoFade = prefs.getBoolean("ghost_auto_fade", false),
                showOriginalText = prefs.getBoolean("show_original_text", false),
            )
        }

        /**
         * Map deprecated/legacy model strings to their current
         * equivalents. Returns the input unchanged if no migration is
         * needed. [settingsVersion] is the stored [SETTINGS_VERSION] mark.
         */
        private fun migrateLiveModel(raw: String, settingsVersion: Int): String {
            val model = raw.trim()
            return when (model) {
                // Model names that were temporarily shipped as defaults but
                // don't exist on the API. Migrate to the current default.
                "gemini-3-flash-live",
                "gemini-2.0-flash-live",
                "gemini-2.5-flash-live",
                "gemini-2.5-flash-live-preview",
                "gemini-3.1-flash-live-preview" -> DEFAULT_LIVE_MODEL
                "" -> DEFAULT_LIVE_MODEL
                // Every save writes the model, so prefs from before the
                // Gemini 4 default hold 3.5 whether or not anyone chose it:
                // upgrade those. Prefs saved since carry the version mark,
                // so a user who picks 3.5 again keeps it.
                PREVIOUS_DEFAULT_LIVE_MODEL ->
                    if (settingsVersion < 1) DEFAULT_LIVE_MODEL else model
                else -> model
            }
        }

        fun normalizeTargetLanguage(raw: String): String =
            when (raw.trim()) {
                // Simplified Chinese keeps the legacy app code (documented
                // spelling zh-Hans maps onto it); bare "pt" predates the
                // official split into pt-BR / pt-PT.
                "zh", "zh-Hans" -> "zh-CN"
                "pt" -> "pt-BR"
                else -> raw.trim().ifBlank { "ar" }
            }

        fun normalizeDirection(raw: String): String =
            if (raw == "b2a") "b2a" else "a2b"

        /**
         * Persist only the overlay geometry keys. The overlay holds its own
         * settings snapshot which may lag behind unrelated changes, so it
         * must not write the whole [AppSettings] back.
         */
        fun saveOverlayGeometry(context: Context, x: Int, y: Int, width: Int, height: Int) {
            prefs(context).edit {
                putInt("overlay_x", x)
                putInt("overlay_y", y)
                putInt("overlay_width", width)
                putInt("overlay_height", height)
            }
        }
    }

    /**
     * Persist the user-facing settings. The overlay geometry is owned by
     * [saveOverlayGeometry] and deliberately not written here, so a screen
     * saving an older snapshot can't move the window back. Callers should
     * start from a fresh [load] so other fields changed meanwhile survive.
     */
    fun save(context: Context) {
        val backingPrefs = prefs(context)
        writeSecureApiKey(context, apiKey, backingPrefs)
        backingPrefs.edit {
            remove("api_key")
            putString("api_base", apiBase)
            putString("target_language", normalizeTargetLanguage(targetLanguage))
            putString("arabic_dialect", if (arabicDialect == "baghdadi") "baghdadi" else "msa")
            putString("audio_source", audioSource)
            putString("capture_package", capturePackage)
            putInt("font_size", fontSize)
            putFloat("bg_opacity", bgOpacity)
            putBoolean("echo_target", playTranslation)
            putBoolean("echo_same_language", echoTargetLanguage)
            putFloat("playback_volume", playbackVolume)
            putString("caption_mode", captionMode.key)
            remove("show_original")
            putBoolean("latest_only", showLatestOnly)
            putInt("latest_sentence_count", latestSentenceCount.coerceIn(1, MAX_LATEST_SENTENCES))
            putString("live_model", liveModel.trim().ifBlank { DEFAULT_LIVE_MODEL })
            putInt("settings_version", SETTINGS_VERSION)
            putString("pair_language", normalizedPairLanguage ?: "")
            putString("live_direction", normalizeDirection(liveDirection))
            putBoolean("auto_two_way", autoTwoWay)
            putInt("audio_chunk_size", audioChunkSize.coerceIn(0, MAX_AUDIO_CHUNK_SETTING))
            putInt("maximum_latency_queue", maximumLatencyQueue.coerceIn(0, MAX_LATENCY_QUEUE_SETTING))
            putInt("audio_input_sensitivity", audioInputSensitivity.coerceIn(0, MAX_AUDIO_SENSITIVITY_SETTING))
            putString("speed_mode", speedMode.takeIf { it in setOf("TURBO", "BALANCED", "ACCURATE") } ?: "BALANCED")
            putString("translation_style", translationStyle.takeIf { it in setOf("NETFLIX_MSA", "SIMPLE_AR", "IRAQI", "EMOTIONAL", "CONCISE", "LITERAL") } ?: "NETFLIX_MSA")
            putString("voice_persona", voicePersona.takeIf { it in setOf("WARM_INTIMATE", "ROMANTIC_EXPRESSIVE", "NIGHT_WHISPER", "CINEMA_CALM") } ?: "CINEMA_CALM")
            putString("female_voice", femaleVoice.takeIf { it in FEMALE_VOICES } ?: "Aoede")
            putString("overlay_style", overlayStyle.takeIf { it in setOf("NETFLIX_CLEAN", "GLASS_DARK", "CINEMA_PURPLE", "CUSTOM") } ?: "NETFLIX_CLEAN")
            putString("accent_preset", accentPreset.takeIf { it in setOf("PURPLE_LUXE", "CYAN_NEON", "ROSE_GOLD", "EMERALD") } ?: "PURPLE_LUXE")
            putBoolean("dialogue_only", dialogueOnly)
            putBoolean("voice_focus_filter", voiceFocusFilter)
            putInt("manual_gain_db", manualGainDb.coerceIn(-6, 14))
            putInt("max_queue_delay_ms", maxQueueDelayMs.coerceIn(100, 5000))
            putBoolean("dubbing_speed_sync", dubbingSpeedSync)
            putBoolean("auto_reconnect", autoReconnect)
            putBoolean("save_history", saveHistory)
            putInt("recap_seconds", recapSeconds.coerceIn(10, 60))
            putBoolean("ghost_auto_fade", ghostAutoFade)
            putBoolean("show_original_text", showOriginalText)
            putString("mode", "live")
            remove("bili_model")
            remove("bili_direction")
        }
    }
}
