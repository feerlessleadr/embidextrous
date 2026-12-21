package com.feerlessleadr.embidextrous.ui

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.feerlessleadr.embidextrous.data.PluginHue
import com.feerlessleadr.embidextrous.data.Service

/** The colours of one service in one theme: the accent (bars, active pill, buttons), text on it, and the soft tint (cards) with its text. */
data class AccentRoles(val accent: Color, val onAccent: Color, val container: Color, val onContainer: Color)

/**
 * The redesign's colours (docs/redesign-proposal.md). Rules from C:\dev\_docs\DESIGN-STANDARDS.md: dark uses the same recipe as light, with saturated
 * mid-tone accents; surfaces carry only a faint hint of colour; Material's default surface tint is off; every text colour is chosen by contrast
 * (text on a colour at least 4.5, an accent against its surface at least 3) and unit tested in `PaletteTest`.
 */
object Palette {
    // Surfaces: near-black navy like Sightline; a cool off-white for light.
    val DarkBackground = Color(0xFF0B0D10)
    val DarkCard = Color(0xFF14181D)
    val DarkCard2 = Color(0xFF1C2229)
    val DarkLine = Color(0xFF262E38)
    val DarkText = Color(0xFFE8EDF2)
    val DarkMuted = Color(0xFF8B97A5)

    val LightBackground = Color(0xFFF4F6F8)
    val LightCard = Color(0xFFFFFFFF)
    val LightCard2 = Color(0xFFE9EDF1)
    val LightLine = Color(0xFFDDE3E9)
    val LightText = Color(0xFF14181D)
    val LightMuted = Color(0xFF5B6672)

    private fun hsl(h: Float, s: Float, l: Float) = Color.hsl(h.mod(360f), s.coerceIn(0f, 1f), l.coerceIn(0f, 1f))

    fun contrast(a: Color, b: Color): Float {
        val hi = maxOf(a.luminance(), b.luminance())
        val lo = minOf(a.luminance(), b.luminance())
        return (hi + 0.05f) / (lo + 0.05f)
    }

    fun surface(dark: Boolean): Color = if (dark) DarkBackground else LightBackground

    /** Text on a colour: whichever of near-black and white reads better. */
    private fun textOn(c: Color): Color = if (contrast(c, Color.White) >= contrast(c, DarkBackground)) Color.White else DarkBackground

    fun roles(hue: PluginHue, dark: Boolean): AccentRoles {
        val h = hue.hue
        val s = hue.saturation
        if (dark) {
            // Mid-tone accent; nudged lighter until dark text on it passes 4.5 (a dark button on a vivid colour), and never below 3 against the page.
            var l = 0.62f
            var accent = hsl(h, s, l)
            while (contrast(accent, DarkBackground) < 4.5f && l < 0.9f) { l += 0.01f; accent = hsl(h, s, l) }
            val onAccent = DarkBackground
            val container = hsl(h, s * 0.55f, 0.14f)
            var tl = 0.72f
            var onContainer = hsl(h, s, tl)
            while (contrast(onContainer, container) < 4.5f && tl < 0.97f) { tl += 0.01f; onContainer = hsl(h, s, tl) }
            return AccentRoles(accent, onAccent, container, onContainer)
        }
        // Light: the accent is deep enough for white text (4.5), which also keeps it well above 3 against the page.
        var l = 0.46f
        var accent = hsl(h, s, l)
        while (contrast(accent, Color.White) < 4.5f && l > 0.1f) { l -= 0.01f; accent = hsl(h, s, l) }
        val container = hsl(h, s, 0.93f)
        var tl = 0.32f
        var onContainer = hsl(h, s, tl)
        while (contrast(onContainer, container) < 4.5f && tl > 0.05f) { tl -= 0.01f; onContainer = hsl(h, s, tl) }
        return AccentRoles(accent, Color.White, container, onContainer)
    }

