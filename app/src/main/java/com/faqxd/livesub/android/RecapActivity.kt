package com.faqxd.livesub.android

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import com.faqxd.livesub.android.data.AppSettings
import com.faqxd.livesub.android.transcript.TranscriptRecorder
import com.faqxd.livesub.android.transcript.TranscriptStore

/** Shows the most recent translated dialogue while the live session is running. */
class RecapActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val settings = AppSettings.load(this)
        val cutoff = System.currentTimeMillis() - settings.recapSeconds * 1000L
        val lines = TranscriptStore.snapshot()
            .filterIsInstance<TranscriptRecorder.Line>()
            .filter { it.stream == TranscriptRecorder.Stream.TRANSLATION && it.at >= cutoff }
            .sortedBy { it.at }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 28, 24, 24)
            setBackgroundColor(Color.rgb(9, 7, 16))
        }
        root.addView(TextView(this).apply {
            text = "شنو كال؟ — آخر ${settings.recapSeconds} ثانية"
            textSize = 20f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        })
        root.addView(TextView(this).apply {
            text = lines.joinToString("\n\n") { it.text }.ifBlank { "ماكو كلام مترجم بهالفترة." }
            textSize = 18f
            setTextColor(Color.rgb(248, 246, 255))
            setPadding(0, 24, 0, 0)
        }, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(TextView(this).apply {
            text = "إغلاق"
            textSize = 16f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setPadding(12, 16, 12, 12)
            setOnClickListener { finish() }
        })
        setContentView(root)
    }
}
