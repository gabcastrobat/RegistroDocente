package com.tiza.app.dominio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ListaNombresTest {

    @Test fun juntaColumnasDeUnaMismaFila() {
        // Tabla "N° | Apellidos | Nombres": el lector devuelve cada celda por separado y en desorden.
        val r = listOf(
            Renglon("Ana María", 400, 102, 130),
            Renglon("1", 20, 100, 128),
            Renglon("GÓMEZ PÉREZ", 80, 98, 126),
            Renglon("2", 22, 150, 178),
            Renglon("López Ruiz", 82, 152, 180),
            Renglon("Luis", 402, 149, 177),
        )
        assertEquals(listOf("1 GÓMEZ PÉREZ Ana María", "2 López Ruiz Luis"), ListaNombres.filas(r))
    }

    @Test fun limpiaNumeracionEncabezadosYMayusculas() {
        val lineas = listOf(
            "LISTA DE ESTUDIANTES",
            "Grado 9°A",
            "Docente: Gabriel Castro",
            "N° Apellidos y nombres",
            "1. GÓMEZ PÉREZ ANA MARÍA",
            "02) lópez ruiz luis",
            "3 - De La Cruz Sofía      4.5",
            "• Juan Pablo McAllister",
            "_______________",
            "4",
        )
        val res = ListaNombres.limpiar(lineas)
        assertEquals(
            listOf("Gómez Pérez Ana María", "López Ruiz Luis", "De La Cruz Sofía", "Juan Pablo McAllister"),
            res.nombres,
        )
    }

    @Test fun saltaRepetidosYLosQueYaEstanEnElCurso() {
        val res = ListaNombres.limpiar(
            listOf("Ana Gómez", "ANA GOMEZ", "Luis Pérez", "Sofía Ruiz"),
            existentes = listOf("luis perez"),
        )
        assertEquals(listOf("Ana Gómez", "Sofía Ruiz"), res.nombres)
        assertEquals(2, res.repetidos)
    }

    @Test fun descartaLoQueNoEsNombre() {
        assertNull(ListaNombres.nombre("12"))
        assertNull(ListaNombres.nombre("---"))
        assertNull(ListaNombres.nombre("Firma"))
        assertNull(ListaNombres.nombre("Esta lista se debe entregar firmada antes del viernes en coordinación"))
        assertEquals("Ana", ListaNombres.nombre("Ana"))
        assertEquals("María-José Díaz", ListaNombres.nombre("MARÍA-JOSÉ DÍAZ"))
    }
}
