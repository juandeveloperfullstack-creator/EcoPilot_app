package com.example.ecopilot.ui.layouts

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ecopilot.ui.screens.EcoPilotHomeScreen
import com.example.ecopilot.ui.screens.ManualidadesScreen
import com.example.ecopilot.ui.screens.MiPerfilScreen
import com.example.ecopilot.ui.screens.NoticiasScreen
import com.example.ecopilot.ui.screens.PuntosRecoleccionScreen
import com.example.ecopilot.ui.screens.QuienesSomosScreen
import com.example.ecopilot.ui.screens.TiendaScreen
import com.example.ecopilot.ui.theme.EcoBackgroundGradient
import com.example.ecopilot.ui.theme.EcoSurface

enum class SeccionApp(val titulo: String, val emoji: String) {
    INICIO("Inicio", "🏠"),
    PUNTOS("Puntos", "📍"),
    TIENDA("Tienda", "🎁"),
    MANUALIDADES("Ideas", "♻️"),
    NOTICIAS("Noticias", "📰"),
    PERFIL("Mi perfil", "👤"),
    // Esta sección se abre desde el menú "Más", sin ocupar un espacio inferior.
    NOSOTROS("Nosotros", "🌿"),
    MAS("Más", "☰")
}

/** Mantiene la navegación principal y presenta la sección seleccionada. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainLayout(
    onCerrarSesion: () -> Unit
) {
    var seccionSeleccionada by remember { mutableStateOf(SeccionApp.INICIO) }
    var mostrarMenuMas by remember { mutableStateOf(false) }
    var mostrarChatTiti by remember { mutableStateOf(false) }

    if (mostrarMenuMas) {
        ModalBottomSheet(
            onDismissRequest = { mostrarMenuMas = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Más opciones",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(4.dp))

                NavigationDrawerItem(
                    icon = { Text("👤", fontSize = 18.sp) },
                    label = { Text("Mi perfil") },
                    selected = false,
                    onClick = {
                        mostrarMenuMas = false
                        seccionSeleccionada = SeccionApp.PERFIL
                    }
                )
                NavigationDrawerItem(
                    icon = { Text("📰", fontSize = 18.sp) },
                    label = { Text("Noticias") },
                    selected = false,
                    onClick = {
                        mostrarMenuMas = false
                        seccionSeleccionada = SeccionApp.NOTICIAS
                    }
                )
                NavigationDrawerItem(
                    icon = { Text("🌿", fontSize = 18.sp) },
                    label = { Text("¿Quiénes somos?") },
                    selected = false,
                    onClick = {
                        mostrarMenuMas = false
                        // Selecciona la pantalla de presentación al cerrar el menú.
                        seccionSeleccionada = SeccionApp.NOSOTROS
                    }
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                NavigationDrawerItem(
                    icon = { Text("🚪", fontSize = 18.sp) },
                    label = { Text("Cerrar Sesión", color = MaterialTheme.colorScheme.error) },
                    selected = false,
                    onClick = {
                        mostrarMenuMas = false
                        onCerrarSesion()
                    }
                )
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (mostrarChatTiti) {
        AlertDialog(
            onDismissRequest = { mostrarChatTiti = false },
            title = { Text("Chat con Tití 🐒", fontWeight = FontWeight.Bold) },
            text = { Text("¡Hola! Soy Tití, tu asistente de EcoPilot. Pronto conectaremos mis respuestas con tu API.") },
            confirmButton = {
                TextButton(onClick = { mostrarChatTiti = false }) {
                    Text("Cerrar")
                }
            }
        )
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(EcoBackgroundGradient),
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        bottomBar = {
            NavigationBar(
                containerColor = EcoSurface,
                tonalElevation = 8.dp
            ) {
                // Las vistas secundarias se abren desde "Más" para conservar cinco espacios inferiores.
                SeccionApp.entries
                    .filter {
                        it != SeccionApp.NOTICIAS &&
                            it != SeccionApp.PERFIL &&
                            it != SeccionApp.NOSOTROS
                    }
                    .forEach { seccion ->
                        val seccionSecundaria = seccionSeleccionada == SeccionApp.NOTICIAS ||
                            seccionSeleccionada == SeccionApp.PERFIL ||
                            seccionSeleccionada == SeccionApp.NOSOTROS
                        val seleccionado = if (seccion == SeccionApp.MAS) {
                            seccionSecundaria
                        } else {
                            seccionSeleccionada == seccion
                        }
                        NavigationBarItem(
                            selected = seleccionado,
                            onClick = {
                                if (seccion == SeccionApp.MAS) {
                                    mostrarMenuMas = true
                                } else {
                                    seccionSeleccionada = seccion
                                }
                            },
                            icon = {
                                Text(
                                    text = seccion.emoji,
                                    fontSize = 18.sp
                                )
                            },
                            label = {
                                Text(
                                    text = seccion.titulo,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer
                            )
                        )
                    }
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { mostrarChatTiti = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Text(
                    text = "🐒",
                    fontSize = 22.sp
                )
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            when (seccionSeleccionada) {
                SeccionApp.INICIO -> EcoPilotHomeScreen(
                    onCerrarSesion = onCerrarSesion,
                    onNavegarPuntos = { seccionSeleccionada = SeccionApp.PUNTOS },
                    onNavegarTienda = { seccionSeleccionada = SeccionApp.TIENDA },
                    onNavegarManualidades = { seccionSeleccionada = SeccionApp.MANUALIDADES },
                    onNavegarNoticias = { seccionSeleccionada = SeccionApp.NOTICIAS }
                )
                SeccionApp.PUNTOS -> PuntosRecoleccionScreen()
                SeccionApp.TIENDA -> TiendaScreen()
                SeccionApp.MANUALIDADES -> ManualidadesScreen()
                SeccionApp.NOTICIAS -> NoticiasScreen()
                SeccionApp.PERFIL -> MiPerfilScreen(onCuentaEliminada = onCerrarSesion)
                // Los accesos de la pantalla cambian a las secciones existentes de la app.
                SeccionApp.NOSOTROS -> QuienesSomosScreen(
                    onNavegarPuntos = { seccionSeleccionada = SeccionApp.PUNTOS },
                    onNavegarManualidades = { seccionSeleccionada = SeccionApp.MANUALIDADES },
                    onNavegarNoticias = { seccionSeleccionada = SeccionApp.NOTICIAS }
                )
                SeccionApp.MAS -> Unit
            }
        }
    }
}

@Composable
fun PlaceholderModuloScreen(titulo: String) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = titulo,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Conectar API.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}