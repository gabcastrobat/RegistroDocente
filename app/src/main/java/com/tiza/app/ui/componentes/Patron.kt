package com.tiza.app.ui.componentes

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.RectangleShape
import com.tiza.app.ui.theme.BrilliantBlue
import com.tiza.app.ui.theme.OilerNavy
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Fondo navy con garabatos orgánicos (gusanitos, estrellas, burbujas) en azul brillante,
 * inspirado en la paleta. Se dibuja con Canvas: cero imágenes, cero peso.
 */
@Composable
fun FondoPatron(
    modifier: Modifier = Modifier,
    forma: Shape = RectangleShape,
    fondo: Color = OilerNavy,
    tinta: Color = BrilliantBlue,
    semilla: Int = 7,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(modifier.clip(forma).background(fondo)) {
        Canvas(Modifier.matchParentSize()) { garabatos(tinta, semilla) }
        content()
    }
}

private fun DrawScope.garabatos(tinta: Color, semilla: Int) {
    val r = Random(semilla)
    val u = size.minDimension.coerceAtLeast(1f) / 10f
    val cols = 4
    val filas = (size.height / (size.width / cols)).toInt().coerceAtLeast(1) + 1
    val celda = Size(size.width / cols, size.height / filas)

    for (fy in 0 until filas) for (fx in 0 until cols) {
        val c = Offset(
            celda.width * (fx + 0.2f + r.nextFloat() * 0.6f),
            celda.height * (fy + 0.2f + r.nextFloat() * 0.6f),
        )
        when (r.nextInt(5)) {
            0, 1 -> gusanito(c, u * (1.2f + r.nextFloat()), r.nextFloat() * 360f, tinta, u * 0.32f)
            2 -> estrella(c, u * (0.45f + r.nextFloat() * 0.4f), tinta, u * 0.12f, 6 + r.nextInt(4))
            3 -> drawCircle(tinta, u * (0.3f + r.nextFloat() * 0.5f), c)
            else -> burbuja(c, u * (0.7f + r.nextFloat() * 0.6f), r.nextFloat() * 360f, tinta)
        }
        // puntitos sueltos
        drawCircle(tinta, u * 0.12f, Offset(c.x + u * 1.6f, c.y - u * 1.1f))
    }
}

private fun DrawScope.gusanito(c: Offset, largo: Float, angulo: Float, tinta: Color, grosor: Float) {
    rotate(angulo, c) {
        val p = Path()
        val pasos = 24
        for (i in 0..pasos) {
            val t = i / pasos.toFloat()
            val x = c.x - largo + t * largo * 2
            val y = c.y + sin(t * PI * 2.2).toFloat() * largo * 0.28f
            if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
        }
        drawPath(p, tinta, style = Stroke(grosor, cap = StrokeCap.Round))
    }
}

private fun DrawScope.estrella(c: Offset, radio: Float, tinta: Color, grosor: Float, puntas: Int) {
    repeat(puntas) {
        val a = it * 2 * PI / puntas
        drawLine(
            tinta, c, Offset(c.x + cos(a).toFloat() * radio, c.y + sin(a).toFloat() * radio),
            strokeWidth = grosor, cap = StrokeCap.Round,
        )
    }
}

private fun DrawScope.burbuja(c: Offset, radio: Float, angulo: Float, tinta: Color) {
    rotate(angulo, c) {
        val p = Path().apply {
            moveTo(c.x - radio, c.y)
            cubicTo(c.x - radio, c.y - radio * 1.1f, c.x + radio * 0.6f, c.y - radio, c.x + radio, c.y - radio * 0.2f)
            cubicTo(c.x + radio * 1.3f, c.y + radio * 0.6f, c.x + radio * 0.2f, c.y + radio, c.x - radio * 0.3f, c.y + radio * 0.8f)
            cubicTo(c.x - radio * 0.9f, c.y + radio * 0.6f, c.x - radio, c.y + radio * 0.3f, c.x - radio, c.y)
            close()
        }
        drawPath(p, tinta)
    }
}
