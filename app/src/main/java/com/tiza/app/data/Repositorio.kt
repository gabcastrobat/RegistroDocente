package com.tiza.app.data

import java.time.LocalDate
import java.time.LocalTime

/**
 * Todo el SQL de la app vive aquí. Cada consulta se filtra por el docente,
 * así un docente nunca ve los cursos de otro.
 */
class Repositorio(private val db: NeonClient) {

    // ---------- Sesión ----------

    suspend fun login(correo: String, pin: String): Docente? =
        db.query(
            "select id, nombre, correo from docentes where correo = lower(trim($1)) and pin_hash = crypt($2, pin_hash)",
            correo, pin,
        ).filas.firstOrNull()?.let { Docente(it[0]!!.toInt(), it[1]!!, it[2]!!) }

    suspend fun registrar(nombre: String, correo: String, pin: String): Docente =
        db.query(
            "insert into docentes (nombre, correo, pin_hash) values (trim($1), lower(trim($2)), crypt($3, gen_salt('bf'))) returning id, nombre, correo",
            nombre, correo, pin,
        ).filas.first().let { Docente(it[0]!!.toInt(), it[1]!!, it[2]!!) }

    // ---------- Cursos ----------

    suspend fun cursos(docenteId: Int, periodo: Int): List<Curso> =
        db.query(
            """
            select c.id, c.grado, c.materia,
                   (select count(*) from estudiantes e where e.curso_id = c.id),
                   (select round(avg(n.valor), 2) from notas n
                      join estudiantes e on e.id = n.estudiante_id
                     where e.curso_id = c.id and n.periodo = $2)
              from cursos c
             where c.docente_id = $1
             order by c.grado, c.materia
            """, docenteId, periodo,
        ).filas.map { Curso(it[0]!!.toInt(), it[1]!!, it[2]!!, it[3]!!.toInt(), it[4]?.toDouble()) }

    suspend fun guardarCurso(docenteId: Int, id: Int?, grado: String, materia: String) {
        if (id == null) db.query(
            "insert into cursos (docente_id, grado, materia) values ($1, trim($2), trim($3))",
            docenteId, grado, materia,
        ) else db.query(
            "update cursos set grado = trim($3), materia = trim($4) where id = $2 and docente_id = $1",
            docenteId, id, grado, materia,
        )
    }

    suspend fun borrarCurso(docenteId: Int, id: Int) {
        db.query("delete from cursos where id = $2 and docente_id = $1", docenteId, id)
    }

    // ---------- Estudiantes ----------

    suspend fun estudiantes(docenteId: Int, cursoId: Int, periodo: Int): List<Estudiante> =
        db.query(
            """
            select e.id, e.curso_id, e.nombre,
                   round(avg(n.valor), 2),
                   count(n.id),
                   count(n.id) filter (where n.es_sancion)
              from estudiantes e
              join cursos c on c.id = e.curso_id and c.docente_id = $1
              left join notas n on n.estudiante_id = e.id and n.periodo = $3
             where e.curso_id = $2
             group by e.id
             order by e.nombre
            """, docenteId, cursoId, periodo,
        ).filas.map {
            Estudiante(
                id = it[0]!!.toInt(), cursoId = it[1]!!.toInt(), nombre = it[2]!!,
                promedio = it[3]?.toDouble(), notas = it[4]!!.toInt(), sanciones = it[5]!!.toInt(),
            )
        }

    /** Agrega varios estudiantes de una vez (uno por línea). */
    suspend fun agregarEstudiantes(docenteId: Int, cursoId: Int, nombres: List<String>) {
        db.transaccion(nombres.map { nombre ->
            "insert into estudiantes (curso_id, nombre) select $1::int, trim($2::text) where exists (select 1 from cursos where id = $1 and docente_id = $3)" to
                listOf(cursoId, nombre, docenteId)
        })
    }

    suspend fun renombrarEstudiante(docenteId: Int, id: Int, nombre: String) {
        db.query(
            "update estudiantes e set nombre = trim($3) from cursos c where e.id = $2 and c.id = e.curso_id and c.docente_id = $1",
            docenteId, id, nombre,
        )
    }

    suspend fun borrarEstudiante(docenteId: Int, id: Int) {
        db.query(
            "delete from estudiantes e using cursos c where e.id = $2 and c.id = e.curso_id and c.docente_id = $1",
            docenteId, id,
        )
    }

    // ---------- Notas ----------

    suspend fun notas(docenteId: Int, estudianteId: Int, periodo: Int): List<Nota> =
        db.query(
            """
            select n.id, n.estudiante_id, n.periodo, n.descripcion, n.valor, n.es_sancion, n.fecha
              from notas n
              join estudiantes e on e.id = n.estudiante_id
              join cursos c on c.id = e.curso_id and c.docente_id = $1
             where n.estudiante_id = $2 and n.periodo = $3
             order by n.fecha desc, n.id desc
            """, docenteId, estudianteId, periodo,
        ).filas.map {
            Nota(
                id = it[0]!!.toInt(), estudianteId = it[1]!!.toInt(), periodo = it[2]!!.toInt(),
                descripcion = it[3]!!, valor = it[4]!!.toDouble(), esSancion = it[5] == "t",
                fecha = LocalDate.parse(it[6]!!),
            )
        }

