package io.github.skavos.calmlauncher.feature.search

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CalculatorTest {

    private fun eval(s: String) = Calculator.evaluate(s)

    @Test
    fun `basic arithmetic with precedence`() {
        assertEquals(14.0, eval("2+3*4")!!, 1e-9)
        assertEquals(20.0, eval("(2+3)*4")!!, 1e-9)
        assertEquals(2.5, eval("10/4")!!, 1e-9)
        assertEquals(-1.0, eval("2-3")!!, 1e-9)
    }

    @Test
    fun `decimal comma, unicode operators, power and percent`() {
        assertEquals(10.0, eval("2,5*4")!!, 1e-9)
        assertEquals(6.0, eval("12÷2")!!, 1e-9)
        assertEquals(6.0, eval("2×3")!!, 1e-9)
        assertEquals(512.0, eval("2^3^2")!!, 1e-9)
        assertEquals(19.0, eval("100*19%")!!, 1e-9)
        assertEquals(-6.0, eval("-2*3")!!, 1e-9)
    }

    @Test
    fun `non-expressions yield null`() {
        assertNull(eval(""))
        assertNull(eval("42"))
        assertNull(eval("Kilo"))
        assertNull(eval("2+"))
        assertNull(eval("(2+3"))
        assertNull(eval("1/0"))
        assertNull(eval("db"))
    }

    @Test
    fun `results are formatted the German way`() {
        assertEquals("2,5", Calculator.format(2.5))
        assertEquals("1.000", Calculator.format(1000.0))
        assertEquals("0,3", Calculator.format(0.1 + 0.2))
        assertEquals("-4", Calculator.format(-4.0))
    }
}
