package com.tiza.app.avisos

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import com.tiza.app.MainActivity
import com.tiza.app.R
import com.tiza.app.data.BloqueHorario
import com.tiza.app.data.ConfigColegio
import com.tiza.app.dominio.CicloEscolar
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Avisos de clase sin internet: el horario y el calendario se guardan en el teléfono
 * cada vez que la app sincroniza, y una sola alarma apunta al próximo aviso.
 * Cuando suena, muestra la notificación y programa la siguiente.
 */
object Avisos {
    private const val CANAL = "clases"
    private const val PREFS = "avisos"
    private val HORA = DateTimeFormatter.ofPattern("h:mm a")

    data class Preferencias(val minutosAntes: Int = 10, val resumenMatutino: Boolean = true, val horaResumen: LocalTime = LocalTime.of(6, 0))

    // ---------- Caché local ----------

    fun guardarCache(ctx: Context, bloques: List<BloqueHorario>, config: ConfigColegio, sinClase: Set<LocalDate>) {
        val arr = JSONArray()
        bloques.forEach {
            arr.put(JSONObject().put("g", it.grado).put("m", it.materia).put("d", it.diaCiclo)
                .put("i", it.inicio.toString()).put("f", it.fin.toString()))
        }
        prefs(ctx).edit {
            putString("bloques", arr.toString())
            putInt("diasCiclo", config.diasCiclo)
            putString("fechaDia1", config.fechaDia1.toString())
            putStringSet("sinClase", sinClase.map(LocalDate::toString).toSet())
        }
    }

    fun preferencias(ctx: Context) = prefs(ctx).run {
        Preferencias(getInt("minutosAntes", 10), getBoolean("resumen", true))
    }

    fun guardarPreferencias(ctx: Context, p: Preferencias) {
        prefs(ctx).edit { putInt("minutosAntes", p.minutosAntes); putBoolean("resumen", p.resumenMatutino) }
        programarSiguiente(ctx)
    }

    fun limpiar(ctx: Context) {
        prefs(ctx).edit { remove("bloques") }
        alarmas(ctx).cancel(intentAlarma(ctx, null))
    }

    private data class Cache(val ciclo: CicloEscolar, val bloques: List<BloqueHorario>)

    private fun leerCache(ctx: Context): Cache? {
        val p = prefs(ctx)
        val json = p.getString("bloques", null) ?: return null
        val arr = JSONArray(json)
        val bloques = (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            BloqueHorario(0, 0, o.getString("g"), o.getString("m"), o.getInt("d"),
                LocalTime.parse(o.getString("i")), LocalTime.parse(o.getString("f")))
        }
        val ciclo = CicloEscolar(
            p.getInt("diasCiclo", 6),
            LocalDate.parse(p.getString("fechaDia1", LocalDate.now().toString())),
            p.getStringSet("sinClase", emptySet())!!.map(LocalDate::parse).toSet(),
        )
        return Cache(ciclo, bloques)
    }

    // ---------- Programación ----------

    private data class Evento(val cuando: LocalDateTime, val id: Int, val titulo: String, val texto: String)

    fun programarSiguiente(ctx: Context) {
        val cache = leerCache(ctx) ?: return
        val pref = preferencias(ctx)
        val ahora = LocalDateTime.now().plusSeconds(5)
        val evento = proximoEvento(cache, pref, ahora) ?: return

        val pi = intentAlarma(ctx, evento)
        val ms = evento.cuando.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val am = alarmas(ctx)
        val exacta = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()
        if (exacta) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, pi)
        else am.setWindow(AlarmManager.RTC_WAKEUP, ms, 60_000, pi)   // puede llegar hasta 1 min tarde
    }

    private fun proximoEvento(c: Cache, p: Preferencias, ahora: LocalDateTime): Evento? {
        for (i in 0L..21L) {
            val fecha = ahora.toLocalDate().plusDays(i)
            val dia = c.ciclo.diaDe(fecha) ?: continue
            val hoy = c.bloques.filter { it.diaCiclo == dia }.sortedBy { it.inicio }
            if (hoy.isEmpty()) continue

            val eventos = buildList {
                if (p.resumenMatutino) add(Evento(
                    fecha.atTime(p.horaResumen), 1,
                    "Hoy es Día $dia · ${hoy.size} ${if (hoy.size == 1) "clase" else "clases"}",
                    hoy.joinToString("  ·  ") { "${it.grado} ${it.inicio.format(HORA)}" },
                ))
                hoy.forEachIndexed { idx, b ->
                    add(Evento(
                        fecha.atTime(b.inicio).minusMinutes(p.minutosAntes.toLong()), 100 + idx,
                        "En ${p.minutosAntes} min: ${b.grado} · ${b.materia}",
                        "${b.inicio.format(HORA)} – ${b.fin.format(HORA)} · Día $dia",
                    ))
                }
            }
            eventos.sortedBy { it.cuando }.firstOrNull { it.cuando.isAfter(ahora) }?.let { return it }
        }
        return null
    }

    private fun intentAlarma(ctx: Context, e: Evento?): PendingIntent {
        val i = Intent(ctx, AvisoReceiver::class.java)
        if (e != null) i.putExtra("id", e.id).putExtra("titulo", e.titulo).putExtra("texto", e.texto)
        return PendingIntent.getBroadcast(ctx, 0, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    // ---------- Notificación ----------

    fun crearCanal(ctx: Context) {
        val canal = NotificationChannel(CANAL, "Clases", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "Te avisa qué grado tienes y cuándo"
        }
        ctx.getSystemService(NotificationManager::class.java).createNotificationChannel(canal)
    }

    internal fun mostrar(ctx: Context, id: Int, titulo: String, texto: String) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        crearCanal(ctx)
        val abrir = PendingIntent.getActivity(
            ctx, 0, Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val n = NotificationCompat.Builder(ctx, CANAL)
            .setSmallIcon(R.drawable.ic_notificacion)
            .setColor(0xFFF36B2E.toInt())
            .setContentTitle(titulo)
            .setContentText(texto)
            .setStyle(NotificationCompat.BigTextStyle().bigText(texto))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(abrir)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(ctx).notify(id, n)
    }

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private fun alarmas(ctx: Context) = ctx.getSystemService(AlarmManager::class.java)
}

/** Suena la alarma: muestra el aviso y deja programado el siguiente. */
class AvisoReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val titulo = intent.getStringExtra("titulo")
        if (titulo != null) Avisos.mostrar(ctx, intent.getIntExtra("id", 1), titulo, intent.getStringExtra("texto").orEmpty())
        Avisos.programarSiguiente(ctx)
    }
}

/** Tras reiniciar el teléfono o cambiar la hora, las alarmas se pierden: se reprograman. */
class ArranqueReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) = Avisos.programarSiguiente(ctx)
}
