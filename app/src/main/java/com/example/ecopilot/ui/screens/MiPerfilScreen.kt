package com.example.ecopilot.ui.screens

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import com.example.ecopilot.data.SessionManager
import com.example.ecopilot.network.EliminarCuentaRequest
import com.example.ecopilot.network.MiPerfilResponse
import com.example.ecopilot.network.RetrofitClient
import com.example.ecopilot.ui.theme.EcoBackgroundGradient
import com.example.ecopilot.ui.theme.EcoCardGradient
import com.example.ecopilot.ui.theme.EcoError
import com.example.ecopilot.ui.theme.EcoGreen
import com.example.ecopilot.ui.theme.EcoGreenDark
import com.example.ecopilot.ui.theme.EcoGreenLight
import com.example.ecopilot.ui.theme.EcoGreenMid
import com.example.ecopilot.ui.theme.EcoGreenSoft
import com.example.ecopilot.ui.theme.EcoInput
import com.example.ecopilot.ui.theme.EcoMuted
import com.example.ecopilot.ui.theme.EcoPanelDark
import com.example.ecopilot.ui.theme.EcoText
import com.google.gson.JsonParseException
import coil.compose.AsyncImage
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException

private val perfilCardGradient = EcoCardGradient
private val perfilGreen = EcoGreenMid
private val perfilGreenDark = EcoGreenDark
private val perfilText = EcoText
private val perfilMuted = EcoMuted
private val perfilBorder = Color(0x33A5C3AC)
private val perfilAccent = EcoGreenLight