    private val sqlInsertNota = """
        insert into notas (estudiante_id, periodo, descripcion, valor, es_sancion)
        select $2::int, $3::smallint, trim($4::text), $5::numeric, $6::boolean
         where exists (select 1 from estudiantes e join cursos c on c.id = e.curso_id
                        where e.id = $2 and c.docente_id = $1)
    """

    suspend fun agregarNota(docenteId: Int, estudianteId: Int, periodo: Int, descripcion: String, valor: Double) {
        db.query(sqlInsertNota, docenteId, estudianteId, periodo, descripcion, valor, false)
    }

    /** Sanción = nota de 1.0 marcada, con el motivo como descripción. */
    suspend fun sancionar(docenteId: Int, estudianteId: Int, periodo: Int, motivo: String) {
        db.query(sqlInsertNota, docenteId, estudianteId, periodo, "Sanción: $motivo", Escala.SANCION, true)
    }

    suspend fun editarNota(docenteId: Int, notaId: Int, descripcion: String, valor: Double) {
        db.query(
            """
            update notas n set descripcion = trim($3), valor = $4
              from estudiantes e, cursos c
             where n.id = $2 and e.id = n.estudiante_id and c.id = e.curso_id
               and c.docente_id = $1 and not n.es_sancion
            """, docenteId, notaId, descripcion, valor,
        )
    }

    suspend fun borrarNota(docenteId: Int, notaId: Int) {
        db.query(
            """
            delete from notas n using estudiantes e, cursos c
             where n.id = $2 and e.id = n.estudiante_id and c.id = e.curso_id and c.docente_id = $1
            """, docenteId, notaId,
        )
    }

    /** Califica una actividad a todo el curso en una sola transacción. */
    suspend fun calificarActividad(
        docenteId: Int, periodo: Int, descripcion: String, valores: Map<Int, Double>,
    ) {
        db.transaccion(valores.map { (estudianteId, valor) ->
            sqlInsertNota to listOf(docenteId, estudianteId, periodo, descripcion, valor, false)
        })
    }

    // ---------- Horario y calendario ----------

    suspend fun horario(docenteId: Int): List<BloqueHorario> =
        db.query(
            """
            select h.id, h.curso_id, c.grado, c.materia, h.dia_ciclo, h.hora_inicio, h.hora_fin
              from horario h join cursos c on c.id = h.curso_id
             where c.docente_id = $1
             order by h.dia_ciclo, h.hora_inicio
            """, docenteId,
        ).filas.map {
            BloqueHorario(
                id = it[0]!!.toInt(), cursoId = it[1]!!.toInt(), grado = it[2]!!, materia = it[3]!!,
                diaCiclo = it[4]!!.toInt(), inicio = LocalTime.parse(it[5]!!), fin = LocalTime.parse(it[6]!!),
            )
        }

    suspend fun agregarBloque(docenteId: Int, cursoId: Int, dia: Int, inicio: LocalTime, fin: LocalTime) {
        db.query(
            """
            insert into horario (curso_id, dia_ciclo, hora_inicio, hora_fin)
            select $2::int, $3::smallint, $4::time, $5::time where exists (select 1 from cursos where id = $2 and docente_id = $1)
            """, docenteId, cursoId, dia, inicio, fin,
        )
    }

    suspend fun borrarBloque(docenteId: Int, id: Int) {
        db.query(
            "delete from horario h using cursos c where h.id = $2 and c.id = h.curso_id and c.docente_id = $1",
            docenteId, id,
        )
    }

    suspend fun colegio(): ConfigColegio =
        db.query("select dias_ciclo, fecha_dia1 from colegio where id = 1").filas.firstOrNull()
            ?.let { ConfigColegio(it[0]!!.toInt(), LocalDate.parse(it[1]!!)) }
            ?: ConfigColegio(6, LocalDate.now())

    suspend fun guardarColegio(config: ConfigColegio) {
        db.query(
            "insert into colegio (id, dias_ciclo, fecha_dia1) values (1, $1, $2) on conflict (id) do update set dias_ciclo = $1, fecha_dia1 = $2",
            config.diasCiclo, config.fechaDia1,
        )
    }

    suspend fun diasSinClase(): List<DiaSinClase> =
        db.query("select fecha, motivo from dias_sin_clase order by fecha").filas
            .map { DiaSinClase(LocalDate.parse(it[0]!!), it[1]!!) }

    suspend fun marcarSinClase(fecha: LocalDate, motivo: String) {
        db.query(
            "insert into dias_sin_clase (fecha, motivo) values ($1, $2) on conflict (fecha) do update set motivo = $2",
            fecha, motivo.ifBlank { "Sin clase" },
        )
    }

    suspend fun quitarSinClase(fecha: LocalDate) {
        db.query("delete from dias_sin_clase where fecha = $1", fecha)
    }
}
