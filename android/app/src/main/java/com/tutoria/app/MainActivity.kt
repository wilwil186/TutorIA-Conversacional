package com.tutoria.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tutoria.app.ui.Pantalla
import com.tutoria.app.ui.PantallaConversacion
import com.tutoria.app.ui.PantallaOnboarding
import com.tutoria.app.ui.PantallaResumen
import com.tutoria.app.ui.TemaTutorIA
import com.tutoria.app.ui.TutorViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { TemaTutorIA { Aplicacion() } }
    }
}

@Composable
private fun Aplicacion(modelo: TutorViewModel = viewModel()) {
    val estado by modelo.estado.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val avisos = remember { SnackbarHostState() }
    val permiso = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { concedido ->
        if (concedido) {
            modelo.tocarMicrofono()
        } else {
            modelo.avisar("Sin permiso de micrófono solo puedes escribir. Actívalo en los ajustes del teléfono.")
        }
    }
    LaunchedEffect(estado.aviso) {
        estado.aviso?.let {
            avisos.showSnackbar(it)
            modelo.avisoVisto()
        }
    }
    BackHandler(estado.pantalla == Pantalla.CONVERSACION) { modelo.terminarSesion() }
    BackHandler(estado.pantalla == Pantalla.RESUMEN) { if (!estado.resumen.cargando) modelo.volverAlInicio() }

    Scaffold(snackbarHost = { SnackbarHost(avisos) }) { margenes ->
        val modifier = Modifier.padding(margenes)
        when (estado.pantalla) {
            Pantalla.ONBOARDING -> PantallaOnboarding(estado, modelo, modelo::empezar, modifier)
            Pantalla.CONVERSACION -> PantallaConversacion(
                estado,
                modelo,
                {
                    val concedido = context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) ==
                        PackageManager.PERMISSION_GRANTED
                    if (concedido) modelo.tocarMicrofono() else permiso.launch(Manifest.permission.RECORD_AUDIO)
                },
                modifier
            )
            Pantalla.RESUMEN -> PantallaResumen(estado, modelo, modifier)
        }
    }
}
