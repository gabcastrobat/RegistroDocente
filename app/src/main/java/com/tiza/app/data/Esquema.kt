package com.tiza.app.data

/** Parte schema.sql en sentencias sueltas (el endpoint HTTP de Neon ejecuta una por consulta). */
object Esquema {
    fun sentencias(sql: String): List<String> =
        sql.lines()
            .map { it.substringBefore("--").trimEnd() }
            .joinToString("\n")
            .split(';')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
}
