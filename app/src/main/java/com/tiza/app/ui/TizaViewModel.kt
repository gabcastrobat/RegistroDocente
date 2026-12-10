package com.tiza.app.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tiza.app.BuildConfig
import com.tiza.app.avisos.Avisos
import com.tiza.app.data.BloqueHorario
import com.tiza.app.data.ConfigColegio
import com.tiza.app.data.Curso
import com.tiza.app.data.DiaSinClase
import com.tiza.app.data.Docente
import com.tiza.app.data.Esquema
import com.tiza.app.data.Estudiante
import com.tiza.app.data.NeonClient
import com.tiza.app.data.Nota
import com.tiza.app.data.Repositorio
import com.tiza.app.dominio.CicloEscolar
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime

/** Pantallas de la app. La navegación es una pila simple: cero librerías. */
sealed interface Pantalla {
    data object Hoy : Pantalla
    data object Cursos : Pantalla
    data object Horario : Pantalla
    data object Ajustes : Pantalla
    data class DetalleCurso(val cursoId: Int) : Pantalla
    data class DetalleEstudiante(val estudianteId: Int, val cursoId: Int) : Pantalla
    data class Calificar(val cursoId: Int) : Pantalla
}

class TizaViewModel(app: Application) : AndroidViewModel(app) {

    private val prefs = app.getSharedPreferences("sesion", 0)
    private val prefsConexion = app.getSharedPreferences("conexion", 0)

    // La cadena de Neon se pega en la app la primera vez (o viene de local.properties al compilar).
    var neonUrl by mutableStateOf(prefsConexion.getString("url", null) ?: BuildConfig.NEON_URL); private set
    val neonConfigurado: Boolean get() = neonUrl.startsWith("postgres")
    private var repo = Repositorio(NeonClient(neonUrl))

    // ---------- Estado ----------
    var docente by mutableStateOf(leerSesion()); private set
    var periodo by mutableStateOf(prefs.getInt("periodo", 1)); private set
    var cargando by mutableStateOf(false); private set
    var mensaje by mutableStateOf<String?>(null)

    val pila = mutableStateListOf<Pantalla>(Pantalla.Hoy)
    val actual: Pantalla get() = pila.last()

    var cursos by mutableStateOf(emptyList<Curso>()); private set
    var horario by mutableStateOf(emptyList<BloqueHorario>()); private set
    var colegio by mutableStateOf(ConfigColegio(6, LocalDate.now())); private set
    var sinClase by mutableStateOf(emptyList<DiaSinClase>()); private set
    var estudiantes by mutableStateOf(emptyList<Estudiante>()); private set
    var notas by mutableStateOf(emptyList<Nota>()); private set

    val ciclo: CicloEscolar
        get() = CicloEscolar(colegio.diasCiclo, colegio.fechaDia1, sinClase.map { it.fecha }.toSet())

    fun curso(id: Int) = cursos.firstOrNull { it.id == id }
    fun estudiante(id: Int) = estudiantes.firstOrNull { it.id == id }

    init { if (docente != null) sincronizar() }

    // ---------- Navegación ----------
    fun ir(p: Pantalla) {
        when (p) {
            is Pantalla.DetalleCurso -> cargarEstudiantes(p.cursoId)
            is Pantalla.Calificar -> cargarEstudiantes(p.cursoId)
            is Pantalla.DetalleEstudiante -> cargarNotas(p.estudianteId)
            else -> {}
        }
        pila += p
    }

    /** Cambia de pestaña inferior: limpia la pila. */
    fun pestana(p: Pantalla) { pila.clear(); pila += p }

    fun atras(): Boolean {
        if (pila.size <= 1) return false
        pila.removeAt(pila.lastIndex)
        when (val p = actual) {               // refresca lo que quedó visible
            is Pantalla.DetalleCurso -> cargarEstudiantes(p.cursoId)
            is Pantalla.Cursos -> recargarCursos()
            else -> {}
        }
        return true
    }

    // ---------- Conexión a Neon ----------

