package com.faqxd.livesub.android.transcript

import java.util.ArrayDeque

/** Keeps recent translated lines for the short "شنو كال؟" replay panel. */
class RecapBuffer(
    private val windowMs: Long = 30_000L,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    data class Item(val text: String, val at: Long)
    private val items = ArrayDeque<Item>()

    @Synchronized
    fun add(text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val now = clock()
        items.addLast(Item(clean, now))
        trim(now)
    }

    @Synchronized
    fun recent(seconds: Int = (windowMs / 1000L).toInt()): List<Item> {
        val now = clock()
        val cutoff = now - seconds.coerceIn(10, 60) * 1000L
        trim(now)
        return items.filter { it.at >= cutoff }
    }

    @Synchronized
    fun clear() = items.clear()

    private fun trim(now: Long) {
        val cutoff = now - windowMs.coerceIn(10_000L, 60_000L)
        while (items.isNotEmpty() && items.peekFirst().at < cutoff) items.removeFirst()
    }
}

/** Balanced two-line Arabic caption wrapping; punctuation stays with its word. */
object ArabicSubtitleFormatter {
    fun twoLines(text: String, maxCharsPerLine: Int = 38): String {
        val normalized = text.replace(Regex("\\s+"), " ").trim()
        if (normalized.length <= maxCharsPerLine) return normalized
        val words = normalized.split(' ')
        if (words.size < 2) return normalized.chunked(maxCharsPerLine).take(2).joinToString("\n")
        var first = ""
        var second = ""
        for (word in words) {
            val candidate = if (first.isEmpty()) word else "$first $word"
            if (candidate.length <= maxCharsPerLine && second.isEmpty()) first = candidate
            else second = if (second.isEmpty()) word else "$second $word"
        }
        if (second.isEmpty()) return first
        // Move the last word from line one when it makes the two lines more balanced.
        val firstWords = first.split(' ').toMutableList()
        if (firstWords.size > 1 && kotlin.math.abs(first.length - second.length) > 12) {
            val moved = firstWords.removeAt(firstWords.lastIndex)
            second = "$moved $second"
            first = firstWords.joinToString(" ")
        }
        return listOf(first, second).filter { it.isNotBlank() }.joinToString("\n")
    }
}
