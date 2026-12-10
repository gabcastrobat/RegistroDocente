package com.tiza.app.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.tiza.app.ui.pantallas.PantallaAcceso
import com.tiza.app.ui.pantallas.PantallaAjustes
import com.tiza.app.ui.pantallas.PantallaCalificar
import com.tiza.app.ui.pantallas.PantallaCurso
import com.tiza.app.ui.pantallas.PantallaCursos
import com.tiza.app.ui.pantallas.PantallaEstudiante
import com.tiza.app.ui.pantallas.PantallaHorario
import com.tiza.app.ui.pantallas.PantallaHoy
import com.tiza.app.ui.theme.OilerNavy

private data class Pestana(val pantalla: Pantalla, val nombre: String, val icono: ImageVector)

private val pestanas = listOf(
    Pestana(Pantalla.Hoy, "Hoy", Icons.Rounded.Home),
    Pestana(Pantalla.Cursos, "Cursos", Icons.AutoMirrored.Rounded.List),
    Pestana(Pantalla.Horario, "Horario", Icons.Rounded.DateRange),
)

@Composable
fun TizaApp(vm: TizaViewModel) {
    val snack = remember { SnackbarHostState() }
    LaunchedEffect(vm.mensaje) {
        vm.mensaje?.let { snack.showSnackbar(it); vm.mensaje = null }
    }

    if (vm.docente == null) {
        Box(Modifier.fillMaxSize()) {
            PantallaAcceso(vm)
            SnackbarHost(snack, Modifier.align(Alignment.BottomCenter).navigationBarsPadding())
        }
        return
    }

    // Pide permiso de notificaciones una vez que hay sesión (Android 13+).
    val pedir = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    LaunchedEffect(vm.docente?.id) {
        if (Build.VERSION.SDK_INT >= 33) pedir.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    BackHandler(enabled = vm.pila.size > 1) { vm.atras() }
    val actual = vm.actual
    val esRaiz = pestanas.any { it.pantalla == actual }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        snackbarHost = { SnackbarHost(snack) },
        bottomBar = {
            if (esRaiz) NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                pestanas.forEach { p ->
                    NavigationBarItem(
                        selected = actual == p.pantalla,
                        onClick = { vm.pestana(p.pantalla) },
                        icon = { Icon(p.icono, null) },
                        label = { Text(p.nombre) },
                        colors = NavigationBarItemDefaults.colors(
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedIconColor = OilerNavy,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                        ),
                    )
                }
            }
        },
    ) { pad ->
        Box(
            Modifier.padding(pad).fillMaxSize().background(MaterialTheme.colorScheme.background)
                .then(if (esRaiz) Modifier else Modifier.navigationBarsPadding()),
        ) {
            AnimatedContent(actual, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "pantalla") { p ->
                when (p) {
                    Pantalla.Hoy -> PantallaHoy(vm)
                    Pantalla.Cursos -> PantallaCursos(vm)
                    Pantalla.Horario -> PantallaHorario(vm)
                    Pantalla.Ajustes -> PantallaAjustes(vm)
                    is Pantalla.DetalleCurso -> PantallaCurso(vm, p.cursoId)
                    is Pantalla.DetalleEstudiante -> PantallaEstudiante(vm, p.estudianteId, p.cursoId)
                    is Pantalla.Calificar -> PantallaCalificar(vm, p.cursoId)
                }
            }
        }
    }
}
