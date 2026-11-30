package org.opennomad.compass

import org.junit.Assert.assertEquals
import org.junit.Test

class CompassMathTest {
    @Test fun normalizeWrapsAround() {
        assertEquals(0f, CompassMath.normalize(360f), 0.001f)
        assertEquals(350f, CompassMath.normalize(-10f), 0.001f)
        assertEquals(10f, CompassMath.normalize(370f), 0.001f)
    }

    @Test fun cardinalDirections() {
        assertEquals("N", CompassMath.cardinal(0f))
        assertEquals("N", CompassMath.cardinal(359f))
        assertEquals("NE", CompassMath.cardinal(45f))
        assertEquals("E", CompassMath.cardinal(90f))
        assertEquals("S", CompassMath.cardinal(180f))
        assertEquals("W", CompassMath.cardinal(270f))
        assertEquals("NW", CompassMath.cardinal(315f))
    }

    @Test fun dmsFormatting() {
        assertEquals("23°30'00\"S", CompassMath.toDms(-23.5, 'N', 'S'))
        assertEquals("46°00'00\"E", CompassMath.toDms(46.0, 'E', 'W'))
    }

    @Test fun decimalFormatting() {
        assertEquals("-23.55052, -46.63333", CompassMath.decimal(-23.55052, -46.63333))
    }
}
