package com.example.ecopilot.ui.screens

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.ecopilot.data.SessionManager
import com.example.ecopilot.network.EliminarCuentaRequest
import com.example.ecopilot.network.MiPerfilResponse
import com.example.ecopilot.network.RetrofitClient
import com.google.gson.JsonParseException
import kotlinx.coroutines.launch
import okhttp3.MediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException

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
                val texto = MediaType.parse("text/plain")
                    ?: throw IllegalStateException("No se pudo preparar el formulario.")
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
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Mi perfil",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.Bold
            )
        }

        if (cargando) {
            item {
                CircularProgressIndicator()
            }
        }

        if (perfil == null) error?.let { mensajeError ->
            item {
                Text(
                    text = mensajeError,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        perfil?.let { datos ->
            val nombreCompleto = listOf(nombre.trim(), apellido.trim())
                .filter { it.isNotBlank() }
                .joinToString(" ")
                .ifBlank { datos.user.name }
            val iniciales = nombreCompleto
                .split(Regex("\\s+"))
                .take(2)
                .mapNotNull { it.firstOrNull() }
                .joinToString("")
                .uppercase()
                .ifBlank { "E" }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = iniciales,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = nombreCompleto,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = datos.user.email,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                alias.takeIf { it.isNotBlank() }?.let {
                                    Text(
                                        text = "@$it",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            EstadisticaPerfil(
                                valor = datos.user.puntos_totales.toString(),
                                etiqueta = "Puntos"
                            )
                            EstadisticaPerfil(
                                valor = datos.stats.recyclingRecords.toString(),
                                etiqueta = "Reciclajes"
                            )
                            EstadisticaPerfil(
                                valor = datos.stats.claimedRewards.toString(),
                                etiqueta = "Premios"
                            )
                        }
                    }
                }
            }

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
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (datos.profile == null) "Completa tus datos" else "Datos personales",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = nombre,
                                onValueChange = { nombre = it },
                                label = { Text("Nombre") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                enabled = !guardando
                            )
                            OutlinedTextField(
                                value = apellido,
                                onValueChange = { apellido = it },
                                label = { Text("Apellido") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                enabled = !guardando
                            )
                        }
                        OutlinedTextField(
                            value = alias,
                            onValueChange = { alias = it },
                            label = { Text("Alias") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !guardando
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = telefono,
                                onValueChange = { telefono = it },
                                label = { Text("Teléfono") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                enabled = !guardando
                            )
                            OutlinedTextField(
                                value = ciudad,
                                onValueChange = { ciudad = it },
                                label = { Text("Ciudad") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                enabled = !guardando
                            )
                        }
                        OutlinedTextField(
                            value = biografia,
                            onValueChange = { biografia = it.take(255) },
                            label = { Text("Biografía (opcional)") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !guardando
                        )
                        OutlinedButton(
                            onClick = { selectorFoto.launch("image/*") },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !guardando
                        ) {
                            Text(
                                if (fotoSeleccionada == null) {
                                    "Añadir foto"
                                } else {
                                    "Cambiar foto"
                                }
                            )
                        }
                        fotoSeleccionada?.let {
                            Text(
                                text = "Foto lista para guardar",
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        error?.let {
                            Text(it, color = MaterialTheme.colorScheme.error)
                        }
                        mensaje?.let {
                            Text(it, color = MaterialTheme.colorScheme.primary)
                        }
                        Button(
                            onClick = { guardarPerfil() },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !guardando
                        ) {
                            if (guardando) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text("Guardar cambios")
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        TextButton(
                            onClick = { mostrarConfirmacionEliminar = true },
                            enabled = !guardando && !eliminando,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Eliminar mi cuenta",
                                color = MaterialTheme.colorScheme.error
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
                        enabled = !eliminando
                    )
                    errorEliminacion?.let {
                        Text(it, color = MaterialTheme.colorScheme.error)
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
                        Text("Eliminar definitivamente", color = MaterialTheme.colorScheme.error)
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
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun EstadisticaPerfil(valor: String, etiqueta: String) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = valor,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = etiqueta,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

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
    val mediaType = MediaType.parse(mimeType)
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
