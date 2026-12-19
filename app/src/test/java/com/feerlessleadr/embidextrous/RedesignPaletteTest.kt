package com.feerlessleadr.embidextrous

import com.feerlessleadr.embidextrous.data.PluginHue
import com.feerlessleadr.embidextrous.data.Service
import com.feerlessleadr.embidextrous.ui.Palette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The redesign's contrast rules (C:\dev\_docs\DESIGN-STANDARDS.md): text on a colour at least 4.5, an accent against its surface at least 3. */
class RedesignPaletteTest {
    @Test
    fun everyHueIsReadableInBothThemes() {
        for (hue in PluginHue.entries) for (dark in listOf(true, false)) {
            val r = Palette.roles(hue, dark)
            val surface = Palette.surface(dark)
            val card = if (dark) Palette.DarkCard else Palette.LightCard
            val label = "${hue.name} dark=$dark"
            assertTrue("$label text on accent", Palette.contrast(r.onAccent, r.accent) >= 4.5)
            assertTrue("$label text on container", Palette.contrast(r.onContainer, r.container) >= 4.5)
            assertTrue("$label accent on background", Palette.contrast(r.accent, surface) >= 3.0)
            assertTrue("$label accent on card", Palette.contrast(r.accent, card) >= 3.0)
        }
    }

    @Test
    fun everySchemeColourIsSetAndTintIsOff() {
        for (hue in PluginHue.entries) for (dark in listOf(true, false)) {
            val s = Palette.scheme(Palette.roles(hue, dark), dark)
            assertEquals(0f, s.surfaceTint.alpha, 0f)
            assertTrue(Palette.contrast(s.onSurface, s.surface) >= 7.0)
            assertTrue(Palette.contrast(s.onSurfaceVariant, s.surface) >= 4.5)
        }
    }

    @Test
    fun eachServiceHasADefaultAndKeysRoundTrip() {
        for (s in Service.entries) assertEquals(s, Service.fromKey(s.key))
        for (h in PluginHue.entries) assertEquals(h, PluginHue.fromName(h.name))
    }
}
