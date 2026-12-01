package com.duoc.app.ui.common

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

object EstadoServidorTags {
    const val CARGANDO = "servidor_cargando"
    const val ERROR = "servidor_error"
    const val REINTENTAR = "servidor_reintentar"
}

/** Barra que indica que la app está esperando respuesta del servidor. */
@Composable
fun CargandoServidor(modifier: Modifier = Modifier) {
    LinearProgressIndicator(
        modifier = modifier
            .fillMaxWidth()
            .testTag(EstadoServidorTags.CARGANDO)
    )
}

/** Tarjeta con el error del servidor y un botón para volver a consultar. */
@Composable
fun ErrorServidor(
    mensaje: String,
    onReintentar: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp)
            .testTag(EstadoServidorTags.ERROR),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer
        )
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                text = mensaje,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
            TextButton(
                onClick = onReintentar,
                modifier = Modifier.testTag(EstadoServidorTags.REINTENTAR)
            ) {
                Text("Reintentar")
            }
        }
    }
}
