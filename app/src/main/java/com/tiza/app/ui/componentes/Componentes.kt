package com.tiza.app.ui.componentes

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tiza.app.data.Escala
import com.tiza.app.ui.theme.Fredoka
import com.tiza.app.ui.theme.Mango
import com.tiza.app.ui.theme.OceanWater
import com.tiza.app.ui.theme.SunsetOrange
import com.tiza.app.ui.theme.colorNota
import com.tiza.app.ui.theme.colorSobreNota
import com.tiza.app.ui.theme.fmt
import kotlin.math.roundToInt

/** Logo: "Ti" naranja + "za" ocean, como el lettering de la paleta. */
@Composable
fun Logo(tamano: TextUnit = 56.sp, modifier: Modifier = Modifier) {
    Text(
        buildAnnotatedString {
            withStyle(SpanStyle(color = SunsetOrange)) { append("Ti") }
            withStyle(SpanStyle(color = Mango)) { append("z") }
            withStyle(SpanStyle(color = OceanWater)) { append("a") }
        },
        fontFamily = Fredoka, fontWeight = FontWeight.Bold, fontSize = tamano, modifier = modifier,
    )
}

/** Píldora con el valor de la nota, coloreada según aprueba / raspando / bien. */
@Composable
fun PildoraNota(valor: Double?, modifier: Modifier = Modifier, grande: Boolean = false) {
    Box(
        modifier
            .clip(RoundedCornerShape(50))
            .background(colorNota(valor))
            .padding(horizontal = if (grande) 16.dp else 12.dp, vertical = if (grande) 6.dp else 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            valor?.fmt() ?: "—",
            color = colorSobreNota(valor), fontFamily = Fredoka, fontWeight = FontWeight.Bold,
            fontSize = if (grande) 20.sp else 15.sp,
        )
    }
}

/** Círculo con iniciales y color estable por nombre. */
@Composable
fun Avatar(nombre: String, tamano: Dp = 44.dp) {
    val colores = listOf(OceanWater, Color(0xFFFDE6DB), Color(0xFFFDEFD9), Color(0xFFD6DCF3))
    val fondo = colores[(nombre.hashCode() and 0x7fffffff) % colores.size]
    val ini = nombre.trim().split(Regex("\\s+")).take(2).mapNotNull { it.firstOrNull()?.uppercaseChar() }.joinToString("")
    Box(Modifier.size(tamano).clip(CircleShape).background(fondo), contentAlignment = Alignment.Center) {
        Text(ini, color = Color(0xFF19244E), fontFamily = Fredoka, fontWeight = FontWeight.Bold, fontSize = (tamano.value * 0.38f).sp)
    }
}

/** Anillo de promedio: se llena de 1.0 a 5.0. */
@Composable
fun AnilloPromedio(valor: Double?, tamano: Dp = 120.dp, colorPista: Color = Color.White.copy(alpha = 0.15f)) {
    val progreso by animateFloatAsState(
        targetValue = valor?.let { ((it - Escala.MIN) / (Escala.MAX - Escala.MIN)).toFloat() } ?: 0f,
        animationSpec = tween(700), label = "anillo",
    )
    val color = colorNota(valor)
    Box(Modifier.size(tamano), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(tamano)) {
            val g = size.minDimension * 0.11f
            val s = Size(size.width - g, size.height - g)
            val o = Offset(g / 2, g / 2)
            drawArc(colorPista, 135f, 270f, false, o, s, style = Stroke(g, cap = StrokeCap.Round))
            drawArc(color, 135f, 270f * progreso, false, o, s, style = Stroke(g, cap = StrokeCap.Round))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(valor?.fmt() ?: "—", fontFamily = Fredoka, fontWeight = FontWeight.Bold,
                fontSize = (tamano.value * 0.28f).sp, color = Color.White)
            Text("promedio", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.7f))
        }
    }
}

