package com.tiza.app.dominio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class CicloEscolarTest {
    private val lunes = LocalDate.of(2026, 2, 2)          // lunes
    private fun d(dias: Long) = lunes.plusDays(dias)

    @Test fun cuentaSeguidoDeLunesAViernes() {
        val c = CicloEscolar(6, lunes, emptySet())
        assertEquals(listOf(1, 2, 3, 4, 5), (0L..4L).map { c.diaDe(d(it)) })
        assertEquals(6, c.diaDe(d(7)))   // lunes siguiente
        assertEquals(1, c.diaDe(d(8)))   // martes siguiente: vuelve a 1
    }

    @Test fun finDeSemanaNoTieneNumero() {
        val c = CicloEscolar(6, lunes, emptySet())
        assertNull(c.diaDe(d(5)))
        assertNull(c.diaDe(d(6)))
    }

    @Test fun siElLunesNoHayClaseElMartesEsDia1() {
        val c = CicloEscolar(6, lunes, setOf(lunes))
        assertNull(c.diaDe(lunes))
        assertEquals(1, c.diaDe(d(1)))
        assertEquals(2, c.diaDe(d(2)))
    }

    @Test fun unFestivoEnMedioCorreLosNumeros() {
        val c = CicloEscolar(6, lunes, setOf(d(2)))         // miércoles festivo
        assertEquals(2, c.diaDe(d(1)))
        assertNull(c.diaDe(d(2)))
        assertEquals(3, c.diaDe(d(3)))                      // jueves hereda el Día 3
        assertEquals(4, c.diaDe(d(4)))
    }

    @Test fun fechasAnterioresAlDia1CuentanHaciaAtras() {
        val c = CicloEscolar(6, lunes, emptySet())
        assertEquals(6, c.diaDe(lunes.minusDays(3)))        // viernes anterior
        assertEquals(5, c.diaDe(lunes.minusDays(4)))
    }

    @Test fun proximosSaltaDiasSinClase() {
        val c = CicloEscolar(3, lunes, setOf(d(1)))
        val p = c.proximos(lunes, 4)
        assertEquals(listOf(d(0) to 1, d(2) to 2, d(3) to 3, d(4) to 1), p)
    }
}
