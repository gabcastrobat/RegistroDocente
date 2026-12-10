package com.tiza.app.dominio

import com.tiza.app.data.Esquema
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class EsquemaTest {
    @Test fun parteElEsquemaEnSentencias() {
        val f = listOf("src/main/assets/schema.sql", "app/src/main/assets/schema.sql").map(::File).first { it.exists() }
        val s = Esquema.sentencias(f.readText())
        assertTrue(s.first().startsWith("create extension"))
        assertTrue(s.none { "--" in it || it.endsWith(";") })
        assertEquals(13, s.size)
    }
}
