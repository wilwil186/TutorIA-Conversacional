package com.tutoria.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun PantallaResumen(estado: EstadoUi, modelo: TutorViewModel, modifier: Modifier) {
    val resumen = estado.resumen
    LazyColumn(
        modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Text("Tu sesión", style = MaterialTheme.typography.headlineMedium) }
        item { Text(if (resumen.turnos == 1) "Hablaste 1 vez." else "Hablaste ${resumen.turnos} veces.") }
        if (resumen.cargando) {
            item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
            item { Text("Preparando el resumen…") }
        }
        resumen.texto?.let { texto -> item { Text(texto) } }
        if (resumen.errores.isNotEmpty()) {
            item { Text("Lo que corregimos", style = MaterialTheme.typography.titleMedium) }
            items(resumen.errores) { TarjetaCorreccion(it, Modifier.fillMaxWidth()) }
        } else if (!resumen.cargando) {
            item { Text("No encontré errores en esta sesión.") }
        }
        if (resumen.practicar.isNotEmpty()) {
            item { Text("Para practicar más", style = MaterialTheme.typography.titleMedium) }
            items(resumen.practicar) { (categoria, total) ->
                Text("${categoria.etiqueta}: $total ${if (total == 1) "error" else "errores"} hasta ahora")
            }
        }
        item {
            Button(modelo::volverAlInicio, Modifier.fillMaxWidth(), enabled = !resumen.cargando) {
                Text("Practicar otra vez")
            }
        }
    }
}
