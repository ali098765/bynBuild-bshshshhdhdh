package com.faqxd.livesub.android.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.faqxd.livesub.android.data.AccentPreset

private val Deep = Color(0xFF090710)
private val Surface = Color(0xFF130E21)
private val Card = Color(0xFF1A132D)
private val PrimaryText = Color(0xFFF8F6FF)
private val SecondaryText = Color(0xFFB7ACD4)

@Composable
fun NabdTheme(
    accentPreset: AccentPreset = AccentPreset.PURPLE_LUXE,
    content: @Composable () -> Unit,
) {
    val scheme = darkColorScheme(
        primary = Color(accentPreset.primary),
        secondary = Color(accentPreset.secondary),
        background = Deep,
        surface = Surface,
        surfaceVariant = Card,
        onPrimary = Color.White,
        onBackground = PrimaryText,
        onSurface = PrimaryText,
        onSurfaceVariant = SecondaryText,
    )
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
