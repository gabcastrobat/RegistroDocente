package com.tiza.app.ui.pantallas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tiza.app.data.Escala
import com.tiza.app.ui.TizaViewModel
import com.tiza.app.ui.componentes.Avatar
import com.tiza.app.ui.theme.Fredoka
import com.tiza.app.ui.theme.SunsetOrange
import com.tiza.app.ui.theme.colorNota
import com.tiza.app.ui.theme.fmt

/** "4,5" o "4.5" o "45" → 4.5. Devuelve null si no es una nota válida. */
fun leerNota(texto: String): Double? {
    val t = texto.trim().replace(',', '.')
    if (t.isEmpty()) return null
    val v = t.toDoubleOrNull()?.let { if (it > 5 && it <= 50 && '.' !in t) it / 10 else it } ?: return null
    return if (v in Escala.MIN..Escala.MAX) Math.round(v * 10) / 10.0 else null
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PantallaCalificar(vm: TizaViewModel, cursoId: Int) {
    val curso = vm.curso(cursoId)
    val lista = vm.estudiantes.filter { it.cursoId == cursoId }
    var actividad by remember { mutableStateOf("") }
    val valores = remember { mutableStateMapOf<Int, String>() }

    val validas = valores.mapNotNull { (id, t) -> leerNota(t)?.let { id to it } }.toMap()
    val invalidas = valores.count { (_, t) -> t.isNotBlank() && leerNota(t) == null }

    Column(Modifier.fillMaxSize().imePadding()) {
        Surface(color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.statusBarsPadding().padding(bottom = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { vm.atras() }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Volver") }
                    Column {
                        Text("Calificar actividad", style = MaterialTheme.typography.titleLarge)
                        Text("${curso?.grado.orEmpty()} · Periodo ${vm.periodo}", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(actividad, { actividad = it }, label = { Text("Nombre de la actividad") },
                        singleLine = true, modifier = Modifier.fillMaxWidth())
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Taller", "Quiz", "Examen", "Tarea", "Exposición").forEach {
                            SuggestionChip(onClick = { actividad = it }, label = { Text(it) })
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Poner a todos:", style = MaterialTheme.typography.bodyMedium)
                        listOf(5.0, 4.0, 3.0).forEach { v ->
                            AssistChip(onClick = { lista.forEach { valores[it.id] = v.fmt() } }, label = { Text(v.fmt()) })
                        }
                        AssistChip(onClick = { valores.clear() }, label = { Text("Limpiar") })
                    }
                }
            }
        }

        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(vertical = 8.dp)) {
            items(lista, key = { it.id }) { e ->
                val texto = valores[e.id] ?: ""
                val nota = leerNota(texto)
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Avatar(e.nombre, 36.dp)
                    Spacer(Modifier.width(12.dp))
                    Text(e.nombre, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f), maxLines = 1)
                    OutlinedTextField(
                        texto, { valores[e.id] = it.take(4) },
                        modifier = Modifier.width(84.dp),
                        singleLine = true, placeholder = { Text("—", modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center) },
                        isError = texto.isNotBlank() && nota == null,
                        shape = RoundedCornerShape(14.dp),
                        textStyle = TextStyle(fontFamily = Fredoka, fontWeight = FontWeight.Bold, fontSize = 20.sp,
                            textAlign = TextAlign.Center, color = if (nota != null) colorNota(nota) else MaterialTheme.colorScheme.onSurface),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                    )
                }
            }
        }

        Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 8.dp) {
            Column(Modifier.navigationBarsPadding().padding(16.dp)) {
                val pendientes = lista.size - validas.size
                Text(
                    when {
                        invalidas > 0 -> "$invalidas notas no son válidas (usa 1.0 a 5.0)"
                        pendientes > 0 -> "$pendientes sin nota: no se les registrará nada"
                        else -> "Todos calificados ✓"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (invalidas > 0) SunsetOrange else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { vm.calificarActividad(cursoId, actividad, validas) },
                    enabled = actividad.isNotBlank() && validas.isNotEmpty() && invalidas == 0 && !vm.cargando,
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SunsetOrange, contentColor = Color.White),
                ) { Text(if (validas.isEmpty()) "Guardar" else "Guardar ${validas.size} notas") }
            }
        }
    }
}
