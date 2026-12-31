package com.tutoria.app.ui

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.tutoria.app.R
import com.tutoria.app.dominio.Correccion

@Composable
fun PantallaConversacion(estado: EstadoUi, modelo: TutorViewModel, alTocarMicrofono: () -> Unit, modifier: Modifier) {
    val vista = LocalView.current
    DisposableEffect(vista) {
        vista.keepScreenOn = true
        onDispose { vista.keepScreenOn = false }
    }
    val lista = rememberLazyListState()
    val ultimo = estado.mensajes.lastOrNull()
    val revisados = estado.mensajes.count { it.revisado }
    LaunchedEffect(estado.mensajes.size, ultimo?.texto, revisados) {
        if (estado.mensajes.isNotEmpty()) lista.scrollToItem(estado.mensajes.lastIndex, Int.MAX_VALUE)
    }

    Column(modifier.fillMaxSize().imePadding()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(estado.preferencias.escenario.titulo, style = MaterialTheme.typography.titleLarge)
            TextButton(modelo::terminarSesion) { Text("Terminar") }
        }
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp),
            state = lista,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(estado.mensajes, key = { it.id }) { Burbuja(it) }
        }
        Controles(estado, modelo, alTocarMicrofono)
    }
}

@Composable
private fun Burbuja(mensaje: Mensaje) {
    val colores = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = if (mensaje.esAlumno) Alignment.End else Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(if (mensaje.esAlumno) "Tú" else "Tutor", style = MaterialTheme.typography.labelMedium)
        val forma = RoundedCornerShape(
            topStart = if (mensaje.esAlumno) 14.dp else 2.dp,
            topEnd = if (mensaje.esAlumno) 2.dp else 14.dp,
            bottomStart = 14.dp,
            bottomEnd = 14.dp
        )
        Box(
            Modifier.widthIn(max = 320.dp)
                .background(if (mensaje.esAlumno) colores.primaryContainer else colores.secondaryContainer, forma)
                .padding(12.dp)
        ) {
            if (mensaje.texto.isEmpty()) {
                LinearProgressIndicator(Modifier.width(60.dp))
            } else {
                Text(
                    mensaje.texto,
                    color = if (mensaje.esAlumno) colores.onPrimaryContainer else colores.onSecondaryContainer
                )
            }
        }
        when {
            mensaje.correccion != null -> TarjetaCorreccion(mensaje.correccion, Modifier.widthIn(max = 320.dp))
            mensaje.esAlumno && mensaje.revisado ->
                Text("✓ Bien dicho", color = colores.primary, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
fun TarjetaCorreccion(correccion: Correccion, modifier: Modifier = Modifier) {
    val colores = MaterialTheme.colorScheme
    Column(
        modifier.background(colores.tertiaryContainer, RoundedCornerShape(14.dp)).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            correccion.original,
            color = colores.onTertiaryContainer,
            style = MaterialTheme.typography.bodyMedium,
            textDecoration = TextDecoration.LineThrough
        )
        Text(correccion.corregido, color = colores.onTertiaryContainer, fontWeight = FontWeight.SemiBold)
        correccion.explicacion?.let {
            Text(it, color = colores.onTertiaryContainer, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun Controles(estado: EstadoUi, modelo: TutorViewModel, alTocarMicrofono: () -> Unit) {
    var texto by rememberSaveable { mutableStateOf("") }
    val puedeHablar = estado.fase in listOf(Fase.LISTO, Fase.ESCUCHANDO, Fase.HABLANDO)
    val puedeEscribir = estado.fase in listOf(Fase.LISTO, Fase.HABLANDO)
    val enviar = {
        if (puedeEscribir && texto.isNotBlank()) {
            modelo.escribir(texto)
            texto = ""
        }
    }
    Column(
        Modifier.fillMaxWidth().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(textoFase(estado.fase), style = MaterialTheme.typography.bodyMedium)
        val halo by animateDpAsState(if (estado.fase == Fase.ESCUCHANDO) (76 + 24 * estado.volumen).dp else 76.dp, label = "halo")
        Box(Modifier.size(100.dp), contentAlignment = Alignment.Center) {
            Box(Modifier.size(halo).background(MaterialTheme.colorScheme.primaryContainer, CircleShape))
            FilledIconButton(alTocarMicrofono, Modifier.size(68.dp), enabled = puedeHablar) {
                Icon(
                    painterResource(R.drawable.ic_microfono),
                    if (estado.fase == Fase.ESCUCHANDO) "Terminar de hablar" else "Hablar",
                    Modifier.size(32.dp)
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                texto,
                { texto = it },
                Modifier.weight(1f),
                placeholder = { Text("O escribe aquí") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { enviar() })
            )
            TextButton(enviar, enabled = puedeEscribir && texto.isNotBlank()) { Text("Enviar") }
        }
    }
}

private fun textoFase(fase: Fase): String = when (fase) {
    Fase.CARGANDO -> "Preparando al tutor. La primera vez tarda más…"
    Fase.LISTO -> "Toca para hablar"
    Fase.ESCUCHANDO -> "Te escucho… toca si ya terminaste"
    Fase.TRANSCRIBIENDO -> "Entendiendo lo que dijiste…"
    Fase.PENSANDO -> "Pensando…"
    Fase.HABLANDO -> "Toca para interrumpir y hablar"
}
