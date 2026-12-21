package com.tiza.app.dominio

import java.text.Normalizer

/** Un renglón que devolvió el lector de texto, con su caja en píxeles de la foto. */
data class Renglon(val texto: String, val izq: Int, val arriba: Int, val abajo: Int) {
    val centro get() = (arriba + abajo) / 2.0
    val alto get() = (abajo - arriba).coerceAtLeast(1)
}

/** Lo que salió de la foto: nombres nuevos y cuántos se saltaron por estar repetidos o ya en el curso. */
data class ResultadoLista(val nombres: List<String>, val repetidos: Int)

/**
 * Convierte el texto de una foto (lista impresa, a mano o en el tablero) en nombres de estudiantes.
 *
 * 1. [filas]: junta los renglones que están a la misma altura. Así una tabla con columnas
 *    "N° | Apellidos | Nombres" queda como una sola línea por estudiante.
 * 2. [limpiar]: quita numeración, encabezados ("Lista de 9°A", "Docente: …") y basura,
 *    arregla MAYÚSCULAS SOSTENIDAS y descarta duplicados.
 */
object ListaNombres {

    fun filas(renglones: List<Renglon>): List<String> {
        val filas = mutableListOf<MutableList<Renglon>>()
        for (r in renglones.filter { it.texto.isNotBlank() }.sortedBy { it.centro }) {
            val ultima = filas.lastOrNull()
            val ref = ultima?.let { f -> f.sumOf { it.centro } / f.size }
            val alto = ultima?.let { f -> minOf(r.alto, f.minOf { it.alto }) }
            if (ref != null && alto != null && kotlin.math.abs(r.centro - ref) < alto * 0.5) ultima.add(r)
            else filas.add(mutableListOf(r))
        }
        return filas.map { f -> f.sortedBy { it.izq }.joinToString(" ") { it.texto.trim() } }
    }

    fun limpiar(lineas: List<String>, existentes: Collection<String> = emptyList()): ResultadoLista {
        val vistos = existentes.map(::clave).toMutableSet()
        val nombres = mutableListOf<String>()
        var repetidos = 0
        for (linea in lineas) {
            val nombre = nombre(linea) ?: continue
            if (vistos.add(clave(nombre))) nombres.add(nombre) else repetidos++
        }
        return ResultadoLista(nombres, repetidos)
    }

    /** Una línea → un nombre limpio, o null si no parece un nombre. */
    fun nombre(linea: String): String? {
        val sinNumero = linea.replace(Regex("[|\\t_]+"), " ").replace(NUMERACION, "")
        val palabras = sinNumero.split(Regex("\\s+"))
            .map { it.trim { c -> !c.isLetter() } }   // "Pérez," → "Pérez"; "4.5" → ""
            .filter { p -> p.count { it.isLetter() } >= 1 }
        if (palabras.isEmpty() || palabras.size > 7) return null
        if (palabras.sumOf { p -> p.count { it.isLetter() } } < 2) return null
        if (esEncabezado(palabras, sinNumero)) return null
        return palabras.mapIndexed { i, p -> capitalizar(p, primera = i == 0) }.joinToString(" ")
    }

    // "1.", "01)", "12 -", "N° 3", "•", "-" al comienzo
    private val NUMERACION = Regex("^\\s*(?:[•·*\\-–—]+\\s*)?(?:n[°º.o]?\\s*)?\\d{1,3}\\s*[.)\\-:°º]*\\s*", RegexOption.IGNORE_CASE)

    private val ENCABEZADO = setOf(
        "lista", "listado", "nombre", "nombres", "apellido", "apellidos", "estudiante", "estudiantes",
        "alumno", "alumnos", "alumna", "alumnas", "curso", "grado", "grupo", "seccion", "no", "n", "nro", "num",
        "firma", "codigo", "documento", "asistencia", "fecha", "materia", "asignatura", "docente", "profesor",
        "profesora", "director", "directora", "completo", "completos", "y", "de", "del", "jornada", "periodo",
        "año", "ano", "colegio", "institucion", "educativa", "sede", "total", "observaciones", "nota", "notas",
    )

    private fun esEncabezado(palabras: List<String>, linea: String): Boolean {
        val claves = palabras.map(::clave)
        if (claves.all { it in ENCABEZADO }) return true
        // "Docente: Gabriel Castro", "Grado 9°A", "Curso: 10-2"
        // (pero no "De La Cruz Sofía 4.5": las partículas de un apellido no cuentan)
        val primera = claves.first()
        return primera in ENCABEZADO && primera !in PARTICULAS && (':' in linea || linea.any { it.isDigit() })
    }

    private val PARTICULAS = setOf("de", "del", "la", "las", "los", "y", "da", "dos", "van", "von", "e")

    private fun capitalizar(p: String, primera: Boolean): String {
        val todoIgual = p == p.uppercase() || p == p.lowercase()
        if (!todoIgual) return p   // respeta "McAllister", "DiCaprio"
        val min = p.lowercase()
        if (!primera && min in PARTICULAS) return min
        return min.split('-').joinToString("-") { it.replaceFirstChar(Char::uppercaseChar) }
    }

    /** "  José  PÉREZ " y "jose perez" son el mismo estudiante. */
    fun clave(s: String): String =
        Normalizer.normalize(s.trim().lowercase(), Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .replace(Regex("\\s+"), " ")
}
