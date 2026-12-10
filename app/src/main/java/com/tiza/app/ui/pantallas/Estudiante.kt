package com.tiza.app.ui.pantallas

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.tiza.app.data.Estudiante
import com.tiza.app.data.Nota
import com.tiza.app.ui.TizaViewModel
import com.tiza.app.ui.componentes.AnilloPromedio
import com.tiza.app.ui.componentes.Avatar
import com.tiza.app.ui.componentes.FondoPatron
import com.tiza.app.ui.componentes.IconoAgregar
import com.tiza.app.ui.componentes.PildoraNota
import com.tiza.app.ui.componentes.SelectorNota
import com.tiza.app.ui.componentes.SelectorPeriodo
import com.tiza.app.ui.componentes.Vacio
import com.tiza.app.ui.theme.BrilliantBlue
import com.tiza.app.ui.theme.OceanWater
import com.tiza.app.ui.theme.SunsetOrange
import com.tiza.app.ui.theme.colorNota
import java.time.format.DateTimeFormatter
import java.util.Locale

private val FMT_NOTA = DateTimeFormatter.ofPattern("d MMM", Locale.forLanguageTag("es-CO"))

@Composable
fun PantallaEstudiante(vm: TizaViewModel, estudianteId: Int, cursoId: Int) {
    val e = vm.estudiante(estudianteId) ?: return
    val curso = vm.curso(cursoId)
    val notas = vm.notas.filter { it.estudianteId == estudianteId }
    var nuevaNota by remember { mutableStateOf(false) }
    var sancion by remember { mutableStateOf(false) }
    var abierta by remember { mutableStateOf<Nota?>(null) }
    var menu by remember { mutableStateOf(false) }
    var renombrar by remember { mutableStateOf(false) }
    var borrar by remember { mutableStateOf(false) }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp)) {
        item {
            FondoPatron(Modifier.fillMaxWidth(), forma = RoundedCornerShape(bottomStart = 36.dp, bottomEnd = 36.dp), semilla = estudianteId) {
                Column(Modifier.statusBarsPadding().padding(start = 8.dp, end = 8.dp, bottom = 24.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { vm.atras() }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Volver", tint = Color.White) }
                        Spacer(Modifier.weight(1f))
                        Box {
                            IconButton(onClick = { menu = true }) { Icon(Icons.Rounded.MoreVert, "Más", tint = Color.White) }
                            DropdownMenu(menu, { menu = false }) {
                                DropdownMenuItem({ Text("Cambiar nombre") }, onClick = { menu = false; renombrar = true })
                                DropdownMenuItem({ Text("Eliminar estudiante", color = SunsetOrange) }, onClick = { menu = false; borrar = true })
                            }
                        }
                    }
                    Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Avatar(e.nombre, 52.dp)
                            Spacer(Modifier.height(10.dp))
                            Text(e.nombre, style = MaterialTheme.typography.headlineMedium, color = Color.White)
                            Text("${curso?.grado.orEmpty()} · ${curso?.materia.orEmpty()}", color = OceanWater)
                            if (e.sanciones > 0) {
                                Spacer(Modifier.height(8.dp))
                                Row(Modifier.clip(RoundedCornerShape(50)).background(SunsetOrange).padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Warning, null, tint = Color.White, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (e.sanciones == 1) "1 sanción" else "${e.sanciones} sanciones", color = Color.White, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                        AnilloPromedio(e.promedio, 124.dp)
                    }
                }
            }
        }
        item { SelectorPeriodo(vm.periodo, vm::cambiarPeriodo, Modifier.padding(start = 16.dp, top = 16.dp)) }
        item {
            Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = { nuevaNota = true }, modifier = Modifier.weight(1f).height(52.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BrilliantBlue, contentColor = Color.White),
                ) { Icon(IconoAgregar, null); Spacer(Modifier.width(6.dp)); Text("Nota") }
                Button(
                    onClick = { sancion = true }, modifier = Modifier.weight(1f).height(52.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SunsetOrange, contentColor = Color.White),
                ) { Icon(Icons.Rounded.Warning, null); Spacer(Modifier.width(6.dp)); Text("Sanción") }
            }
        }
        if (notas.isEmpty() && !vm.cargando) item {
            Vacio("Sin notas en el periodo ${vm.periodo}", "Registra la primera con el botón Nota.")
        }
        items(notas, key = { it.id }) { n -> FilaNota(n) { abierta = n } }
    }

    if (nuevaNota) DialogoNota(null, onGuardar = { d, v -> vm.agregarNota(e, d, v); nuevaNota = false }, onCerrar = { nuevaNota = false })
    if (sancion) DialogoSancion(e, vm.periodo, onGuardar = { vm.sancionar(e, it); sancion = false }, onCerrar = { sancion = false })
    abierta?.let { n ->
        if (n.esSancion) AlertDialog(
            onDismissRequest = { abierta = null },
            title = { Text("Sanción") },
            text = { Text("${n.descripcion.removePrefix("Sanción: ")}\n\nRegistrada el ${n.fecha.format(FMT_NOTA)} · cuenta como 1.0") },
            confirmButton = { TextButton(onClick = { vm.borrarNota(e, n); abierta = null }) { Text("Quitar sanción", color = SunsetOrange) } },
            dismissButton = { TextButton(onClick = { abierta = null }) { Text("Cerrar") } },
        ) else DialogoNota(
            n, onGuardar = { d, v -> vm.editarNota(e, n, d, v); abierta = null },
            onCerrar = { abierta = null }, onBorrar = { vm.borrarNota(e, n); abierta = null },
        )
    }
    if (renombrar) {
        var nombre by remember { mutableStateOf(e.nombre) }
        AlertDialog(
            onDismissRequest = { renombrar = false },
            title = { Text("Cambiar nombre") },
            text = { OutlinedTextField(nombre, { nombre = it }, singleLine = true) },
            confirmButton = { Button(onClick = { vm.renombrarEstudiante(e, nombre); renombrar = false }, enabled = nombre.isNotBlank()) { Text("Guardar") } },
            dismissButton = { TextButton(onClick = { renombrar = false }) { Text("Cancelar") } },
        )
    }
    if (borrar) AlertDialog(
        onDismissRequest = { borrar = false },
        title = { Text("¿Eliminar a ${e.nombre}?") },
        text = { Text("Se borran también todas sus notas y sanciones.") },
        confirmButton = { TextButton(onClick = { borrar = false; vm.borrarEstudiante(e) }) { Text("Eliminar", color = SunsetOrange) } },
        dismissButton = { TextButton(onClick = { borrar = false }) { Text("Cancelar") } },
    )
}

