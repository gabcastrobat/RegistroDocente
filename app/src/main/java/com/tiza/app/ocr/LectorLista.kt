package com.tiza.app.ocr

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import com.google.mlkit.common.MlKitException
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.tiza.app.dominio.ListaNombres
import com.tiza.app.dominio.Renglon
import com.tiza.app.dominio.ResultadoLista
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.File
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** Lee una foto de una lista de nombres con el lector de texto de Google (en el celular, sin internet). */
object LectorLista {

    /** Archivo donde la cámara deja la foto. Se reutiliza: no se acumulan fotos de menores en el teléfono. */
    fun destinoFoto(ctx: Context): Uri {
        val f = File(ctx.cacheDir, "fotos").apply { mkdirs() }.resolve("lista.jpg")
        return FileProvider.getUriForFile(ctx, "${ctx.packageName}.fotos", f)
    }

    fun borrarFoto(ctx: Context) {
        File(ctx.cacheDir, "fotos/lista.jpg").delete()
    }

    suspend fun leer(ctx: Context, foto: Uri, existentes: Collection<String>): ResultadoLista {
        val imagen = try {
            InputImage.fromFilePath(ctx, foto)   // respeta la rotación de la foto (EXIF)
        } catch (e: Exception) {
            throw IllegalStateException("No se pudo abrir la foto")
        }
        val renglones = try {
            reconocer(imagen)
        } catch (e: MlKitException) {
            throw IllegalStateException(
                if (e.errorCode == MlKitException.UNAVAILABLE) "El lector de texto se está descargando. Intenta de nuevo en un minuto (necesita internet la primera vez)."
                else "No se pudo leer la foto"
            )
        }
        return ListaNombres.limpiar(ListaNombres.filas(renglones), existentes)
    }

    private suspend fun reconocer(imagen: InputImage): List<Renglon> = suspendCancellableCoroutine { c ->
        val lector = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        c.invokeOnCancellation { lector.close() }
        lector.process(imagen)
            .addOnSuccessListener { texto ->
                val renglones = texto.textBlocks.flatMap { it.lines }.mapNotNull { l ->
                    l.boundingBox?.let { b -> Renglon(l.text, b.left, b.top, b.bottom) }
                }
                c.resume(renglones)
            }
            .addOnFailureListener { c.resumeWithException(it) }
            .addOnCompleteListener { lector.close() }
    }
}
