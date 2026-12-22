package ai.elimu.vitabu.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DominantColorParserTest {

    @Test
    fun parsesRgbString() {
        assertEquals(0xFF878673.toInt(), parseDominantColor("135,134,115"))
    }

    @Test
    fun returnsNullForMissingOrMalformedValues() {
        assertNull(parseDominantColor(null))
        assertNull(parseDominantColor(""))
        assertNull(parseDominantColor("135,134"))
        assertNull(parseDominantColor("135,134,256"))
        assertNull(parseDominantColor("red,green,blue"))
    }
}