@Composable
private fun FilaNota(n: Nota, onClick: () -> Unit) {
    Surface(
        onClick = onClick, shape = RoundedCornerShape(18.dp),
        color = if (n.esSancion) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(width = 6.dp, height = 36.dp).clip(RoundedCornerShape(50)).background(colorNota(n.valor)))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                if (n.esSancion) Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Warning, null, tint = SunsetOrange, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("SANCIÓN", color = SunsetOrange, style = MaterialTheme.typography.labelMedium)
                }
                Text(n.descripcion.removePrefix("Sanción: "), style = MaterialTheme.typography.titleSmall)
                Text(n.fecha.format(FMT_NOTA), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            PildoraNota(n.valor)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DialogoNota(inicial: Nota?, onGuardar: (String, Double) -> Unit, onCerrar: () -> Unit, onBorrar: (() -> Unit)? = null) {
    var descripcion by remember { mutableStateOf(inicial?.descripcion ?: "") }
    var valor by remember { mutableDoubleStateOf(inicial?.valor ?: 3.0) }
    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text(if (inicial == null) "Nueva nota" else "Editar nota") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(descripcion, { descripcion = it }, label = { Text("Actividad") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Taller", "Quiz", "Examen", "Tarea", "Exposición", "Participación").forEach {
                        SuggestionChip(onClick = { descripcion = it }, label = { Text(it) })
                    }
                }
                SelectorNota(valor) { valor = it }
            }
        },
        confirmButton = { Button(onClick = { onGuardar(descripcion, valor) }, enabled = descripcion.isNotBlank()) { Text("Guardar") } },
        dismissButton = {
            Row {
                if (onBorrar != null) TextButton(onClick = onBorrar) { Text("Eliminar", color = SunsetOrange) }
                TextButton(onClick = onCerrar) { Text("Cancelar") }
            }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DialogoSancion(e: Estudiante, periodo: Int, onGuardar: (String) -> Unit, onCerrar: () -> Unit) {
    var motivo by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onCerrar,
        icon = {
            Box(Modifier.size(52.dp).clip(CircleShape).background(SunsetOrange), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Warning, null, tint = Color.White)
            }
        },
        title = { Text("Sancionar a ${e.nombre.substringBefore(' ')}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Se registra como una nota de 1.0 en el periodo $periodo y baja su promedio.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(motivo, { motivo = it }, label = { Text("Motivo") }, modifier = Modifier.fillMaxWidth())
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Indisciplina", "Copia", "Uso del celular", "Irrespeto", "Evasión de clase").forEach {
                        SuggestionChip(onClick = { motivo = it }, label = { Text(it) })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onGuardar(motivo) }, enabled = motivo.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = SunsetOrange, contentColor = Color.White),
            ) { Text("Registrar sanción") }
        },
        dismissButton = { TextButton(onClick = onCerrar) { Text("Cancelar") } },
    )
}
