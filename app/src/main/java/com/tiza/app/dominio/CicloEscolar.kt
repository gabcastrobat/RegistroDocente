package com.tiza.app.dominio

import java.time.DayOfWeek
import java.time.LocalDate

/**
 * Horario numérico del colegio.
 *
 * - [fechaDia1] es un día con clase que fue "Día 1".
 * - Solo los días hábiles (lunes a viernes) que NO están en [sinClase] consumen número.
 * - Si un día no hay clase, el siguiente día con clase hereda su número.
 *
 *   lun 1 (no hay clase) → mar = Día 1, mié = Día 2, ...
 */
class CicloEscolar(
    val diasCiclo: Int,
    val fechaDia1: LocalDate,
    val sinClase: Set<LocalDate>,
    private val diasHabiles: Set<DayOfWeek> = LUNES_A_VIERNES,
) {
    init { require(diasCiclo in 1..10) }

    fun hayClase(fecha: LocalDate): Boolean =
        fecha.dayOfWeek in diasHabiles && fecha !in sinClase

    /** Número de día (1..diasCiclo) para [fecha], o null si ese día no hay clase. */
    fun diaDe(fecha: LocalDate): Int? {
        if (!hayClase(fecha)) return null
        if (fecha.isBefore(fechaDia1)) return diaHaciaAtras(fecha)
        // Días con clase entre fechaDia1 (incluido) y fecha (excluido).
        val transcurridos = contarDiasConClase(fechaDia1, fecha)
        // Si fechaDia1 se marca luego como "sin clase", el siguiente día con clase pasa a
        // ser el Día 1: contarDiasConClase ya lo maneja porque solo cuenta días con clase.
        return (transcurridos % diasCiclo) + 1
    }

    /** Próximos [cuantos] días con clase desde [desde] (incluido), con su número. */
    fun proximos(desde: LocalDate, cuantos: Int): List<Pair<LocalDate, Int>> {
        val out = ArrayList<Pair<LocalDate, Int>>(cuantos)
        var f = desde
        var guard = 0
        while (out.size < cuantos && guard++ < 400) {
            diaDe(f)?.let { out += f to it }
            f = f.plusDays(1)
        }
        return out
    }

    private fun contarDiasConClase(desde: LocalDate, hasta: LocalDate): Int {
        // Un año escolar son ~200 días: recorrerlos uno a uno es instantáneo.
        var n = 0
        var f = desde
        while (f.isBefore(hasta)) {
            if (hayClase(f)) n++
            f = f.plusDays(1)
        }
        return n
    }

    private fun diaHaciaAtras(fecha: LocalDate): Int {
        val antes = contarDiasConClase(fecha, fechaDia1)   // días con clase en [fecha, fechaDia1)
        val m = Math.floorMod(-antes, diasCiclo)
        return m + 1
    }

    companion object {
        val LUNES_A_VIERNES = setOf(
            DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
            DayOfWeek.THURSDAY, DayOfWeek.FRIDAY,
        )
    }
}
