package com.tiza.app.ui.pantallas

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tiza.app.data.BloqueHorario
import com.tiza.app.ui.Pantalla
import com.tiza.app.ui.TizaViewModel
import com.tiza.app.ui.componentes.FondoPatron
import com.tiza.app.ui.theme.Fredoka
import com.tiza.app.ui.theme.Mango
import com.tiza.app.ui.theme.OceanWater
import com.tiza.app.ui.theme.OilerNavy
import com.tiza.app.ui.theme.SunsetOrange
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val ES = Locale.forLanguageTag("es-CO")
val FMT_HORA: DateTimeFormatter = DateTimeFormatter.ofPattern("h:mm a", ES)
private val FMT_FECHA = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", ES)
private val FMT_CORTO = DateTimeFormatter.ofPattern("EEE d", ES)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaHoy(vm: TizaViewModel) {
    // Reloj que se refresca cada 30 s para mover "en curso" / "próxima".
    val ahora by produceState(LocalDateTime.now()) {
        while (true) { delay(30_000); value = LocalDateTime.now() }
    }
    val hoy = ahora.toLocalDate()
    val ciclo = vm.ciclo
    val diaHoy = ciclo.diaDe(hoy)
    val clasesHoy = vm.horario.filter { it.diaCiclo == diaHoy }.sortedBy { it.inicio }
    val proximos = ciclo.proximos(hoy.plusDays(1), 6)
    val sinClaseHoy = vm.sinClase.firstOrNull { it.fecha == hoy }
    var confirmar by remember { mutableStateOf(false) }

    PullToRefreshBox(isRefreshing = vm.cargando, onRefresh = vm::sincronizar, modifier = Modifier.fillMaxSize()) {
        LazyColumn(Modifier.fillMaxSize()) {
            item { Cabecera(vm, hoy, diaHoy, proximos.firstOrNull(), sinClaseHoy?.motivo) }

            if (diaHoy != null && clasesHoy.isNotEmpty()) {
                val enCurso = clasesHoy.firstOrNull { ahora.toLocalTime() in it.inicio..it.fin }
                val siguiente = clasesHoy.firstOrNull { it.inicio > ahora.toLocalTime() }
                item {
                    TarjetaAhora(enCurso, siguiente, ahora) { vm.ir(Pantalla.DetalleCurso(it.cursoId)) }
                }
                item { Titulo("Tus clases de hoy · ${clasesHoy.size}") }
                items(clasesHoy, key = { it.id }) { b ->
                    FilaClase(b, ahora) { vm.ir(Pantalla.DetalleCurso(b.cursoId)) }
                }
            } else if (diaHoy != null) {
                item {
                    Aviso("Hoy no tienes clases en el Día $diaHoy", "Agrega tus bloques en la pestaña Horario.")
                }
            }

            if (proximos.isNotEmpty()) {
                item { Titulo("Próximos días") }
                item {
                    LazyRow(contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(proximos) { (fecha, dia) ->
                            val n = vm.horario.count { it.diaCiclo == dia }
                            ChipDia(fecha, dia, n)
                        }
                    }
                }
            }

            item {
                Box(Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
                    if (sinClaseHoy != null) {
                        TextButton(onClick = { vm.quitarSinClase(hoy) }) { Text("Deshacer: hoy sí hubo clase") }
                    } else if (diaHoy != null) {
                        OutlinedButton(onClick = { confirmar = true }, border = BorderStroke(1.5.dp, SunsetOrange)) {
                            Text("Hoy no hay clase", color = SunsetOrange)
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    if (confirmar && diaHoy != null) {
        var motivo by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { confirmar = false },
            title = { Text("¿Hoy no hay clase?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Hoy no contará como Día $diaHoy. El siguiente día con clase pasará a ser el Día $diaHoy y todo se corre. Aplica para todo el colegio.")
                    OutlinedTextField(motivo, { motivo = it }, label = { Text("Motivo (opcional)") }, singleLine = true)
                }
            },
            confirmButton = { TextButton(onClick = { vm.marcarSinClase(hoy, motivo); confirmar = false }) { Text("Sí, correr días") } },
            dismissButton = { TextButton(onClick = { confirmar = false }) { Text("Cancelar") } },
        )
    }
}

@Composable
private fun Cabecera(vm: TizaViewModel, hoy: LocalDate, dia: Int?, siguiente: Pair<LocalDate, Int>?, motivoSinClase: String?) {
    FondoPatron(Modifier.fillMaxWidth(), forma = RoundedCornerShape(bottomStart = 36.dp, bottomEnd = 36.dp)) {
        Column(Modifier.statusBarsPadding().padding(horizontal = 24.dp).padding(top = 8.dp, bottom = 28.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Hola, ${vm.docente?.nombre?.substringBefore(' ').orEmpty()}",
                    color = OceanWater, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { vm.ir(Pantalla.Ajustes) }) {
                    Icon(Icons.Rounded.Settings, "Ajustes", tint = OceanWater)
                }
            }
            Text(hoy.format(FMT_FECHA).replaceFirstChar { it.uppercase() }, color = Color.White.copy(alpha = 0.75f))
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (dia != null) {
                    Box(Modifier.size(104.dp).clip(CircleShape).background(Mango), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("DÍA", color = OilerNavy, fontFamily = Fredoka, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("$dia", color = OilerNavy, fontFamily = Fredoka, fontWeight = FontWeight.Bold, fontSize = 52.sp, lineHeight = 52.sp)
                        }
                    }
                    Spacer(Modifier.width(18.dp))
                    Column {
                        Text("Hoy es", color = OceanWater, style = MaterialTheme.typography.titleMedium)
                        Text("Día $dia de ${vm.colegio.diasCiclo}", color = Color.White, style = MaterialTheme.typography.headlineMedium)
                    }
                } else {
                    Column {
                        Text(motivoSinClase ?: "Hoy no hay clase", color = Color.White, style = MaterialTheme.typography.headlineMedium)
                        if (siguiente != null) Text(
                            "${siguiente.first.format(FMT_CORTO).replaceFirstChar { it.uppercase() }} es Día ${siguiente.second}",
                            color = Mango, style = MaterialTheme.typography.titleLarge,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TarjetaAhora(enCurso: BloqueHorario?, siguiente: BloqueHorario?, ahora: LocalDateTime, onClick: (BloqueHorario) -> Unit) {
    val b = enCurso ?: siguiente
    Card(
        Modifier.fillMaxWidth().padding(20.dp).clickable(enabled = b != null) { b?.let(onClick) },
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = if (enCurso != null) SunsetOrange else MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(Modifier.padding(20.dp)) {
            if (b == null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.CheckCircle, null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text("Terminaste las clases de hoy", style = MaterialTheme.typography.titleMedium)
                }
                return@Column
            }
            val claro = enCurso != null
            val texto = if (claro) Color.White else MaterialTheme.colorScheme.onSurface
            val etiqueta = if (claro) "EN CURSO" else {
                val min = Duration.between(ahora.toLocalTime(), b.inicio).toMinutes()
                if (min < 60) "PRÓXIMA · en $min min" else "PRÓXIMA · ${b.inicio.format(FMT_HORA)}"
            }
            Text(etiqueta, color = if (claro) Color.White.copy(alpha = 0.85f) else SunsetOrange,
                fontFamily = Fredoka, fontWeight = FontWeight.Bold, fontSize = 13.sp, letterSpacing = 1.sp)
            Text(b.grado, color = texto, style = MaterialTheme.typography.displaySmall)
            Text("${b.materia} · ${b.inicio.format(FMT_HORA)} – ${b.fin.format(FMT_HORA)}", color = texto.copy(alpha = 0.8f))
            if (claro) {
                val total = Duration.between(b.inicio, b.fin).seconds.toFloat()
                val pasado = Duration.between(b.inicio, ahora.toLocalTime()).seconds.toFloat()
                Spacer(Modifier.height(12.dp))
                LinearProgressIndicator(
                    progress = { (pasado / total).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)),
                    color = Color.White, trackColor = Color.White.copy(alpha = 0.3f),
                )
            }
        }
    }
}

@Composable
private fun FilaClase(b: BloqueHorario, ahora: LocalDateTime, onClick: () -> Unit) {
    val t = ahora.toLocalTime()
    val terminada = t > b.fin
    val enCurso = t in b.inicio..b.fin
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.width(72.dp)) {
            Text(b.inicio.format(FMT_HORA), style = MaterialTheme.typography.titleSmall,
                color = if (terminada) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.onBackground)
            Text(b.fin.format(FMT_HORA), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
        }
        Surface(
            onClick = onClick, modifier = Modifier.weight(1f), shape = RoundedCornerShape(18.dp),
            color = if (terminada) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surface,
            border = if (enCurso) BorderStroke(2.dp, SunsetOrange) else null,
        ) {
            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(
                    when { enCurso -> SunsetOrange; terminada -> MaterialTheme.colorScheme.outline; else -> MaterialTheme.colorScheme.primary }))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(b.grado, style = MaterialTheme.typography.titleMedium)
                    Text(b.materia, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (terminada) Icon(Icons.Rounded.CheckCircle, "Terminada", tint = MaterialTheme.colorScheme.outline)
            }
        }
    }
}

@Composable
private fun ChipDia(fecha: LocalDate, dia: Int, clases: Int) {
    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(fecha.format(FMT_CORTO).replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Día $dia", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
            Text(if (clases == 1) "1 clase" else "$clases clases", style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
fun Titulo(texto: String) {
    Text(texto, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 8.dp))
}

@Composable
private fun Aviso(titulo: String, texto: String) {
    Surface(Modifier.fillMaxWidth().padding(20.dp), shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.primaryContainer) {
        Column(Modifier.padding(20.dp)) {
            Text(titulo, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
            Text(texto, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f))
        }
    }
}
