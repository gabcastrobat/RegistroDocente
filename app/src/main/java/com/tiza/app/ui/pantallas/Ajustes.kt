package com.tiza.app.ui.pantallas

import android.Manifest
import android.app.AlarmManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.tiza.app.avisos.Avisos
import com.tiza.app.data.ConfigColegio
import com.tiza.app.dominio.CicloEscolar
import com.tiza.app.ui.TizaViewModel
import com.tiza.app.ui.theme.SunsetOrange
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

private val FMT_DIA = DateTimeFormatter.ofPattern("EEE d MMM yyyy", Locale.forLanguageTag("es-CO"))
private fun LocalDate.bonito() = format(FMT_DIA).replaceFirstChar { it.uppercase() }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaAjustes(vm: TizaViewModel) {
    val ctx = LocalContext.current
    var dias by remember(vm.colegio) { mutableIntStateOf(vm.colegio.diasCiclo) }
    var fechaDia1 by remember(vm.colegio) { mutableStateOf(vm.colegio.fechaDia1) }
    var pickerDia1 by remember { mutableStateOf(false) }
    var nuevoSinClase by remember { mutableStateOf(false) }
    var pref by remember { mutableStateOf(Avisos.preferencias(ctx)) }
    var salir by remember { mutableStateOf(false) }

    val cambiado = dias != vm.colegio.diasCiclo || fechaDia1 != vm.colegio.fechaDia1
    val vista = CicloEscolar(dias, fechaDia1, vm.sinClase.map { it.fecha }.toSet()).proximos(LocalDate.now(), 8)

    // Permisos de avisos (se reevalúan al volver a la pantalla)
    var permisoNotif by remember { mutableStateOf(tienePermisoNotif(ctx)) }
    var alarmaExacta by remember { mutableStateOf(puedeAlarmaExacta(ctx)) }
    val pedirNotif = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { permisoNotif = it }
    LaunchedEffect(Unit) { permisoNotif = tienePermisoNotif(ctx); alarmaExacta = puedeAlarmaExacta(ctx) }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp)) {
        item {
            Row(Modifier.statusBarsPadding().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { vm.atras() }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Volver") }
                Text("Ajustes", style = MaterialTheme.typography.headlineSmall)
            }
        }

        // ---- Ciclo ----
        item {
            Tarjeta("Ciclo del colegio", "El horario se repite cada N días con clase. Es igual para todos los docentes.") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Días del ciclo", Modifier.weight(1f))
                    FilledTonalIconButton(onClick = { if (dias > 1) dias-- }) { Text("−") }
                    Text("$dias", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(horizontal = 12.dp))
                    FilledTonalIconButton(onClick = { if (dias < 10) dias++ }) { Text("+") }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Fecha que fue Día 1")
                        Text("Desde aquí se cuentan los días", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    OutlinedButton(onClick = { pickerDia1 = true }) { Text(fechaDia1.bonito()) }
                }
                HorizontalDivider()
                Text("Así quedan los próximos días", style = MaterialTheme.typography.labelLarge)
                vista.forEach { (f, d) ->
                    Row { Text(f.bonito(), Modifier.weight(1f)); Text("Día $d", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleSmall) }
                }
                if (cambiado) Button(onClick = { vm.guardarColegio(ConfigColegio(dias, fechaDia1)) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Guardar ciclo")
                }
            }
        }

        // ---- Días sin clase ----
        item {
            Tarjeta("Días sin clase", "Festivos, paros, jornadas pedagógicas… Ese día no cuenta y el siguiente hereda su número.") {
                val futuros = vm.sinClase.filter { !it.fecha.isBefore(LocalDate.now().minusDays(30)) }
                if (futuros.isEmpty()) Text("Ninguno registrado", color = MaterialTheme.colorScheme.onSurfaceVariant)
                futuros.forEach { d ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(d.fecha.bonito(), style = MaterialTheme.typography.titleSmall)
                            Text(d.motivo, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { vm.quitarSinClase(d.fecha) }) { Icon(Icons.Rounded.Close, "Quitar") }
                    }
                }
                FilledTonalButton(onClick = { nuevoSinClase = true }) { Text("Agregar día sin clase") }
            }
        }

        // ---- Avisos ----
        item {
            Tarjeta("Avisos", "Te avisamos qué grado tienes antes de cada clase, aunque no tengas internet.") {
                if (!permisoNotif) Button(
                    onClick = { if (Build.VERSION.SDK_INT >= 33) pedirNotif.launch(Manifest.permission.POST_NOTIFICATIONS) },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Permitir notificaciones") }
                Text("Avisarme antes de clase")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(5, 10, 15).forEach { m ->
                        FilterChip(selected = pref.minutosAntes == m, onClick = {
                            pref = pref.copy(minutosAntes = m); Avisos.guardarPreferencias(ctx, pref)
                        }, label = { Text("$m min") })
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Resumen a las 6:00 a. m.")
                        Text("\"Hoy es Día 3 · 9°A 7:00, 10°B 9:00…\"", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(pref.resumenMatutino, { pref = pref.copy(resumenMatutino = it); Avisos.guardarPreferencias(ctx, pref) })
                }
                if (!alarmaExacta && Build.VERSION.SDK_INT >= 31) {
                    Text("Sin \"alarmas exactas\" el aviso puede llegar hasta 1 minuto tarde.", style = MaterialTheme.typography.bodySmall)
                    TextButton(onClick = {
                        ctx.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${ctx.packageName}")))
                    }) { Text("Activar alarmas exactas") }
                }
                TextButton(onClick = { Avisos.mostrar(ctx, 999, "Así se ve un aviso", "9°A · Matemáticas · 7:00 a. m. – 7:55 a. m. · Día 3") }) {
                    Text("Probar aviso")
                }
            }
        }

        // ---- Cuenta ----
        item {
            Tarjeta(vm.docente?.nombre.orEmpty(), vm.docente?.correo.orEmpty()) {
                OutlinedButton(onClick = { salir = true }, modifier = Modifier.fillMaxWidth()) { Text("Cerrar sesión", color = SunsetOrange) }
            }
        }
    }

    if (pickerDia1) {
        val st = rememberDatePickerState(initialSelectedDateMillis = fechaDia1.aMillis())
        DatePickerDialog(
            onDismissRequest = { pickerDia1 = false },
            confirmButton = { TextButton(onClick = { st.selectedDateMillis?.let { fechaDia1 = it.aFecha() }; pickerDia1 = false }) { Text("Listo") } },
            dismissButton = { TextButton(onClick = { pickerDia1 = false }) { Text("Cancelar") } },
        ) { DatePicker(st) }
    }

    if (nuevoSinClase) {
        val st = rememberDatePickerState(initialSelectedDateMillis = LocalDate.now().aMillis())
        var paso2 by remember { mutableStateOf<LocalDate?>(null) }
        var motivo by remember { mutableStateOf("") }
        if (paso2 == null) DatePickerDialog(
            onDismissRequest = { nuevoSinClase = false },
            confirmButton = { TextButton(onClick = { paso2 = st.selectedDateMillis?.aFecha() }) { Text("Siguiente") } },
            dismissButton = { TextButton(onClick = { nuevoSinClase = false }) { Text("Cancelar") } },
        ) { DatePicker(st) }
        else AlertDialog(
            onDismissRequest = { nuevoSinClase = false },
            title = { Text(paso2!!.bonito()) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(motivo, { motivo = it }, label = { Text("Motivo") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Festivo", "Jornada pedagógica", "Paro").forEach {
                            FilterChip(selected = motivo == it, onClick = { motivo = it }, label = { Text(it) })
                        }
                    }
                }
            },
            confirmButton = { Button(onClick = { vm.marcarSinClase(paso2!!, motivo); nuevoSinClase = false }) { Text("Guardar") } },
            dismissButton = { TextButton(onClick = { nuevoSinClase = false }) { Text("Cancelar") } },
        )
    }

    if (salir) AlertDialog(
        onDismissRequest = { salir = false },
        title = { Text("¿Cerrar sesión?") },
        text = { Text("Dejarás de recibir avisos de clase en este teléfono.") },
        confirmButton = { TextButton(onClick = { salir = false; vm.salir() }) { Text("Cerrar sesión", color = SunsetOrange) } },
        dismissButton = { TextButton(onClick = { salir = false }) { Text("Cancelar") } },
    )
}

@Composable
private fun Tarjeta(titulo: String, subtitulo: String, contenido: @Composable ColumnScope.() -> Unit) {
    Surface(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(titulo, style = MaterialTheme.typography.titleLarge)
            Text(subtitulo, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(2.dp))
            contenido()
        }
    }
}

// El DatePicker de Material trabaja en milisegundos UTC.
private fun LocalDate.aMillis() = atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
private fun Long.aFecha(): LocalDate = Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()

private fun tienePermisoNotif(ctx: android.content.Context) = Build.VERSION.SDK_INT < 33 ||
    ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

private fun puedeAlarmaExacta(ctx: android.content.Context) = Build.VERSION.SDK_INT < 31 ||
    ctx.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()
