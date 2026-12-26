package com.faqxd.livesub.android.data

/** Stable identifiers for the user-selectable Nabd AI processing modes. */
enum class SpeedMode(val chunkMs: Int) {
    TURBO(100), BALANCED(150), ACCURATE(200)
}

enum class TranslationStyle {
    NETFLIX_MSA, SIMPLE_AR, IRAQI, EMOTIONAL, CONCISE, LITERAL
}

enum class VoicePersona {
    WARM_INTIMATE, ROMANTIC_EXPRESSIVE, NIGHT_WHISPER, CINEMA_CALM
}

enum class OverlayStyle {
    NETFLIX_CLEAN, GLASS_DARK, CINEMA_PURPLE, CUSTOM
}

enum class AccentPreset(val primary: Long, val secondary: Long) {
    PURPLE_LUXE(0xFF9333EA, 0xFFC026D3),
    CYAN_NEON(0xFF06B6D4, 0xFF3B82F6),
    ROSE_GOLD(0xFFEC4899, 0xFFF43F5E),
    EMERALD(0xFF10B981, 0xFF14B8A6)
}

data class FemaleVoiceOption(val id: String, val displayName: String = id) {
    companion object {
        val curated = listOf("Aoede", "Despina", "Sulafat", "Vindemiatrix", "Leda", "Callirrhoe", "Kore", "Autonoe", "Achernar", "Erinome").map(::FemaleVoiceOption)
    }
}

data class GlossaryEntry(val source: String, val translation: String)

data class AppProfile(
    val id: String,
    val title: String,
    val speedMode: SpeedMode,
    val translationStyle: TranslationStyle,
    val voicePersona: VoicePersona,
    val dialogueOnly: Boolean = true,
    val dubbingEnabled: Boolean = true
) {
    fun applyTo(settings: AppSettings) {
        settings.speedMode = speedMode.name
        settings.translationStyle = translationStyle.name
        settings.voicePersona = voicePersona.name
        settings.dialogueOnly = dialogueOnly
        settings.playTranslation = dubbingEnabled
    }

    companion object {
        val presets = listOf(
            AppProfile("netflix", "أفلام Netflix", SpeedMode.BALANCED, TranslationStyle.NETFLIX_MSA, VoicePersona.CINEMA_CALM),
            AppProfile("night", "مشاهدة ليلية همس", SpeedMode.ACCURATE, TranslationStyle.NETFLIX_MSA, VoicePersona.NIGHT_WHISPER),
            AppProfile("series", "مسلسلات طويلة", SpeedMode.BALANCED, TranslationStyle.NETFLIX_MSA, VoicePersona.WARM_INTIMATE),
            AppProfile("free_fast", "الوضع المجاني السريع", SpeedMode.TURBO, TranslationStyle.CONCISE, VoicePersona.CINEMA_CALM),
            AppProfile("silent", "ترجمة صامتة فقط", SpeedMode.TURBO, TranslationStyle.CONCISE, VoicePersona.CINEMA_CALM, dubbingEnabled = false),
            AppProfile("iraqi", "لهجة عراقية حيوية", SpeedMode.BALANCED, TranslationStyle.IRAQI, VoicePersona.WARM_INTIMATE)
        )
    }
}

/** Shared visual palette used by native Views and Compose screens. */
object NabdPalette {
    const val BG_DEEP = 0xFF090710
    const val BG_SURFACE = 0xFF130E21
    const val BG_CARD = 0xFF1A132D
    const val BG_CARD_ALT = 0xFF23193B
    const val BORDER_SUBTLE = 0xFF332654
    const val TEXT_PRIMARY = 0xFFF8F6FF
    const val TEXT_SECONDARY = 0xFFB7ACD4
    const val TEXT_MUTED = 0xFF8175A2
}
