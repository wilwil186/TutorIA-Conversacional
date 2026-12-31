package com.tutoria.app.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.SolidColor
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
            Text(
                "${estado.preferencias.escenario.titulo} ${estado.preferencias.escenario.icono}",
                style = MaterialTheme.typography.titleMedium
            )
            TextButton(modelo::terminarSesion) { Text("Terminar") }
        }
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp),
            state = lista,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(estado.mensajes, key = { it.id }) { Burbuja(it, modelo::repetir) }
        }
        Controles(estado, modelo, alTocarMicrofono)
    }
}

@Composable
private fun Burbuja(mensaje: Mensaje, alRepetir: (String) -> Unit) {
    val colores = MaterialTheme.colorScheme
    val color = if (mensaje.esAlumno) colores.onSecondaryContainer else colores.onPrimary
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = if (mensaje.esAlumno) Alignment.End else Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        val forma = RoundedCornerShape(
            topStart = if (mensaje.esAlumno) 8.dp else 0.dp,
            topEnd = if (mensaje.esAlumno) 0.dp else 8.dp,
            bottomStart = 8.dp,
            bottomEnd = 8.dp
        )
        Row(
            Modifier.widthIn(max = 320.dp)
                .background(if (mensaje.esAlumno) colores.secondaryContainer else colores.primary, forma)
                .clickable(!mensaje.esAlumno && mensaje.texto.isNotEmpty()) { alRepetir(mensaje.texto) }
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (mensaje.texto.isEmpty()) {
                CircularProgressIndicator(Modifier.size(20.dp), color, strokeWidth = 2.dp)
            } else {
                if (!mensaje.esAlumno) {
                    Icon(painterResource(R.drawable.ic_escuchar), "Escuchar otra vez", tint = color)
                }
                Text(mensaje.texto, color = color)
            }
        }
        when {
            mensaje.correccion != null -> TarjetaCorreccion(mensaje.correccion, Modifier.fillMaxWidth())
            mensaje.esAlumno && mensaje.revisado ->
                Text("✓ Bien dicho", color = colores.tertiary, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
fun TarjetaCorreccion(correccion: Correccion, modifier: Modifier = Modifier) {
    val colores = MaterialTheme.colorScheme
    Column(
        modifier.border(1.dp, colores.outline, RoundedCornerShape(8.dp)).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            correccion.original,
            color = colores.error,
            style = MaterialTheme.typography.bodyMedium,
            textDecoration = TextDecoration.LineThrough
        )
        Text(correccion.corregido, color = colores.tertiary, fontWeight = FontWeight.SemiBold)
        correccion.explicacion?.let {
            Text(it, style = MaterialTheme.typography.bodyMedium)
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
    val escuchando = estado.fase == Fase.ESCUCHANDO
    Column(
        Modifier.fillMaxWidth().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            if (estado.esperando) "Límite gratuito: sigo en unos segundos…" else textoFase(estado.fase),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium
        )
        Surface(
            shape = RoundedCornerShape(32.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shadowElevation = 4.dp
        ) {
            Row(Modifier.padding(start = 20.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) {
                    if (texto.isEmpty()) {
                        Text("Habla o escribe…", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    BasicTextField(
                        texto,
                        { texto = it },
                        Modifier.fillMaxWidth(),
                        textStyle = LocalTextStyle.current.copy(color = MaterialTheme.colorScheme.onSurface),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        maxLines = 4,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { enviar() })
                    )
                }
                val escala by animateFloatAsState(if (escuchando) 1f + 0.2f * estado.volumen else 1f, label = "volumen")
                val hayTexto = texto.isNotBlank()
                FilledIconButton(
                    { if (hayTexto) enviar() else alTocarMicrofono() },
                    Modifier.padding(vertical = 8.dp).size(52.dp).scale(escala),
                    enabled = if (hayTexto) puedeEscribir else puedeHablar,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.run { if (escuchando) error else primary },
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    val (icono, nombre) = when {
                        hayTexto -> R.drawable.ic_enviar to "Enviar"
                        escuchando -> R.drawable.ic_detener to "Terminar de hablar"
                        else -> R.drawable.ic_microfono to "Hablar"
                    }
                    Icon(painterResource(icono), nombre)
                }
            }
        }
    }
}

private fun textoFase(fase: Fase): String = when (fase) {
    Fase.CARGANDO -> "Preparando al tutor…"
    Fase.LISTO -> "Toca el micrófono para hablar"
    Fase.ESCUCHANDO -> "Te escucho… toca si ya terminaste"
    Fase.TRANSCRIBIENDO -> "Entendiendo lo que dijiste…"
    Fase.PENSANDO -> "Pensando…"
    Fase.HABLANDO -> "Toca el micrófono para interrumpir"
}