    /** Prueba la cadena, crea las tablas si no existen y la guarda en el teléfono. */
    fun conectar(url: String) {
        val limpia = url.trim().removePrefix("psql").trim().trim('\'', '"')
        if (!limpia.startsWith("postgres")) { mensaje = "La cadena debe empezar por postgresql://"; return }
        lanzar("Base de datos lista ✓") {
            val cliente = NeonClient(limpia)
            cliente.query("select 1")
            val sql = getApplication<Application>().assets.open("schema.sql").bufferedReader().use { it.readText() }
            cliente.transaccion(Esquema.sentencias(sql).map { it to emptyList<Any?>() })
            prefsConexion.edit { putString("url", limpia) }
            repo = Repositorio(cliente)
            neonUrl = limpia
        }
    }

    fun olvidarConexion() {
        prefsConexion.edit { clear() }
        neonUrl = BuildConfig.NEON_URL
        repo = Repositorio(NeonClient(neonUrl))
    }

    // ---------- Sesión ----------
    fun entrar(correo: String, pin: String) = lanzar {
        val d = repo.login(correo, pin) ?: error("Correo o PIN incorrecto")
        iniciarSesion(d)
    }

    fun registrar(nombre: String, correo: String, pin: String) = lanzar {
        iniciarSesion(repo.registrar(nombre, correo, pin))
    }

    fun salir() {
        prefs.edit { clear() }
        Avisos.limpiar(getApplication())
        docente = null
        cursos = emptyList(); horario = emptyList()
        pestana(Pantalla.Hoy)
    }

    private fun iniciarSesion(d: Docente) {
        prefs.edit { putInt("id", d.id); putString("nombre", d.nombre); putString("correo", d.correo) }
        docente = d
        sincronizar()
    }

    private fun leerSesion(): Docente? {
        val id = prefs.getInt("id", -1)
        return if (id < 0) null else Docente(id, prefs.getString("nombre", "")!!, prefs.getString("correo", "")!!)
    }

    private val yo get() = docente!!.id

    // ---------- Sincronización ----------
    fun sincronizar() = lanzar {
        cursos = repo.cursos(yo, periodo)
        horario = repo.horario(yo)
        colegio = repo.colegio()
        sinClase = repo.diasSinClase()
        actualizarAvisos()
    }

    private fun actualizarAvisos() {
        val ctx = getApplication<Application>()
        Avisos.guardarCache(ctx, horario, colegio, sinClase.map { it.fecha }.toSet())
        Avisos.programarSiguiente(ctx)
    }

    fun cambiarPeriodo(p: Int) {
        periodo = p
        prefs.edit { putInt("periodo", p) }
        recargarCursos()
        when (val a = actual) {
            is Pantalla.DetalleCurso -> cargarEstudiantes(a.cursoId)
            is Pantalla.DetalleEstudiante -> { cargarEstudiantes(a.cursoId); cargarNotas(a.estudianteId) }
            else -> {}
        }
    }

    private fun recargarCursos() = lanzar { cursos = repo.cursos(yo, periodo) }

    // ---------- Cursos ----------
    fun guardarCurso(id: Int?, grado: String, materia: String) = lanzar(if (id == null) "Curso creado" else "Curso actualizado") {
        repo.guardarCurso(yo, id, grado, materia)
        cursos = repo.cursos(yo, periodo)
        horario = repo.horario(yo); actualizarAvisos()
    }

    fun borrarCurso(id: Int) = lanzar("Curso eliminado") {
        repo.borrarCurso(yo, id)
        if (pila.size > 1) atras()
        cursos = repo.cursos(yo, periodo)
        horario = repo.horario(yo); actualizarAvisos()
    }

    // ---------- Estudiantes ----------
    private fun cargarEstudiantes(cursoId: Int) = lanzar { estudiantes = repo.estudiantes(yo, cursoId, periodo) }