/** Selector de nota 1.0–5.0: grande, con −/+ de a 0.1 y atajos enteros. Pensado para el pulgar. */
@Composable
fun SelectorNota(valor: Double, onCambio: (Double) -> Unit) {
    fun ajustar(v: Double) = onCambio(((v * 10).roundToInt() / 10.0).coerceIn(Escala.MIN, Escala.MAX))
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
            FilledIconButton(onClick = { ajustar(valor - 0.1) }, colors = IconButtonDefaults.filledIconButtonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, "Bajar 0.1", tint = MaterialTheme.colorScheme.onSurface)
            }
            Spacer(Modifier.width(16.dp))
            Text(valor.fmt(), fontFamily = Fredoka, fontWeight = FontWeight.Bold, fontSize = 56.sp, color = colorNota(valor))
            Spacer(Modifier.width(16.dp))
            FilledIconButton(onClick = { ajustar(valor + 0.1) }, colors = IconButtonDefaults.filledIconButtonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, "Subir 0.1", tint = MaterialTheme.colorScheme.onSurface)
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(1.0, 2.0, 3.0, 4.0, 5.0).forEach { v ->
                FilterChip(
                    selected = valor == v, onClick = { ajustar(v) },
                    label = { Text(v.toInt().toString(), fontFamily = Fredoka, fontWeight = FontWeight.Bold) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = colorNota(v), selectedLabelColor = colorSobreNota(v)),
                )
            }
        }
    }
}

/** Selector de periodo P1–P4: segmentado, ocupa el ancho sin partirse. */
@Composable
fun SelectorPeriodo(periodo: Int, onCambio: (Int) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().padding(end = 16.dp), verticalAlignment = Alignment.CenterVertically) {
    Text("Periodo", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Spacer(Modifier.width(12.dp))
    SingleChoiceSegmentedButtonRow(Modifier.weight(1f)) {
        (1..4).forEach { p ->
            SegmentedButton(
                selected = p == periodo, onClick = { onCambio(p) },
                shape = SegmentedButtonDefaults.itemShape(p - 1, 4),
                icon = {},
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = MaterialTheme.colorScheme.primary,
                    activeContentColor = MaterialTheme.colorScheme.onPrimary,
                    inactiveContainerColor = MaterialTheme.colorScheme.surface,
                ),
                label = { Text("$p", maxLines = 1) },
            )
        }
    }
    }
}

/** Estado vacío con ilustración de garabato y una acción clara. */
@Composable
fun Vacio(titulo: String, texto: String, modifier: Modifier = Modifier, accion: (@Composable () -> Unit)? = null) {
    Column(modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        FondoPatron(Modifier.size(96.dp), forma = CircleShape, semilla = titulo.length) {}
        Spacer(Modifier.height(16.dp))
        Text(titulo, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Spacer(Modifier.height(4.dp))
        Text(texto, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        if (accion != null) { Spacer(Modifier.height(16.dp)); accion() }
    }
}

val IconoAgregar = Icons.Rounded.Add

// El set "core" de íconos no trae cámara ni galería: se dibujan aquí (trazos de Material, Apache 2.0).
val IconoCamara: ImageVector = icono(
    "IconoCamara",
    "M12 12m-3.2 0a3.2 3.2 0 1 1 6.4 0a3.2 3.2 0 1 1 -6.4 0" +
        "M9 2L7.17 4H4c-1.1 0-2 .9-2 2v12c0 1.1.9 2 2 2h16c1.1 0 2-.9 2-2V6c0-1.1-.9-2-2-2h-3.17L15 2H9zm3 15c-2.76 0-5-2.24-5-5s2.24-5 5-5 5 2.24 5 5-2.24 5-5 5z",
)
val IconoGaleria: ImageVector = icono(
    "IconoGaleria",
    "M21 19V5c0-1.1-.9-2-2-2H5c-1.1 0-2 .9-2 2v14c0 1.1.9 2 2 2h14c1.1 0 2-.9 2-2zM8.5 13.5l2.5 3.01L14.5 12l4.5 6H5l3.5-4.5z",
)

private fun icono(nombre: String, trazo: String) = ImageVector.Builder(nombre, 24.dp, 24.dp, 24f, 24f)
    .addPath(PathParser().parsePathString(trazo).toNodes(), fill = SolidColor(Color.Black))
    .build()
