package com.faqxd.livesub.android

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import com.faqxd.livesub.android.data.GlossaryEntry
import com.faqxd.livesub.android.data.GlossaryRepository

class GlossaryActivity : Activity() {
    private lateinit var repository: GlossaryRepository
    private lateinit var list: LinearLayout
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        repository = GlossaryRepository(this)
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(20, 24, 20, 20); setBackgroundColor(Color.rgb(9, 7, 16)) }
        root.addView(TextView(this).apply { text = "قاموس الأسماء والمصطلحات"; textSize = 21f; setTextColor(Color.WHITE) })
        val source = EditText(this).apply { hint = "الكلمة الأصلية أو الاسم"; setTextColor(Color.WHITE); setHintTextColor(0xFFB7ACD4.toInt()) }
        val translated = EditText(this).apply { hint = "الترجمة المطلوبة"; setTextColor(Color.WHITE); setHintTextColor(0xFFB7ACD4.toInt()) }
        root.addView(source); root.addView(translated)
        root.addView(Button(this).apply {
            text = "إضافة إلى القاموس"
            setOnClickListener { repository.put(GlossaryEntry(source.text.toString(), translated.text.toString())); source.text.clear(); translated.text.clear(); render() }
        })
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(list, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(Button(this).apply { text = "إغلاق"; setOnClickListener { finish() } })
        setContentView(root)
        render()
    }
    private fun render() {
        list.removeAllViews()
        repository.all().forEach { entry ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, 8, 0, 8) }
            row.addView(TextView(this).apply { text = "${entry.source}  ←  ${entry.translation}"; textSize = 15f; setTextColor(Color.WHITE) }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            row.addView(Button(this).apply { text = "حذف"; setOnClickListener { repository.remove(entry.source); render() } })
            list.addView(row)
        }
    }
}
