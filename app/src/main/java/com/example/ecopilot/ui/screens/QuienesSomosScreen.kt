package com.example.ecopilot.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ecopilot.R

/**
 * Presenta en móvil el propósito, la misión, la visión y la comunidad de Eco-Pilot.
 *
 * @param onNavegarPuntos Abre el listado de puntos de recolección.
 * @param onNavegarManualidades Abre los recursos para reutilizar materiales.
 * @param onNavegarNoticias Abre las noticias ambientales.
 */
@Composable
fun QuienesSomosScreen(
    onNavegarPuntos: () -> Unit,
    onNavegarManualidades: () -> Unit,
    onNavegarNoticias: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Image(
                        painter = painterResource(R.drawable.logo_ecopilot),
                        contentDescription = "Logo de EcoPilot",
                        modifier = Modifier.size(180.dp)
                    )
                    Text(
                        text = "Conoce Eco-Pilot",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "¿Quiénes somos?",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Somos una plataforma que conecta a las personas con ideas y recursos para cuidar el ambiente desde su comunidad.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            Text(
                text = "Nuestro propósito",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Pequeñas acciones pueden impulsar grandes cambios.",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Eco-Pilot reúne información y herramientas para que adoptar hábitos más sostenibles sea más sencillo y cercano.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            PropositoCard(
                numero = "01",
                titulo = "Nuestra misión",
                descripcion = "Facilitar el acceso a recursos de reciclaje, aprendizaje e iniciativas locales que inspiren a las personas a cuidar su entorno."
            )
        }

        item {
            PropositoCard(
                numero = "02",
                titulo = "Nuestra visión",
                descripcion = "Construir una comunidad informada y comprometida, donde las decisiones sostenibles formen parte de la vida cotidiana."
            )
        }

        item {
            Text(
                text = "Personas y comunidad",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "El cambio empieza cuando lo hacemos en equipo.",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Nos inspira la colaboración: compartir conocimientos, cuidar los espacios comunes y convertir buenas ideas en acciones.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            ComunidadCard(
                emoji = "♻️",
                texto = "Reciclar y dar nuevos usos a los materiales."
            )
        }

        item {
            ComunidadCard(
                emoji = "🤝",
                texto = "Sumar esfuerzos para cuidar nuestro entorno."
            )
        }

        item {
            ComunidadCard(
                emoji = "🌱",
                texto = "Sembrar hoy un futuro más verde."
            )
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "La plataforma",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Un punto de partida para actuar.",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "En Eco-Pilot puedes conocer puntos de recolección, explorar ideas para reutilizar materiales y mantenerte al día con noticias e iniciativas ambientales.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = onNavegarPuntos,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Explora Eco-Pilot")
                    }
                    OutlinedButton(
                        onClick = onNavegarManualidades,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Ideas para reutilizar")
                    }
                    OutlinedButton(
                        onClick = onNavegarNoticias,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Noticias ambientales")
                    }
                }
            }
        }
    }
}

/** Muestra una tarjeta reutilizable para la misión o visión del proyecto. */
@Composable
private fun PropositoCard(
    numero: String,
    titulo: String,
    descripcion: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = numero,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = titulo,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = descripcion,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** Presenta una acción comunitaria con su icono y texto descriptivo. */
@Composable
private fun ComunidadCard(
    emoji: String,
    texto: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.18f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(text = emoji, style = MaterialTheme.typography.headlineMedium)
            Text(
                text = texto,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
