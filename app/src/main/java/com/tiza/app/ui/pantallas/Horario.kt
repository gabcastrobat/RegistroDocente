package com.tiza.app.ui.pantallas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.tiza.app.data.Curso
import com.tiza.app.ui.TizaViewModel
import com.tiza.app.ui.componentes.IconoAgregar
import com.tiza.app.ui.componentes.Vacio
import com.tiza.app.ui.theme.SunsetOrange
import java.time.LocalDate
import java.time.LocalTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaHorario(vm: TizaViewModel) {
    val n = vm.colegio.diasCiclo
    val diaHoy = vm.ciclo.diaDe(LocalDate.now())
    var dia by rememberSaveable { mutableIntStateOf(diaHoy ?: 1) }
    if (dia > n) dia = 1
    var agregar by remember { mutableStateOf(false) }
    val bloques = vm.horario.filter { it.diaCiclo == dia }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Column(Modifier.statusBarsPadding().padding(start = 16.dp, top = 16.dp, end = 16.dp)) {
                Text("Horario", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Ciclo de $n días" + (diaHoy?.let { " · hoy es Día $it" } ?: " · hoy no hay clase"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            PrimaryScrollableTabRow(selectedTabIndex = dia - 1, edgePadding = 16.dp, containerColor = Color.Transparent) {
                (1..n).forEach { d ->
                    Tab(selected = d == dia, onClick = { dia = d }, text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Día $d", style = MaterialTheme.typography.titleSmall)
                            if (d == diaHoy) { Spacer(Modifier.width(4.dp)); Text("•", color = SunsetOrange) }
                        }
                    })
                }
            }
            LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 96.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (bloques.isEmpty()) item {
                    Vacio("Día $dia libre", if (vm.cursos.isEmpty()) "Primero crea tus cursos." else "Agrega las clases que dictas este día.")
                }
                items(bloques, key = { it.id }) { b ->
                    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface) {
                        Row(Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.width(78.dp)) {
                                Text(b.inicio.format(FMT_HORA), style = MaterialTheme.typography.titleSmall)
                                Text(b.fin.format(FMT_HORA), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                            }
                            Column(Modifier.weight(1f)) {
                                Text(b.grado, style = MaterialTheme.typography.titleLarge)
                                Text(b.materia, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { vm.borrarBloque(b.id) }) {
                                Icon(Icons.Rounded.Delete, "Quitar clase", tint = MaterialTheme.colorScheme.outline)
                            }
                        }
                    }
                }
            }
        }
        if (vm.cursos.isNotEmpty()) ExtendedFloatingActionButton(
            onClick = { agregar = true }, icon = { Icon(IconoAgregar, null) }, text = { Text("Clase en Día $dia") },
            containerColor = SunsetOrange, contentColor = Color.White,
            modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp),
        )
    }

    if (agregar) DialogoBloque(dia, vm.cursos, onGuardar = { c, i, f -> vm.agregarBloque(c, dia, i, f); agregar = false }, onCerrar = { agregar = false })
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun DialogoBloque(dia: Int, cursos: List<Curso>, onGuardar: (Int, LocalTime, LocalTime) -> Unit, onCerrar: () -> Unit) {
    var curso by remember { mutableStateOf(cursos.firstOrNull()?.id) }
    var inicio by remember { mutableStateOf(LocalTime.of(7, 0)) }
    var fin by remember { mutableStateOf(LocalTime.of(7, 55)) }
    var eligiendo by remember { mutableStateOf<String?>(null) }   // "inicio" | "fin"

    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text("Clase en Día $dia") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Curso", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    cursos.forEach { c ->
                        FilterChip(selected = curso == c.id, onClick = { curso = c.id }, label = { Text("${c.grado} · ${c.materia}") })
                    }
                }
                Text("Hora", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(onClick = { eligiendo = "inicio" }) { Text(inicio.format(FMT_HORA)) }
                    Text("a")
                    OutlinedButton(onClick = { eligiendo = "fin" }) { Text(fin.format(FMT_HORA)) }
                }
                if (!fin.isAfter(inicio)) Text("La hora final debe ser después del inicio", color = SunsetOrange)
            }
        },
        confirmButton = {
            Button(onClick = { onGuardar(curso!!, inicio, fin) }, enabled = curso != null && fin.isAfter(inicio)) { Text("Agregar") }
        },
        dismissButton = { TextButton(onClick = onCerrar) { Text("Cancelar") } },
    )

    eligiendo?.let { cual ->
        val base = if (cual == "inicio") inicio else fin
        val estado = rememberTimePickerState(base.hour, base.minute, is24Hour = false)
        AlertDialog(
            onDismissRequest = { eligiendo = null },
            text = { TimePicker(estado) },
            confirmButton = {
                TextButton(onClick = {
                    val t = LocalTime.of(estado.hour, estado.minute)
                    if (cual == "inicio") {
                        val duracion = java.time.Duration.between(inicio, fin).takeIf { !it.isNegative && !it.isZero } ?: java.time.Duration.ofMinutes(55)
                        inicio = t; fin = t.plus(duracion)                       // conserva la duración
                    } else fin = t
                    eligiendo = null
                }) { Text("Listo") }
            },
            dismissButton = { TextButton(onClick = { eligiendo = null }) { Text("Cancelar") } },
        )
    }
}
