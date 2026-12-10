package com.tiza.app.ui.pantallas

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.tiza.app.data.Curso
import com.tiza.app.ui.Pantalla
import com.tiza.app.ui.TizaViewModel
import com.tiza.app.ui.componentes.FondoPatron
import com.tiza.app.ui.componentes.IconoAgregar
import com.tiza.app.ui.componentes.PildoraNota
import com.tiza.app.ui.componentes.SelectorPeriodo
import com.tiza.app.ui.componentes.Vacio
import com.tiza.app.ui.theme.BrilliantBlue
import com.tiza.app.ui.theme.Mango
import com.tiza.app.ui.theme.OceanWater
import com.tiza.app.ui.theme.OilerNavy
import com.tiza.app.ui.theme.SunsetOrange

private val coloresCurso = listOf(SunsetOrange, BrilliantBlue, Mango, Color(0xFF2E8C88))

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaCursos(vm: TizaViewModel) {
    var editar by remember { mutableStateOf<Curso?>(null) }
    var nuevo by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize()) {
        PullToRefreshBox(isRefreshing = vm.cargando, onRefresh = vm::sincronizar) {
            LazyVerticalGrid(
                GridCells.Adaptive(160.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column(Modifier.statusBarsPadding().padding(top = 16.dp, bottom = 4.dp)) {
                        Text("Mis cursos", style = MaterialTheme.typography.headlineMedium)
                        Spacer(Modifier.height(8.dp))
                        SelectorPeriodo(vm.periodo, vm::cambiarPeriodo)
                    }
                }
                if (vm.cursos.isEmpty() && !vm.cargando) item(span = { GridItemSpan(maxLineSpan) }) {
                    Vacio("Aún no tienes cursos", "Crea tu primer curso, por ejemplo 9°A · Matemáticas.")
                }
                items(vm.cursos, key = { it.id }) { c ->
                    TarjetaCurso(c, coloresCurso[(c.id) % coloresCurso.size]) { vm.ir(Pantalla.DetalleCurso(c.id)) }
                }
            }
        }
        ExtendedFloatingActionButton(
            onClick = { nuevo = true },
            icon = { Icon(IconoAgregar, null) }, text = { Text("Nuevo curso") },
            containerColor = SunsetOrange, contentColor = Color.White,
            modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp),
        )
    }

    if (nuevo || editar != null) DialogoCurso(
        inicial = editar,
        onGuardar = { g, m -> vm.guardarCurso(editar?.id, g, m); nuevo = false; editar = null },
        onCerrar = { nuevo = false; editar = null },
    )
}

@Composable
private fun TarjetaCurso(c: Curso, acento: Color, onClick: () -> Unit) {
    Surface(onClick = onClick, shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface) {
        Column {
            FondoPatron(Modifier.fillMaxWidth().height(64.dp), fondo = acento, tinta = Color.White.copy(alpha = 0.18f), semilla = c.id) {
                Text(c.grado, style = MaterialTheme.typography.headlineMedium, color = if (acento == Mango) OilerNavy else Color.White,
                    modifier = Modifier.align(Alignment.CenterStart).padding(horizontal = 16.dp))
            }
            Column(Modifier.padding(16.dp)) {
                Text(c.materia, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${c.estudiantes} est.", style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                    PildoraNota(c.promedio)
                }
            }
        }
    }
}

@Composable
fun DialogoCurso(inicial: Curso?, onGuardar: (String, String) -> Unit, onCerrar: () -> Unit) {
    var grado by remember { mutableStateOf(inicial?.grado ?: "") }
    var materia by remember { mutableStateOf(inicial?.materia ?: "") }
    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text(if (inicial == null) "Nuevo curso" else "Editar curso") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(grado, { grado = it }, label = { Text("Grado y grupo") }, placeholder = { Text("9°A") }, singleLine = true)
                // Atajos para no pelear con el símbolo ° en el teclado
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("6°", "7°", "8°", "9°", "10°", "11°").forEach { g ->
                        Box(Modifier.clip(CircleShape).background(OceanWater).clickable { grado = g }.padding(horizontal = 8.dp, vertical = 4.dp)) {
                            Text(g, color = Color(0xFF19244E))
                        }
                    }
                }
                OutlinedTextField(materia, { materia = it }, label = { Text("Materia") }, placeholder = { Text("Matemáticas") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(onClick = { onGuardar(grado, materia) }, enabled = grado.isNotBlank() && materia.isNotBlank()) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onCerrar) { Text("Cancelar") } },
    )
}

