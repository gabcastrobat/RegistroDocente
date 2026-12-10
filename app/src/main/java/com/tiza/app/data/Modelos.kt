package com.tiza.app.data

import java.time.LocalDate
import java.time.LocalTime

data class Docente(val id: Int, val nombre: String, val correo: String)

data class Curso(
    val id: Int,
    val grado: String,          // "9°A"
    val materia: String,        // "Matemáticas"
    val estudiantes: Int = 0,
    val promedio: Double? = null,
)

data class Estudiante(
    val id: Int,
    val cursoId: Int,
    val nombre: String,
    val promedio: Double? = null,
    val notas: Int = 0,
    val sanciones: Int = 0,
)

data class Nota(
    val id: Int,
    val estudianteId: Int,
    val periodo: Int,
    val descripcion: String,
    val valor: Double,
    val esSancion: Boolean,
    val fecha: LocalDate,
)

data class BloqueHorario(
    val id: Int,
    val cursoId: Int,
    val grado: String,
    val materia: String,
    val diaCiclo: Int,
    val inicio: LocalTime,
    val fin: LocalTime,
)

data class DiaSinClase(val fecha: LocalDate, val motivo: String)

data class ConfigColegio(val diasCiclo: Int, val fechaDia1: LocalDate)

/** Escala colombiana: 3.0 aprueba. */
object Escala {
    const val MIN = 1.0
    const val MAX = 5.0
    const val APRUEBA = 3.0
    const val SANCION = 1.0
}
