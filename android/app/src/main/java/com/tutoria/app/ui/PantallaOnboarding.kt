package com.tutoria.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tutoria.app.dominio.Escenario
import com.tutoria.app.dominio.Idioma
import com.tutoria.app.dominio.Nivel

@Composable
fun PantallaOnboarding(estado: EstadoUi, modelo: TutorViewModel, modifier: Modifier) {
    val elegido = estado.preferencias
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("💬 TutorIA", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text("Habla o escribe: te respondo a tu nivel y te corrijo.")
        Opciones("Quiero practicar", Idioma.entries, elegido.idioma, { it.nombre }) {
            modelo.elegir(elegido.copy(idioma = it))
        }
        Opciones("Mi nivel: ${elegido.nivel.descripcion}", Nivel.entries, elegido.nivel, { it.name }) {
            modelo.elegir(elegido.copy(nivel = it))
        }
        Text("Elige una situación para empezar", style = MaterialTheme.typography.titleMedium)
        Escenario.entries.chunked(2).forEach { fila ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                fila.forEach { BotonEscenario(it, { modelo.empezar(it) }, Modifier.weight(1f)) }
                if (fila.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        Text(
            "Necesita internet. Lo que dices se procesa en OVHcloud (Europa) y en el servicio de voz de tu teléfono.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall
        )
        TextButton(modelo::olvidar) { Text("Borrar lo que el tutor recuerda de mí") }
    }
}

@Composable
private fun BotonEscenario(escenario: Escenario, alTocar: () -> Unit, modifier: Modifier) {
    Surface(
        alTocar,
        modifier,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 72.dp).padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(escenario.icono, fontSize = 28.sp)
            Text(escenario.titulo, style = MaterialTheme.typography.titleSmall)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> Opciones(titulo: String, opciones: List<T>, elegida: T, nombre: (T) -> String, alElegir: (T) -> Unit) {
    Column {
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
