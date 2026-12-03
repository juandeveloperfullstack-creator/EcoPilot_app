package com.example.ecopilot.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ecopilot.network.RetrofitClient
import com.example.ecopilot.network.TiendaItem

// Muestra el catálogo y el inventario de tienda sin alterar el comportamiento de compra del backend.
@Composable
fun TiendaScreen() {
    var articulos by remember { mutableStateOf<List<TiendaItem>>(emptyList()) }
    var cargando by remember { mutableStateOf(true) }
    var errorMensaje by remember { mutableStateOf<String?>(null) }
    var solicitud by remember { mutableIntStateOf(0) }

    LaunchedEffect(solicitud) {
        cargando = true
        errorMensaje = null
        try {
            val response = RetrofitClient.apiService.obtenerItemsTienda()
            if (response.isSuccessful) {
                articulos = response.body().orEmpty()
            } else {
                errorMensaje = "No se pudo cargar la tienda (${response.code()})."
            }
        } catch (e: Exception) {
            errorMensaje = "Sin conexión con el servidor: ${e.message}"
        } finally {
            cargando = false
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(vertical = 16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Tienda EcoPilot",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Explora recompensas y artículos disponibles.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(onClick = { solicitud++ }, enabled = !cargando) {
                    Text("Actualizar")
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
        }

        when {
            cargando -> item {
                CircularProgressIndicator(
                    modifier = Modifier
                        .padding(32.dp)
                        .size(32.dp)
                )
            }

            errorMensaje != null -> item {
                MensajeCatalogo(errorMensaje!!)
            }

            articulos.isEmpty() -> item {
                MensajeCatalogo("Aún no hay artículos registrados en la tienda.")
            }

            else -> items(articulos, key = { it.id }) { articulo ->
                TarjetaArticulo(articulo)
            }
        }
    }
}

@Composable
private fun TarjetaArticulo(articulo: TiendaItem) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "🎁  ${articulo.nombre_item}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            articulo.descripcion_beneficio?.takeIf { it.isNotBlank() }?.let { descripcion ->
                Text(
                    text = descripcion,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "🪙 ${articulo.costo_moneda_virtual} ECO",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.secondary
                )
                Text(
                    text = if (articulo.stock > 0) {
                        "${articulo.stock} disponibles"
                    } else {
                        "Agotado"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
