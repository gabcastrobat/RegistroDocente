package com.tiza.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL

/**
 * Cliente mínimo para Neon usando su endpoint SQL sobre HTTP
 * (el mismo que usa el driver oficial @neondatabase/serverless).
 *
 * Sin JDBC ni librerías: HttpURLConnection + org.json, que ya vienen en Android.
 * Cada consulta es un POST a https://api.<region>.neon.tech/sql
 */
class NeonClient(private val connectionString: String) {

    /** Una fila = lista de valores como texto (o null). */
    data class Resultado(val columnas: List<String>, val filas: List<List<String?>>)

    class NeonException(msg: String) : Exception(msg)

    private val endpoint: URL by lazy {
        val host = URI(connectionString.replaceFirst("postgresql://", "http://")
            .replaceFirst("postgres://", "http://")).host
            ?: throw NeonException("NEON_URL no es una cadena de conexión válida")
        URL("https://" + host.replaceFirst(Regex("^[^.]+\\."), "api.") + "/sql")
    }

    val configurado: Boolean get() = connectionString.startsWith("postgres")

    /** Ejecuta una consulta con parámetros $1, $2... */
    suspend fun query(sql: String, vararg params: Any?): Resultado {
        val body = consulta(sql, params.toList())
        return parsear(post(body))
    }

    /** Ejecuta varias consultas en UNA transacción (todo o nada). */
    suspend fun transaccion(consultas: List<Pair<String, List<Any?>>>): List<Resultado> {
        if (consultas.isEmpty()) return emptyList()
        val arr = JSONArray()
        consultas.forEach { (sql, p) -> arr.put(consulta(sql, p)) }
        val respuesta = post(JSONObject().put("queries", arr))
        val res = respuesta.getJSONArray("results")
        return (0 until res.length()).map { parsear(res.getJSONObject(it)) }
    }

    private fun consulta(sql: String, params: List<Any?>) = JSONObject()
        .put("query", sql)
        .put("params", JSONArray().apply {
            params.forEach { put(it?.toString() ?: JSONObject.NULL) }
        })

    private suspend fun post(body: JSONObject): JSONObject = withContext(Dispatchers.IO) {
        if (!configurado) throw NeonException("Falta NEON_URL en local.properties")
        val con = endpoint.openConnection() as HttpURLConnection
        try {
            con.requestMethod = "POST"
            con.connectTimeout = 15_000
            con.readTimeout = 20_000
            con.doOutput = true
            con.setRequestProperty("Content-Type", "application/json")
            con.setRequestProperty("Neon-Connection-String", connectionString)
            con.setRequestProperty("Neon-Raw-Text-Output", "true")
            con.setRequestProperty("Neon-Array-Mode", "true")
            con.outputStream.use { it.write(body.toString().toByteArray()) }

            val ok = con.responseCode in 200..299
            val texto = (if (ok) con.inputStream else con.errorStream)
                ?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (!ok) {
                val msg = runCatching { JSONObject(texto).optString("message") }.getOrNull()
                throw NeonException(traducirError(msg ?: "Error ${con.responseCode}"))
            }
            JSONObject(texto)
        } catch (e: java.io.IOException) {
            throw NeonException("Sin conexión. Revisa tu internet e intenta de nuevo.")
        } finally {
            con.disconnect()
        }
    }

    private fun parsear(json: JSONObject): Resultado {
        val campos = json.optJSONArray("fields") ?: JSONArray()
        val columnas = (0 until campos.length()).map { campos.getJSONObject(it).getString("name") }
        val filasJson = json.optJSONArray("rows") ?: JSONArray()
        val filas = (0 until filasJson.length()).map { i ->
            val fila = filasJson.getJSONArray(i)
            (0 until fila.length()).map { j -> if (fila.isNull(j)) null else fila.getString(j) }
        }
        return Resultado(columnas, filas)
    }

    private fun traducirError(msg: String): String = when {
        "duplicate key" in msg && "correo" in msg -> "Ese correo ya está registrado"
        "duplicate key" in msg -> "Ese registro ya existe"
        "check constraint" in msg -> "Valor fuera de rango"
        "password authentication" in msg -> "La cadena de conexión de Neon es incorrecta"
        else -> msg
    }
}
