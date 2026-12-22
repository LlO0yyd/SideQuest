package com.example

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.example.data.model.AccentKey
import com.example.ui.theme.accentPaletteFor
import org.junit.Assert.*
import org.junit.Test

/**
 * SideQuest core model & theme accent contrast tests.
 */
class ExampleUnitTest {
  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }

  @Test
  fun `accentKey resolves all curated options and falls back to Quest Gold`() {
    assertEquals(6, AccentKey.entries.size)
    AccentKey.entries.forEach { key ->
      assertEquals(key, AccentKey.fromRaw(key.name))
    }
    assertEquals(AccentKey.QUEST_GOLD, AccentKey.fromRaw(null))
    assertEquals(AccentKey.QUEST_GOLD, AccentKey.fromRaw("UNKNOWN_ACCENT"))
  }

  @Test
  fun `all 6 dark and light accent palettes meet WCAG AA foreground contrast`() {
    fun contrastRatio(a: Color, b: Color): Float {
      val la = a.luminance()
      val lb = b.luminance()
      return (maxOf(la, lb) + 0.05f) / (minOf(la, lb) + 0.05f)
    }

    AccentKey.entries.forEach { key ->
      listOf(true, false).forEach { isDark ->
        val spec = accentPaletteFor(key.name, isDark)
        val buttonContrast = contrastRatio(spec.primary, spec.onPrimary)
        val containerContrast = contrastRatio(spec.container, spec.onContainer)
        assertTrue(
          "Expected >= 4.5 button contrast for ${key.name} (dark=$isDark), got $buttonContrast",
          buttonContrast >= 4.5f
        )
        assertTrue(
          "Expected >= 4.5 container contrast for ${key.name} (dark=$isDark), got $containerContrast",
          containerContrast >= 4.5f
        )
      }
    }
  }
}