    fun agregarEstudiantes(cursoId: Int, texto: String) {
        val nombres = texto.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (nombres.isEmpty()) return
        lanzar(if (nombres.size == 1) "Estudiante agregado" else "${nombres.size} estudiantes agregados") {
            repo.agregarEstudiantes(yo, cursoId, nombres)
            estudiantes = repo.estudiantes(yo, cursoId, periodo)
        }
    }

    fun renombrarEstudiante(e: Estudiante, nombre: String) = lanzar {
        repo.renombrarEstudiante(yo, e.id, nombre)
        estudiantes = repo.estudiantes(yo, e.cursoId, periodo)
    }

    fun borrarEstudiante(e: Estudiante) = lanzar("Estudiante eliminado") {
        repo.borrarEstudiante(yo, e.id)
        if (actual is Pantalla.DetalleEstudiante) atras()
        estudiantes = repo.estudiantes(yo, e.cursoId, periodo)
    }

    // ---------- Notas ----------
    private fun cargarNotas(estudianteId: Int) = lanzar { notas = repo.notas(yo, estudianteId, periodo) }

    private suspend fun refrescarEstudiante(e: Estudiante) {
        notas = repo.notas(yo, e.id, periodo)
        estudiantes = repo.estudiantes(yo, e.cursoId, periodo)
    }

    fun agregarNota(e: Estudiante, descripcion: String, valor: Double) = lanzar("Nota guardada") {
        repo.agregarNota(yo, e.id, periodo, descripcion, valor)
        refrescarEstudiante(e)
    }

    fun sancionar(e: Estudiante, motivo: String) = lanzar("Sanción registrada (1.0)") {
        repo.sancionar(yo, e.id, periodo, motivo)
        refrescarEstudiante(e)
    }

    fun editarNota(e: Estudiante, n: Nota, descripcion: String, valor: Double) = lanzar("Nota actualizada") {
        repo.editarNota(yo, n.id, descripcion, valor)
        refrescarEstudiante(e)
    }

    fun borrarNota(e: Estudiante, n: Nota) = lanzar("Nota eliminada") {
        repo.borrarNota(yo, n.id)
        refrescarEstudiante(e)
    }

    fun calificarActividad(cursoId: Int, descripcion: String, valores: Map<Int, Double>) =
        lanzar("Actividad calificada a ${valores.size} estudiantes") {
            repo.calificarActividad(yo, periodo, descripcion, valores)
            estudiantes = repo.estudiantes(yo, cursoId, periodo)
            cursos = repo.cursos(yo, periodo)
            atras()
        }

    // ---------- Horario y calendario ----------
    fun agregarBloque(cursoId: Int, dia: Int, inicio: LocalTime, fin: LocalTime) = lanzar("Clase agregada al Día $dia") {
        repo.agregarBloque(yo, cursoId, dia, inicio, fin)
        horario = repo.horario(yo); actualizarAvisos()
    }

    fun borrarBloque(id: Int) = lanzar {
        repo.borrarBloque(yo, id)
        horario = repo.horario(yo); actualizarAvisos()
    }

    fun guardarColegio(c: ConfigColegio) = lanzar("Ciclo actualizado") {
        repo.guardarColegio(c)
        colegio = repo.colegio(); actualizarAvisos()
    }

    fun marcarSinClase(fecha: LocalDate, motivo: String) = lanzar("Listo: los días siguientes se corrieron") {
        repo.marcarSinClase(fecha, motivo)
        sinClase = repo.diasSinClase(); actualizarAvisos()
    }

    fun quitarSinClase(fecha: LocalDate) = lanzar {
        repo.quitarSinClase(fecha)
        sinClase = repo.diasSinClase(); actualizarAvisos()
    }

    // ---------- Util ----------
    private fun lanzar(exito: String? = null, bloque: suspend () -> Unit) {
        viewModelScope.launch {
            cargando = true
            try {
                bloque()
                if (exito != null) mensaje = exito
            } catch (e: Exception) {
                mensaje = e.message ?: "Algo salió mal"
            } finally {
                cargando = false
            }
        }
    }
}
