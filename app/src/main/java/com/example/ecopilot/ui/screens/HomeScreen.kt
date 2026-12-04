package com.example.ecopilot.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ecopilot.data.SessionManager
import com.example.ecopilot.ui.components.EcoPageHeader
import com.example.ecopilot.ui.theme.EcoBackgroundGradient
import com.example.ecopilot.ui.theme.EcoGreenLight
import com.example.ecopilot.ui.theme.EcoMuted
import com.example.ecopilot.ui.theme.EcoText
import kotlinx.coroutines.launch
import com.example.ecopilot.network.RetrofitClient

/**
 * **EcoPilotHomeScreen**: Pantalla principal de la aplicación.
 *
 * **Palabras clave / Conceptos clave:**
 * - `LazyColumn`: Lista de desplazamiento vertical optimizada (similar a RecyclerView) que solo renderiza los elementos visibles.
 * - `Card`: Contenedor visual de elevación y bordes redondeados para agrupar información.
 * - `Stateful Composable`: Componente que mantiene y reacciona al estado (`seccionActual`).
 * - `OutlinedButton`: Botón secundario con borde, utilizado para el cierre de sesión.
 *
 * @param modifier Modificador de diseño pasado desde el contenedor padre (Scaffold).
 * @param onCerrarSesion Callback para limpiar la sesión y regresar al login.
 * @param onNavegarPuntos Abre el mapa de puntos de recolección.
 * @param onNavegarTienda Abre el catálogo de recompensas.
 * @param onNavegarManualidades Abre los recursos para reutilizar materiales.
 * @param onNavegarNoticias Abre las noticias ambientales.
 */
@Composable
fun EcoPilotHomeScreen(
    modifier: Modifier = Modifier,
    onCerrarSesion: () -> Unit,
    onNavegarPuntos: () -> Unit,
    onNavegarTienda: () -> Unit,
    onNavegarManualidades: () -> Unit,
    onNavegarNoticias: () -> Unit
) {
    val context = LocalContext.current
    val sessionManager = remember { SessionManager(context) }
    val nombreUsuario = remember { sessionManager.obtenerNombre() }
    val puntosUsuario = remember { sessionManager.obtenerPuntos() }
    val scope = rememberCoroutineScope()
    var cerrandoSesion by remember { mutableStateOf(false) }

    var seccionActual by remember { mutableStateOf("¡Listo para reciclar hoy!") }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(EcoBackgroundGradient)
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            EcoPageHeader(
                eyebrow = "TU ESPACIO",
                title = "Hola, $nombreUsuario 👋",
                description = "Cada acción suma. Aprende, comparte y contribuye a un planeta más sostenible."
            )
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("🌱", style = MaterialTheme.typography.headlineMedium)
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "TU PROGRESO ECOLÓGICO",
                                style = MaterialTheme.typography.labelSmall,
                                color = EcoGreenLight,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "$puntosUsuario ECOs",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text(
                        text = seccionActual,
                        style = MaterialTheme.typography.bodyMedium,
                        color = EcoMuted
                    )
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Explorar EcoPilot",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                AccionInicio(
                    emoji = "📍",
                    titulo = "Puntos de recolección",
                    descripcion = "Encuentra lugares para reciclar cerca de ti.",
                    onClick = onNavegarPuntos
                )
                AccionInicio(
                    emoji = "🎁",
                    titulo = "Tienda de recompensas",
                    descripcion = "Descubre cómo usar tus puntos Eco.",
                    onClick = onNavegarTienda
                )
                AccionInicio(
                    emoji = "♻️",
                    titulo = "Ideas para reutilizar",
                    descripcion = "Explora manualidades y recursos ecológicos.",
                    onClick = onNavegarManualidades
                )
                AccionInicio(
                    emoji = "📰",
                    titulo = "Noticias ambientales",
                    descripcion = "Conoce novedades de la comunidad.",
                    onClick = onNavegarNoticias
                )
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Tu cuenta",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                OutlinedButton(
                    onClick = {
                        cerrandoSesion = true
                        scope.launch {
                            try {
                                val token = sessionManager.obtenerToken()
                                if (token.isNotEmpty()) {
                                    RetrofitClient.apiService.logout("Bearer $token")
                                }
                            } catch (e: Exception) {
                                // si el servidor no responde o no hay red, se cierra la sesion localmente
                            } finally {
                                cerrandoSesion = false
                                onCerrarSesion()
                            }
                        }
                    },
                    enabled  = !cerrandoSesion,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    if (cerrandoSesion) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = MaterialTheme.colorScheme.error,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(text = "Cerrar sesión", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
private fun AccionInicio(
    emoji: String,
    titulo: String,
    descripcion: String,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(emoji, style = MaterialTheme.typography.headlineSmall)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = titulo,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = EcoText
                )
                Text(
                    text = descripcion,
                    style = MaterialTheme.typography.bodySmall,
                    color = EcoMuted
                )
            }
            Text(
                text = "›",
                style = MaterialTheme.typography.headlineSmall,
                color = EcoGreenLight
            )
        }
    }
}

/**
 * Componente reutilizable para los botones de las diferentes secciones del menú.
 *
 * @param titulo Texto del botón.
 * @param onClick Acción ejecutada al hacer clic.
 */
@Composable
fun BotonMenuSeccion(titulo: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
    ) {
        Text(
            text = titulo,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onPrimary
        )
    }
}