/** Consulta y permite editar el perfil autenticado o eliminar la cuenta con confirmación. */
@Composable
fun MiPerfilScreen(onCuentaEliminada: () -> Unit) {
    val context = LocalContext.current
    val sessionManager = remember { SessionManager(context) }
    val scope = rememberCoroutineScope()
    var perfil by remember { mutableStateOf<MiPerfilResponse?>(null) }
    var cargando by remember { mutableStateOf(true) }
    var guardando by remember { mutableStateOf(false) }
    var eliminando by remember { mutableStateOf(false) }
    var mostrarConfirmacionEliminar by remember { mutableStateOf(false) }
    var fotoSeleccionada by remember { mutableStateOf<Uri?>(null) }
    var nombre by remember { mutableStateOf("") }
    var apellido by remember { mutableStateOf("") }
    var alias by remember { mutableStateOf("") }
    var telefono by remember { mutableStateOf("") }
    var ciudad by remember { mutableStateOf("") }
    var biografia by remember { mutableStateOf("") }
    var passwordConfirmacion by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var errorEliminacion by remember { mutableStateOf<String?>(null) }
    var mensaje by remember { mutableStateOf<String?>(null) }
    val selectorFoto = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
        onResult = { fotoSeleccionada = it }
    )

    LaunchedEffect(Unit) {
        cargando = true
        error = null
        val token = sessionManager.obtenerToken()
        try {
            if (token.isBlank()) {
                error = "La sesión no está disponible. Inicia sesión nuevamente."
            } else {
                val response = RetrofitClient.apiService.obtenerMiPerfil("Bearer $token")
                if (response.isSuccessful) {
                    val datos = response.body()
                    if (datos == null) {
                        error = "El servidor devolvió un perfil vacío."
                    } else {
                        perfil = datos
                        val nombres = datos.profile?.nombre
                            ?: datos.user.name.trim().split(Regex("\\s+")).firstOrNull().orEmpty()
                        nombre = nombres
                        apellido = datos.profile?.apellido
                            ?: datos.user.name.trim().split(Regex("\\s+")).drop(1).joinToString(" ")
                        alias = datos.profile?.alias.orEmpty()
                        telefono = datos.profile?.telefono.orEmpty()
                        ciudad = datos.profile?.ciudad.orEmpty()
                        biografia = datos.profile?.biografia.orEmpty()
                    }
                } else {
                    error = mensajeErrorApi(response.code(), response.errorBody()?.string())
                }
            }
        } catch (exception: IOException) {
            error = "No se pudo conectar con el servidor: ${exception.localizedMessage}"
        } catch (exception: JsonParseException) {
            error = "El servidor devolvió los datos del perfil en un formato no válido."
        } finally {
            cargando = false
        }
    }

    fun guardarPerfil() {
        if (nombre.isBlank() || apellido.isBlank() || alias.isBlank()) {
            error = "Completa el nombre, apellido y alias."
            return
        }

        guardando = true
        error = null
        mensaje = null
        scope.launch {
            try {
                val token = sessionManager.obtenerToken()
                val texto = "text/plain".toMediaType()
                fun parte(valor: String) = RequestBody.create(texto, valor)

                val foto = fotoSeleccionada?.let { crearParteFotoPerfil(context, it) }
                val response = RetrofitClient.apiService.actualizarMiPerfil(
                    token = "Bearer $token",
                    method = parte("PUT"),
                    nombre = parte(nombre.trim()),
                    apellido = parte(apellido.trim()),
                    alias = parte(alias.trim()),
                    telefono = parte(telefono.trim()),
                    ciudad = parte(ciudad.trim()),
                    biografia = parte(biografia.trim()),
                    fotoPerfil = foto
                )
                if (response.isSuccessful) {
                    val datosActualizados = response.body()
                    if (datosActualizados == null) {
                        error = "El servidor guardó el perfil, pero no devolvió los datos actualizados."
                    } else {
                        perfil = datosActualizados
                        fotoSeleccionada = null
                        mensaje = "El perfil se guardó correctamente."
                    }
                } else {
                    error = mensajeErrorApi(response.code(), response.errorBody()?.string())
                }
            } catch (exception: IOException) {
                error = "No se pudo guardar el perfil: ${exception.localizedMessage}"
            } catch (exception: IllegalArgumentException) {
                error = exception.localizedMessage ?: "La foto seleccionada no es válida."
            } catch (exception: JsonParseException) {
                error = "El servidor devolvió una respuesta no válida al guardar el perfil."
            } finally {
                guardando = false
            }
        }
    }

    fun eliminarCuenta() {
        if (passwordConfirmacion.isBlank()) {
            errorEliminacion = "Ingresa tu contraseña para confirmar la eliminación."
            return
        }

        eliminando = true
        errorEliminacion = null
        scope.launch {
            try {
                val response = RetrofitClient.apiService.eliminarMiCuenta(
                    token = "Bearer ${sessionManager.obtenerToken()}",
                    request = EliminarCuentaRequest(passwordConfirmacion)
                )
                if (response.isSuccessful) {
                    mostrarConfirmacionEliminar = false
                    passwordConfirmacion = ""
                    onCuentaEliminada()
                } else {
                    errorEliminacion = mensajeErrorApi(
                        response.code(),
                        response.errorBody()?.string()
                    )
                }
            } catch (exception: IOException) {
                errorEliminacion = "No se pudo eliminar la cuenta: ${exception.localizedMessage}"
            } finally {
                eliminando = false
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(EcoBackgroundGradient)
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text(
                    text = "MI ESPACIO",
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(perfilGreen.copy(alpha = 0.14f))
                        .padding(horizontal = 11.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = perfilAccent,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Mi perfil",
                    style = MaterialTheme.typography.headlineMedium,
                    color = perfilText,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Consulta la información asociada a tu cuenta.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = perfilMuted
                )
            }
        }

        if (cargando) {
            item {
                CircularProgressIndicator(color = perfilGreen)
            }
        }

        if (perfil == null) error?.let { mensajeError ->
            item {
                Text(
                    text = mensajeError,
                    color = EcoError,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        perfil?.let { datos ->
            val nombreCompleto = listOf(nombre.trim(), apellido.trim())
                .filter { it.isNotBlank() }
                .joinToString(" ")
                .ifBlank { datos.user.name }
            item {
                val cardShape = RoundedCornerShape(28.dp)
                // Prioriza la foto elegida; el avatar queda vacío si todavía no hay una guardada.
                val fotoPerfil = fotoSeleccionada ?: datos.profile?.foto_perfil
                    ?.takeIf { it.isNotBlank() }
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(cardShape)
                        .background(perfilCardGradient)
                        .border(1.dp, perfilBorder, cardShape),
                    shape = cardShape,
                    colors = CardDefaults.cardColors(
                        containerColor = Color.Transparent
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(88.dp)
                                .border(1.dp, perfilAccent.copy(alpha = 0.45f), CircleShape)
                                .padding(6.dp)
                                .clip(CircleShape)
                                .background(perfilGreenDark),
                            contentAlignment = Alignment.Center
                        ) {
                            fotoPerfil?.let { imagen ->
                                AsyncImage(
                                    model = Uri.parse(imagen.toString()),
                                    contentDescription = "Foto de perfil",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            }
                        }
                        Text(
                            text = "TU PERFIL",
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(perfilGreen.copy(alpha = 0.14f))
                                .padding(horizontal = 12.dp, vertical = 5.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = perfilAccent,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = nombreCompleto,
                            style = MaterialTheme.typography.headlineSmall,
                            color = perfilText,
                            fontWeight = FontWeight.Bold
                        )
                        alias.takeIf { it.isNotBlank() }?.let {
                            Text(
                                text = "@$it",
                                style = MaterialTheme.typography.bodyMedium,
                                color = perfilAccent
                            )
                        }
                        Text(
                            text = datos.user.email,
                            style = MaterialTheme.typography.bodySmall,
                            color = perfilMuted
                        )
                        datos.profile?.let { perfilUsuario ->
                            val ciudadPerfil = perfilUsuario.ciudad?.takeIf { it.isNotBlank() }
                            if (ciudadPerfil != null) {
                                Text(
                                    text = "📍  $ciudadPerfil",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = perfilMuted
                                )
                            }
                            val biografiaPerfil = perfilUsuario.biografia?.takeIf { it.isNotBlank() }
                            if (biografiaPerfil != null) {
                                Text(
                                    text = biografiaPerfil,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = perfilMuted
                                )
                            }
                        } ?: Text(
                            text = "Aún no has completado tu perfil personal.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = perfilMuted
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    EstadisticaPerfil(
                        modifier = Modifier.weight(1f),
                        icono = "♻️",
                        valor = datos.user.puntos_totales.toString(),
                        etiqueta = "Puntos"
                    )
                    EstadisticaPerfil(
                        modifier = Modifier.weight(1f),
                        icono = "🌱",
                        valor = datos.stats.recyclingRecords.toString(),
                        etiqueta = "Reciclajes"
                    )
                    EstadisticaPerfil(
                        modifier = Modifier.weight(1f),
                        icono = "🏆",
                        valor = datos.stats.claimedRewards.toString(),
                        etiqueta = "Premios"
                    )
                }
            }

            item {
                val cardShape = RoundedCornerShape(24.dp)
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(cardShape)
                        .background(perfilCardGradient)
                        .border(1.dp, perfilBorder, cardShape),
                    shape = cardShape,
                    colors = CardDefaults.cardColors(
                        containerColor = Color.Transparent
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (datos.profile == null) "Completa tus datos" else "Editar perfil",
                            style = MaterialTheme.typography.titleLarge,
                            color = perfilText,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Mantén tu información al día para personalizar tu experiencia.",
                            style = MaterialTheme.typography.bodySmall,
                            color = perfilMuted
                        )
                        HorizontalDivider(color = perfilBorder)
                        OutlinedTextField(
                            value = nombre,
                            onValueChange = { nombre = it.take(50) },
                            label = { Text("Nombre") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !guardando,
                            colors = coloresCampoPerfil()
                        )
                        OutlinedTextField(
                            value = apellido,
                            onValueChange = { apellido = it.take(50) },
                            label = { Text("Apellido") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !guardando,
                            colors = coloresCampoPerfil()
                        )
                        OutlinedTextField(
                            value = alias,
                            onValueChange = { alias = it.take(50) },
                            label = { Text("Alias") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !guardando,
                            colors = coloresCampoPerfil()
                        )
                        OutlinedTextField(
                            value = telefono,
                            onValueChange = { telefono = it.take(20) },
                            label = { Text("Teléfono") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !guardando,
                            colors = coloresCampoPerfil()
                        )
                        OutlinedTextField(
                            value = ciudad,
                            onValueChange = { ciudad = it.take(100) },
                            label = { Text("Ciudad") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !guardando,
                            colors = coloresCampoPerfil()
                        )
                        OutlinedTextField(
                            value = biografia,
                            onValueChange = { biografia = it.take(255) },
                            label = { Text("Biografía (opcional)") },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !guardando,
                            colors = coloresCampoPerfil()
                        )
                        OutlinedButton(
                            onClick = { selectorFoto.launch("image/*") },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !guardando,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = perfilAccent
                            )
                        ) {
                            Text(
                                if (fotoSeleccionada == null) {
                                    "Añadir foto de perfil"
                                } else {
                                    "Cambiar foto de perfil"
                                }
                            )
                        }
                        fotoSeleccionada?.let {
                            Text(
                                text = "✓  Foto seleccionada y lista para guardar",
                                color = perfilAccent,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Text(
                            text = "JPG, PNG o WebP; máximo 5 MB.",
                            color = perfilMuted,
                            style = MaterialTheme.typography.bodySmall
                        )
                        error?.let {
                            Text(it, color = EcoError)
                        }
                        mensaje?.let {
                            Text(it, color = perfilAccent)
                        }
                        Button(
                            onClick = { guardarPerfil() },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !guardando,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EcoGreen,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            if (guardando) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text("Guardar perfil", fontWeight = FontWeight.Bold)
                            }
                        }
                        HorizontalDivider(color = perfilBorder)
                        TextButton(
                            onClick = { mostrarConfirmacionEliminar = true },
                            enabled = !guardando && !eliminando,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Eliminar mi cuenta",
                                color = EcoError
                            )
                        }
                    }
                }
            }
        }
    }

    if (mostrarConfirmacionEliminar) {
        AlertDialog(
            onDismissRequest = {
                if (!eliminando) {
                    mostrarConfirmacionEliminar = false
                    passwordConfirmacion = ""
                    errorEliminacion = null
                }
            },
            title = { Text("Eliminar cuenta") },
            containerColor = EcoPanelDark,
            titleContentColor = perfilText,
            textContentColor = perfilMuted,
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "Esta acción eliminará tu cuenta y los datos asociados, como tu perfil, actividad, historial, inventario y recompensas. Las noticias y recursos publicados pueden conservarse sin vínculo con tu cuenta. No se puede deshacer."
                    )
                    OutlinedTextField(
                        value = passwordConfirmacion,
                        onValueChange = { passwordConfirmacion = it },
                        label = { Text("Confirma tu contraseña") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        enabled = !eliminando,
                        colors = coloresCampoPerfil()
                    )
                    errorEliminacion?.let {
                        Text(it, color = EcoError)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { eliminarCuenta() },
                    enabled = !eliminando
                ) {
                    if (eliminando) {
                        CircularProgressIndicator(
                            modifier = Modifier.height(18.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text("Eliminar definitivamente", color = EcoError)
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        mostrarConfirmacionEliminar = false
                        passwordConfirmacion = ""
                        errorEliminacion = null
                    },
                    enabled = !eliminando
                ) {
                    Text("Cancelar", color = perfilAccent)
                }
            }
        )
    }
}

@Composable
private fun EstadisticaPerfil(
    modifier: Modifier = Modifier,
    icono: String,
    valor: String,
    etiqueta: String
) {
    val shape = RoundedCornerShape(18.dp)
    Card(
        modifier = modifier
            .clip(shape)
            .background(perfilCardGradient)
            .border(1.dp, perfilBorder, shape),
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = Color.Transparent)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 13.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(text = icono, style = MaterialTheme.typography.titleMedium)
            Text(
                text = valor,
                style = MaterialTheme.typography.titleMedium,
                color = perfilAccent,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = etiqueta,
                style = MaterialTheme.typography.labelSmall,
                color = perfilMuted,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun coloresCampoPerfil() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = perfilText,
    unfocusedTextColor = perfilText,
    focusedContainerColor = EcoInput,
    unfocusedContainerColor = EcoInput,
    focusedBorderColor = EcoGreenSoft,
    unfocusedBorderColor = Color(0x4DA5D6B1),
    focusedLabelColor = perfilAccent,
    unfocusedLabelColor = perfilMuted,
    cursorColor = EcoGreenSoft
)

// Convierte la imagen seleccionada a un formato multipart que valida el endpoint del perfil.
private fun crearParteFotoPerfil(context: Context, uri: Uri): MultipartBody.Part {
    val mimeType = context.contentResolver.getType(uri)?.lowercase()
        ?: throw IllegalArgumentException("No se pudo identificar el formato de la foto.")
    val extension = when (mimeType) {
        "image/jpeg" -> "jpg"
        "image/png" -> "png"
        "image/webp" -> "webp"
        else -> throw IllegalArgumentException("La foto debe ser JPG, PNG o WebP.")
    }
    val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
        ?: throw IllegalArgumentException("No se pudo leer la foto seleccionada.")
    require(bytes.size <= 5 * 1024 * 1024) { "La foto debe pesar 5 MB o menos." }
    val mediaType = mimeType.toMediaTypeOrNull()
        ?: throw IllegalArgumentException("El formato de la foto no es válido.")

    return MultipartBody.Part.createFormData(
        "foto_perfil",
        "perfil_${System.currentTimeMillis()}.$extension",
        RequestBody.create(mediaType, bytes)
    )
}

// Prioriza el mensaje del servidor y usa el código HTTP como contexto cuando falta.
private fun mensajeErrorApi(codigo: Int, detalle: String?): String {
    if (detalle.isNullOrBlank()) return "La solicitud falló (HTTP $codigo)."
    return try {
        JSONObject(detalle).optString("message")
            .takeIf { it.isNotBlank() }
            ?: "La solicitud falló (HTTP $codigo)."
    } catch (_: JSONException) {
        "La solicitud falló (HTTP $codigo)."
    }
}
