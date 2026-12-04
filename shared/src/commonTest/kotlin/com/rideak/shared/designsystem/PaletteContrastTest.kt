package com.rideak.shared.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The contrast table of docs/design-system.md, measured: every text pair of both sheets passes WCAG AA. */
class PaletteContrastTest {
    private val paper = RideakColors()
    private val night = paper.copy(paper = false)

    private fun ratio(
        a: Color,
        b: Color,
    ): Float {
        val (light, dark) = listOf(a.luminance(), b.luminance()).sortedDescending()
        return (light + 0.05f) / (dark + 0.05f)
    }

    private fun assertAa(
        text: Color,
        on: Color,
        what: String,
    ) {
        val measured = ratio(text, on)
        assertTrue(measured >= AA, "$what reaches only $measured to 1")
    }

    @Test
    fun menusAreInkOnMangaWhitePaper() {
        assertEquals(paper.night, paper.textPrimary)
        assertEquals(paper.mangaWhite, paper.background)
        assertEquals(paper.night, paper.line)
    }

    @Test
    fun rideModeKeepsTheNightSheet() {
        assertEquals(night.mangaWhite, night.textPrimary)
        assertEquals(night.night, night.background)
        assertEquals(night.nightSurface, night.surface)
    }

    @Test
    fun textOnBothSheetsPassesAa() {
        listOf(paper, night).forEach { sheet ->
            val name = if (sheet.paper) "paper" else "night"
            assertAa(sheet.textPrimary, sheet.background, "$name primary text")
            assertAa(sheet.textSecondary, sheet.background, "$name secondary text")
            assertAa(sheet.textPrimary, sheet.surface, "$name text on a panel")
            assertAa(sheet.textSecondary, sheet.surface, "$name secondary text on a panel")
            assertAa(sheet.textPrimary, sheet.surfaceSunken, "$name text in a well")
        }
    }

    @Test
    fun inkOnEveryFlatFillPassesAa() {
        listOf(paper.exploration, paper.nature, paper.action, paper.reward).forEach { fill ->
            assertAa(paper.onAccent, fill, "ink on $fill")
        }
    }

    @Test
    fun paletteColoursAreNeverTextOnPaper() {
        // Why the paper sheet writes in ink only: none of the four reaches AA as text on Manga White.
        listOf(paper.exploration, paper.nature, paper.action, paper.reward).forEach { colour ->
            assertTrue(ratio(colour, paper.mangaWhite) < AA, "$colour would pass as text: the table needs updating")
        }
    }

    private companion object {
        const val AA = 4.5f
    }
}
