package com.tutoria.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.tutoria.app.dominio.Escenario
import com.tutoria.app.dominio.Idioma
import com.tutoria.app.dominio.Nivel
import com.tutoria.app.modelos.Catalogo
import com.tutoria.app.modelos.EstadoModelos

@Composable
fun PantallaOnboarding(estado: EstadoUi, modelo: TutorViewModel, alEmpezar: () -> Unit, modifier: Modifier) {
    val elegido = estado.preferencias
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Text("TutorIA", style = MaterialTheme.typography.headlineLarge)
        Opciones("¿Qué idioma quieres practicar?", Idioma.entries, elegido.idioma, { it.nombre }) {
            modelo.elegir(elegido.copy(idioma = it))
        }
        Column {
            Opciones("¿Cuál es tu nivel?", Nivel.entries, elegido.nivel, { it.name }) {
                modelo.elegir(elegido.copy(nivel = it))
            }
            Text(elegido.nivel.descripcion, style = MaterialTheme.typography.bodyMedium)
        }
        Opciones("¿Qué situación?", Escenario.entries, elegido.escenario, { it.titulo }) {
            modelo.elegir(elegido.copy(escenario = it))
        }
        if (estado.modelosListos) {
            Button(alEmpezar, Modifier.fillMaxWidth()) { Text("Empezar a hablar") }
            TextButton(modelo::olvidar) { Text("Borrar lo que el tutor recuerda de mí") }
        } else {
            Descarga(estado, modelo)
        }
    }
}

@Composable
private fun Descarga(estado: EstadoUi, modelo: TutorViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        when (val descarga = estado.descarga) {
            is EstadoModelos.Descargando -> {
                val fraccion = (descarga.bytes.toFloat() / descarga.total).coerceIn(0f, 1f)
                LinearProgressIndicator({ fraccion }, Modifier.fillMaxWidth())
                Text(
                    "%.2f de %.2f GB".format(descarga.bytes / 1e9, descarga.total / 1e9) +
                        if (descarga.esperandoRed) " · esperando la red" else ""
                )
                Text("Puedes salir de la app: la descarga sigue sola.", style = MaterialTheme.typography.bodySmall)
                TextButton(modelo::cancelarDescarga) { Text("Cancelar") }
            }
            EstadoModelos.Verificando -> {
                LinearProgressIndicator(Modifier.fillMaxWidth())
                Text("Comprobando los archivos…")
            }
            else -> {
                Text(
                    "Para funcionar sin internet, el tutor se descarga una sola vez: %.1f GB."
                        .format(Catalogo.bytesTotales / 1e9)
                )
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Usar también datos móviles")
                    Switch(estado.datosMoviles, modelo::permitirDatos)
                }
                Button(modelo::descargar, Modifier.fillMaxWidth()) { Text("Descargar tutor") }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> Opciones(titulo: String, opciones: List<T>, elegida: T, nombre: (T) -> String, alElegir: (T) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(titulo, style = MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            opciones.forEach { opcion ->
                FilterChip(
                    opcion == elegida,
                    { alElegir(opcion) },
                    { Text(nombre(opcion)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                    )
                )
            }
        }
    }
}
