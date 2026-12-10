package com.tiza.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.tiza.app.avisos.Avisos
import com.tiza.app.ui.TizaApp
import com.tiza.app.ui.TizaViewModel
import com.tiza.app.ui.theme.TizaTheme

class MainActivity : ComponentActivity() {
    private val vm: TizaViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Avisos.crearCanal(this)
        setContent { TizaTheme { TizaApp(vm) } }
    }
}
