package yokai.presentation.theme

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class GlassMaterialTest {
    @Test
    fun `reduced transparency overrides either tint and translucent controls retain a legible base`() {
        assertEquals(255, glassOpacity(reduceTransparency = true, strongTint = false))
        assertEquals(255, glassOpacity(reduceTransparency = true, strongTint = true))
        assertTrue(glassOpacity(false, true) > glassOpacity(false, false))
        assertTrue(glassOpacity(false, false) >= 230)
    }
}
