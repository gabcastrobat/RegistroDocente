package com.tiza.app.ui.pantallas

import android.content.ActivityNotFoundException
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.size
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
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.tiza.app.data.Escala
import com.tiza.app.data.Estudiante
import com.tiza.app.ocr.LectorLista
import com.tiza.app.ui.Pantalla
import com.tiza.app.ui.TizaViewModel
import com.tiza.app.ui.componentes.Avatar
import com.tiza.app.ui.componentes.FondoPatron
import com.tiza.app.ui.componentes.IconoAgregar
import com.tiza.app.ui.componentes.IconoCamara
import com.tiza.app.ui.componentes.IconoGaleria
import com.tiza.app.ui.componentes.PildoraNota
import com.tiza.app.ui.componentes.SelectorPeriodo
import com.tiza.app.ui.componentes.Vacio
import com.tiza.app.ui.theme.Mango
import com.tiza.app.ui.theme.OceanWater
import com.tiza.app.ui.theme.SunsetOrange
import com.tiza.app.ui.theme.fmt
import kotlinx.coroutines.launch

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
                Vacio("Curso sin estudiantes", "Agrégalos uno por uno, pega la lista del grupo o tómale una foto.") {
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

    if (agregar) DialogoEstudiantes(lista.map { it.nombre }, onGuardar = { vm.agregarEstudiantes(cursoId, it); agregar = false }, onCerrar = { agregar = false })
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
private fun DialogoEstudiantes(existentes: List<String>, onGuardar: (String) -> Unit, onCerrar: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var texto by remember { mutableStateOf("") }
    var leyendo by remember { mutableStateOf(false) }
    var aviso by remember { mutableStateOf<Pair<String, Boolean>?>(null) }   // texto, ¿es problema?
    val n = texto.lines().count { it.isNotBlank() }

    fun leerFoto(foto: Uri) {
        leyendo = true
        aviso = null
        scope.launch {
            try {
                val yaEscritos = texto.lines().filter { it.isNotBlank() }
                val r = LectorLista.leer(ctx, foto, existentes + yaEscritos)
                texto = (yaEscritos + r.nombres).joinToString("\n")
                val saltados = if (r.repetidos == 0) "" else if (r.repetidos == 1) " Salté 1 repetido." else " Salté ${r.repetidos} repetidos."
                aviso = when {
                    r.nombres.isNotEmpty() -> "Leí ${r.nombres.size} ${if (r.nombres.size == 1) "nombre" else "nombres"}.$saltados Revísalos antes de agregar." to false
                    r.repetidos > 0 -> "Todos los nombres de la foto ya están en el curso." to true
                    else -> "No encontré nombres. Prueba con más luz, la hoja derecha y que la lista llene la foto." to true
                }
            } catch (e: Exception) {
                aviso = (e.message ?: "No se pudo leer la foto") to true
            } finally {
                leyendo = false
                LectorLista.borrarFoto(ctx)
            }
        }
    }

    val camara = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok) leerFoto(LectorLista.destinoFoto(ctx))
    }
    val galeria = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) leerFoto(uri)
    }

    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text("Agregar estudiantes") },
        text = {
            Column {
                Text("Uno por línea. Pega la lista desde Excel o WhatsApp, o tómale una foto.",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(
                        onClick = {
                            try { camara.launch(LectorLista.destinoFoto(ctx)) }
                            catch (_: ActivityNotFoundException) { aviso = "No encontré una app de cámara. Usa Galería." to true }
                        },
                        enabled = !leyendo, modifier = Modifier.weight(1f),
                    ) {
                        Icon(IconoCamara, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Foto")
                    }
                    FilledTonalButton(
                        onClick = { galeria.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        enabled = !leyendo, modifier = Modifier.weight(1f),
                    ) {
                        Icon(IconoGaleria, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Galería")
                    }
                }
                if (leyendo) {
                    Spacer(Modifier.height(12.dp))
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                    Text("Leyendo la lista…", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
                }
                aviso?.let { (msg, problema) ->
                    Spacer(Modifier.height(8.dp))
                    Text(msg, style = MaterialTheme.typography.bodySmall,
                        color = if (problema) SunsetOrange else MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    texto, { texto = it }, placeholder = { Text("Ana Gómez\nLuis Pérez\n…") },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 160.dp, max = 320.dp),
                )
            }
        },
        confirmButton = { Button(onClick = { onGuardar(texto) }, enabled = n > 0 && !leyendo) { Text(if (n > 1) "Agregar $n" else "Agregar") } },
        dismissButton = { TextButton(onClick = onCerrar) { Text("Cancelar") } },
    )
}