    /** A whole Material colour scheme: neutral surfaces, with [roles] as the primary, secondary and tertiary colours. */
    fun scheme(roles: AccentRoles, dark: Boolean): ColorScheme = if (dark) {
        darkColorScheme(
            primary = roles.accent, onPrimary = roles.onAccent, primaryContainer = roles.container, onPrimaryContainer = roles.onContainer,
            secondary = roles.accent, onSecondary = roles.onAccent, secondaryContainer = roles.container, onSecondaryContainer = roles.onContainer,
            tertiary = roles.accent, onTertiary = roles.onAccent, tertiaryContainer = roles.container, onTertiaryContainer = roles.onContainer,
            background = DarkBackground, onBackground = DarkText, surface = DarkBackground, onSurface = DarkText,
            surfaceVariant = DarkCard2, onSurfaceVariant = DarkMuted, outline = Color(0xFF6B7684), outlineVariant = DarkLine,
            error = Color(0xFFFF6B6B), onError = DarkBackground, errorContainer = Color(0xFF3A1416), onErrorContainer = Color(0xFFFFB4B4),
            surfaceTint = Color.Transparent,
            surfaceDim = DarkBackground, surfaceBright = Color(0xFF232B33),
            surfaceContainerLowest = DarkBackground, surfaceContainerLow = Color(0xFF101418), surfaceContainer = DarkCard,
            surfaceContainerHigh = DarkCard2, surfaceContainerHighest = Color(0xFF232B33),
            inverseSurface = DarkText, inverseOnSurface = DarkCard, inversePrimary = roles.accent,
        )
    } else {
        lightColorScheme(
            primary = roles.accent, onPrimary = roles.onAccent, primaryContainer = roles.container, onPrimaryContainer = roles.onContainer,
            secondary = roles.accent, onSecondary = roles.onAccent, secondaryContainer = roles.container, onSecondaryContainer = roles.onContainer,
            tertiary = roles.accent, onTertiary = roles.onAccent, tertiaryContainer = roles.container, onTertiaryContainer = roles.onContainer,
            background = LightBackground, onBackground = LightText, surface = LightBackground, onSurface = LightText,
            surfaceVariant = LightCard2, onSurfaceVariant = LightMuted, outline = Color(0xFF737E8A), outlineVariant = LightLine,
            error = Color(0xFFC62828), onError = Color.White, errorContainer = Color(0xFFFFE1E1), onErrorContainer = Color(0xFF7A1010),
            surfaceTint = Color.Transparent,
            surfaceDim = Color(0xFFE2E7EC), surfaceBright = LightCard,
            surfaceContainerLowest = LightCard, surfaceContainerLow = Color(0xFFFAFBFC), surfaceContainer = LightCard,
            surfaceContainerHigh = LightCard2, surfaceContainerHighest = Color(0xFFE2E7EC),
            inverseSurface = Color(0xFF2B3138), inverseOnSurface = Color(0xFFF1F4F7), inversePrimary = roles.accent,
        )
    }
}

/** True while the app draws dark (set once at the top, from the theme setting and the phone). */
val LocalDark = compositionLocalOf { false }

/** The colour each service currently has (its default, or the one picked in Settings). */
val LocalServiceColors = compositionLocalOf<Map<Service, PluginHue>> { emptyMap() }

/** v2: the whole app has one accent colour (docs/redesign-v2.md rule 7). The [Service] argument is kept until the old per-service code is removed. */
val APP_HUE = PluginHue.Violet

@Composable
fun serviceRoles(service: Service): AccentRoles {
    return Palette.roles(APP_HUE, LocalDark.current)
}

/** Draws [content] in [service]'s colour: every Material control inside takes it as its primary colour. */
@Composable
fun SectionTheme(service: Service, content: @Composable () -> Unit) {
    val dark = LocalDark.current
    val roles = serviceRoles(service)
    val darkAccent = Palette.roles(APP_HUE, true).accent
    CompositionLocalProvider(LocalAccentOnDark provides darkAccent) {
        MaterialTheme(colorScheme = Palette.scheme(roles, dark), typography = MaterialTheme.typography, shapes = MaterialTheme.shapes, content = content)
    }
}
