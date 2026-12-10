package com.tiza.app.ui.pantallas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Create
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.tiza.app.data.Escala
import com.tiza.app.data.Estudiante
import com.tiza.app.ui.Pantalla
import com.tiza.app.ui.TizaViewModel
import com.tiza.app.ui.componentes.Avatar
import com.tiza.app.ui.componentes.FondoPatron
import com.tiza.app.ui.componentes.IconoAgregar
import com.tiza.app.ui.componentes.PildoraNota
import com.tiza.app.ui.componentes.SelectorPeriodo
import com.tiza.app.ui.componentes.Vacio
import com.tiza.app.ui.theme.Mango
import com.tiza.app.ui.theme.OceanWater
import com.tiza.app.ui.theme.SunsetOrange
import com.tiza.app.ui.theme.fmt

@Composable
fun PantallaCurso(vm: TizaViewModel, cursoId: Int) {
    val curso = vm.curso(cursoId) ?: return
    val lista = vm.estudiantes.filter { it.cursoId == cursoId }
    var filtro by remember { mutableStateOf("") }
    var menu by remember { mutableStateOf(false) }
    var editar by remember { mutableStateOf(false) }
    var borrar by remember { mutableStateOf(false) }
    var agregar by remember { mutableStateOf(false) }

    val visibles = if (filtro.isBlank()) lista else lista.filter { it.nombre.contains(filtro.trim(), ignoreCase = true) }
    val conNota = lista.mapNotNull { it.promedio }
    val promedio = if (conNota.isEmpty()) null else conNota.average()
    val enRiesgo = conNota.count { it < Escala.APRUEBA }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 160.dp)) {
            item {
                FondoPatron(Modifier.fillMaxWidth(), forma = RoundedCornerShape(bottomStart = 36.dp, bottomEnd = 36.dp), semilla = cursoId) {
                    Column(Modifier.statusBarsPadding().padding(start = 8.dp, end = 8.dp, bottom = 24.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { vm.atras() }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Volver", tint = Color.White) }
                            Spacer(Modifier.weight(1f))
                            Box {
                                IconButton(onClick = { menu = true }) { Icon(Icons.Rounded.MoreVert, "Más", tint = Color.White) }
                                DropdownMenu(menu, { menu = false }) {
                                    DropdownMenuItem({ Text("Editar curso") }, onClick = { menu = false; editar = true })
                                    DropdownMenuItem({ Text("Eliminar curso", color = SunsetOrange) }, onClick = { menu = false; borrar = true })
                                }
                            }
                        }
                        Column(Modifier.padding(horizontal = 16.dp)) {
                            Text(curso.grado, style = MaterialTheme.typography.displayMedium, color = Color.White)
                            Text(curso.materia, style = MaterialTheme.typography.titleLarge, color = OceanWater)
                            Spacer(Modifier.height(16.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Dato("${lista.size}", "estudiantes", OceanWater)
                                Dato(promedio?.fmt() ?: "—", "promedio", Mango)
                                Dato("$enRiesgo", "en riesgo", SunsetOrange)
                            }
                        }
                    }
                }
            }
            item {
                SelectorPeriodo(vm.periodo, vm::cambiarPeriodo, Modifier.padding(start = 16.dp, top = 16.dp))
            }
            if (lista.size > 8) item {
                OutlinedTextField(
                    filtro, { filtro = it }, placeholder = { Text("Buscar estudiante") },
                    leadingIcon = { Icon(Icons.Rounded.Search, null) }, singleLine = true,
                    shape = RoundedCornerShape(50),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    ),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
            if (lista.isEmpty() && !vm.cargando) item {
                Vacio("Curso sin estudiantes", "Agrégalos uno por uno o pega la lista completa del grupo.") {
                    Button(onClick = { agregar = true }) { Text("Agregar estudiantes") }
                }
            }
            items(visibles, key = { it.id }) { e ->
                FilaEstudiante(e) { vm.ir(Pantalla.DetalleEstudiante(e.id, cursoId)) }
            }
        }

        Column(Modifier.align(Alignment.BottomEnd).padding(20.dp), horizontalAlignment = Alignment.End) {
            FloatingActionButton(onClick = { agregar = true }, containerColor = OceanWater, contentColor = Color(0xFF19244E)) {
                Icon(IconoAgregar, "Agregar estudiantes")
            }
            if (lista.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                ExtendedFloatingActionButton(
                    onClick = { vm.ir(Pantalla.Calificar(cursoId)) },
                    icon = { Icon(Icons.Rounded.Create, null) }, text = { Text("Calificar actividad") },
                    containerColor = SunsetOrange, contentColor = Color.White,
                )
            }
        }
    }

    if (agregar) DialogoEstudiantes(onGuardar = { vm.agregarEstudiantes(cursoId, it); agregar = false }, onCerrar = { agregar = false })
    if (editar) DialogoCurso(curso, onGuardar = { g, m -> vm.guardarCurso(cursoId, g, m); editar = false }, onCerrar = { editar = false })
    if (borrar) AlertDialog(
        onDismissRequest = { borrar = false },
        title = { Text("¿Eliminar ${curso.grado}?") },
        text = { Text("Se borran sus ${lista.size} estudiantes, todas sus notas y sus clases del horario. No se puede deshacer.") },
        confirmButton = { TextButton(onClick = { borrar = false; vm.borrarCurso(cursoId) }) { Text("Eliminar", color = SunsetOrange) } },
        dismissButton = { TextButton(onClick = { borrar = false }) { Text("Cancelar") } },
    )
}

@Composable
private fun Dato(valor: String, etiqueta: String, color: Color) {
    Surface(shape = RoundedCornerShape(18.dp), color = Color.White.copy(alpha = 0.08f)) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Text(valor, style = MaterialTheme.typography.headlineSmall, color = color)
            Text(etiqueta, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.7f))
        }
    }
}

@Composable
private fun FilaEstudiante(e: Estudiante, onClick: () -> Unit) {
    Surface(
        onClick = onClick, shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Avatar(e.nombre)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(e.nombre, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                val detalle = buildString {
                    append(if (e.notas == 1) "1 nota" else "${e.notas} notas")
                    if (e.sanciones > 0) append(" · ")
                }
                Row {
                    Text(detalle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (e.sanciones > 0) Text(
                        if (e.sanciones == 1) "1 sanción" else "${e.sanciones} sanciones",
                        style = MaterialTheme.typography.bodySmall, color = SunsetOrange,
                    )
                }
            }
            PildoraNota(e.promedio)
        }
    }
}

@Composable
private fun DialogoEstudiantes(onGuardar: (String) -> Unit, onCerrar: () -> Unit) {
    var texto by remember { mutableStateOf("") }
    val n = texto.lines().count { it.isNotBlank() }
    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text("Agregar estudiantes") },
        text = {
            Column {
                Text("Uno por línea. Puedes pegar la lista completa desde Excel o WhatsApp.",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    texto, { texto = it }, placeholder = { Text("Ana Gómez\nLuis Pérez\n…") },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 160.dp),
                )
            }
        },
        confirmButton = { Button(onClick = { onGuardar(texto) }, enabled = n > 0) { Text(if (n > 1) "Agregar $n" else "Agregar") } },
        dismissButton = { TextButton(onClick = onCerrar) { Text("Cancelar") } },
    )
}
