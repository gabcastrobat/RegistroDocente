package com.tiza.app.ui.pantallas

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import com.tiza.app.ui.theme.Fredoka
import com.tiza.app.ui.theme.OilerNavy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tiza.app.ui.TizaViewModel
import com.tiza.app.ui.componentes.FondoPatron
import com.tiza.app.ui.componentes.Logo
import com.tiza.app.ui.theme.BrilliantBlue
import com.tiza.app.ui.theme.OceanWater
import com.tiza.app.ui.theme.SunsetOrange

@Composable
fun PantallaAcceso(vm: TizaViewModel) {
    var registro by rememberSaveable { mutableStateOf(false) }
    var nombre by rememberSaveable { mutableStateOf("") }
    var correo by rememberSaveable { mutableStateOf("") }
    var pin by rememberSaveable { mutableStateOf("") }

    val correoOk = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$").matches(correo.trim())
    val pinOk = pin.length in 4..6
    val listo = correoOk && pinOk && (!registro || nombre.isNotBlank())

    FondoPatron(Modifier.fillMaxSize(), tinta = BrilliantBlue.copy(alpha = 0.45f), semilla = 3) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()
                .verticalScroll(rememberScrollState()).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Spacer(Modifier.height(40.dp))
            Logo(tamano = 88.sp)
            Text("Tus notas, tu horario, tu día.", color = OceanWater, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(32.dp))

            if (!vm.neonConfigurado) TarjetaConexion(vm) else {
            Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(if (registro) "Crear cuenta" else "Hola, profe 👋", style = MaterialTheme.typography.headlineSmall)

                    AnimatedVisibility(registro) {
                        OutlinedTextField(
                            nombre, { nombre = it }, label = { Text("Nombre completo") }, singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        )
                    }
                    OutlinedTextField(
                        correo, { correo = it }, label = { Text("Correo") }, singleLine = true,
                        isError = correo.isNotEmpty() && !correoOk,
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                    )
                    OutlinedTextField(
                        pin, { if (it.length <= 6 && it.all(Char::isDigit)) pin = it },
                        label = { Text("PIN (4 a 6 números)") }, singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
                    )
                    Button(
                        onClick = { if (registro) vm.registrar(nombre, correo, pin) else vm.entrar(correo, pin) },
                        enabled = listo && !vm.cargando,
                        modifier = Modifier.fillMaxWidth().height(54.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SunsetOrange, contentColor = Color.White),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (vm.cargando) CircularProgressIndicator(Modifier.height(22.dp), color = Color.White, strokeWidth = 2.dp)
                            else Text(if (registro) "Crear cuenta" else "Entrar", fontSize = 17.sp)
                        }
                    }
                    TextButton(onClick = { registro = !registro }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                        Text(if (registro) "Ya tengo cuenta" else "Soy nuevo, crear cuenta")
                    }
                    TextButton(onClick = vm::olvidarConexion, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                        Text("Cambiar base de datos", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            }
            Spacer(Modifier.height(40.dp))
        }
    }
}

/** Primer uso: pegar la cadena de conexión de Neon desde el celular. La app crea las tablas sola. */
@Composable
private fun TarjetaConexion(vm: TizaViewModel) {
    var url by rememberSaveable { mutableStateOf("") }
    Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Conecta tu base de datos", style = MaterialTheme.typography.headlineSmall)
            Paso(1, "Entra a neon.tech desde el navegador y crea un proyecto gratis.")
            Paso(2, "Toca Connect y copia la cadena que empieza por postgresql://")
            Paso(3, "Pégala aquí. Las tablas se crean solas.")
            OutlinedTextField(
                url, { url = it.trim() }, label = { Text("Cadena de conexión") },
                placeholder = { Text("postgresql://usuario:clave@ep-...neon.tech/neondb?sslmode=require") },
                modifier = Modifier.fillMaxWidth(), minLines = 3,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            )
            Button(
                onClick = { vm.conectar(url) },
                enabled = url.startsWith("postgres") && !vm.cargando,
                modifier = Modifier.fillMaxWidth().height(54.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SunsetOrange, contentColor = Color.White),
            ) {
                if (vm.cargando) CircularProgressIndicator(Modifier.height(22.dp), color = Color.White, strokeWidth = 2.dp)
                else Text("Conectar", fontSize = 17.sp)
            }
            Text(
                "Los demás docentes del colegio deben pegar esta misma cadena para compartir el calendario.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun Paso(n: Int, texto: String) {
    androidx.compose.foundation.layout.Row(verticalAlignment = Alignment.Top) {
        Box(
            Modifier.size(26.dp).clip(CircleShape).background(OceanWater),
            contentAlignment = Alignment.Center,
        ) { Text("$n", fontFamily = Fredoka, fontWeight = FontWeight.Bold, color = OilerNavy) }
        Spacer(Modifier.width(10.dp))
        Text(texto, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 2.dp))
    }
}
