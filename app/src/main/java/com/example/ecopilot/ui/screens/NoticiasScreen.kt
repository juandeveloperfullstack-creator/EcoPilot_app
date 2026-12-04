package com.example.ecopilot.ui.screens

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ecopilot.data.SessionManager
import com.example.ecopilot.network.CategoriaGlobal
import com.example.ecopilot.network.Noticia
import com.example.ecopilot.network.NoticiaRequest
import com.example.ecopilot.network.RetrofitClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody

private const val ADMIN_ROLE_ID = 1

// Lista noticias; los cambios se reservan al rol administrador validado por Laravel.
@Composable
fun NoticiasScreen() {
    val context = LocalContext.current
    val sessionManager = remember { SessionManager(context) }
    val scope = rememberCoroutineScope()
    var noticias by remember { mutableStateOf<List<Noticia>>(emptyList()) }
    var categorias by remember { mutableStateOf<List<CategoriaGlobal>>(emptyList()) }
    var cargando by remember { mutableStateOf(true) }
    var procesando by remember { mutableStateOf(false) }
    var errorMensaje by remember { mutableStateOf<String?>(null) }
    var solicitud by remember { mutableIntStateOf(0) }
    var mostrarFormulario by remember { mutableStateOf(false) }
    var noticiaEnEdicion by remember { mutableStateOf<Noticia?>(null) }
    var noticiaAEliminar by remember { mutableStateOf<Noticia?>(null) }
    val esAdministrador = sessionManager.obtenerRolId() == ADMIN_ROLE_ID

    LaunchedEffect(solicitud) {
        cargando = true
        errorMensaje = null
        val token = sessionManager.obtenerToken()
        try {
            if (token.isNotBlank()) {
                val usuarioResponse = RetrofitClient.apiService.obtenerUsuarioActual("Bearer $token")
                if (usuarioResponse.isSuccessful) {
                    sessionManager.guardarRolId(usuarioResponse.body()?.rol_id)
                } else {
                    sessionManager.guardarRolId(null)
                }
            }

            val categoriasResponse = RetrofitClient.apiService.obtenerCategoriasGlobales()
            if (categoriasResponse.isSuccessful) {
                categorias = categoriasResponse.body().orEmpty()
            }

            val noticiasResponse = RetrofitClient.apiService.obtenerNoticias()
            if (noticiasResponse.isSuccessful) {
                noticias = noticiasResponse.body().orEmpty()
            } else {
                errorMensaje = "No se pudieron cargar las noticias (${noticiasResponse.code()})."
            }
        } catch (e: Exception) {
            errorMensaje = "Sin conexión con el servidor: ${e.message}"
        } finally {
            cargando = false
        }
    }

    fun guardarNoticia(request: NoticiaRequest, imagen: Uri?) {
        scope.launch {
            procesando = true
            errorMensaje = null
            try {
                val token = "Bearer ${sessionManager.obtenerToken()}"
                val actual = noticiaEnEdicion
                val response = withContext(Dispatchers.IO) {
                    val imagenPart = imagen?.let { crearParteImagen(context, it) }
                    val tipoTexto = MediaType.parse("text/plain")
                    fun parteTexto(valor: String) = RequestBody.create(tipoTexto, valor)
                    if (actual == null) {
                        RetrofitClient.apiService.crearNoticia(
                            token,
                            parteTexto(request.titulo),
                            parteTexto(request.resumen),
                            parteTexto(request.contenido),
                            parteTexto(request.categoria_global_id.toString()),
                            parteTexto(request.estado_noticia),
                            parteTexto(request.fuente),
                            parteTexto(request.url_fuente),
                            imagenPart
                        )
                    } else {
                        RetrofitClient.apiService.actualizarNoticia(
                            token,
                            actual.id,
                            parteTexto("PUT"),
                            parteTexto(request.titulo),
                            parteTexto(request.resumen),
                            parteTexto(request.contenido),
                            parteTexto(request.categoria_global_id.toString()),
                            parteTexto(request.estado_noticia),
                            parteTexto(request.fuente),
                            parteTexto(request.url_fuente),
                            imagenPart
                        )
                    }
                }

                if (response.isSuccessful) {
                    mostrarFormulario = false
                    noticiaEnEdicion = null
                    solicitud++
                } else {
                    val errorStr = withContext(Dispatchers.IO) { response.errorBody()?.string() }
                    errorMensaje = mensajeErrorApi(response.code(), errorStr)
                }
            } catch (e: Exception) {
                errorMensaje = "No se pudo guardar la noticia: ${e.message}"
            } finally {
                procesando = false
            }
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
                        text = "Noticias EcoPilot",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Novedades y actividades ambientales registradas.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(onClick = { solicitud++ }, enabled = !cargando && !procesando) {
                    Text("Actualizar")
                }
            }
            if (esAdministrador) {
                Button(
                    onClick = {
                        noticiaEnEdicion = null
                        mostrarFormulario = true
                    },
                    enabled = !procesando,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                ) {
                    Text("Publicar noticia")
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
        }

        if (errorMensaje != null) {
            item { MensajeCatalogo(errorMensaje!!) }
        }

        when {
            cargando -> item {
                CircularProgressIndicator(
                    modifier = Modifier
                        .padding(32.dp)
                        .size(32.dp)
                )
            }

            noticias.isEmpty() -> item {
                MensajeCatalogo("Aún no hay noticias registradas.")
            }

            else -> items(noticias, key = { it.id }) { noticia ->
                TarjetaNoticia(
                    noticia = noticia,
                    esAdministrador = esAdministrador,
                    onEditar = {
                        noticiaEnEdicion = noticia
                        mostrarFormulario = true
                    },
                    onEliminar = { noticiaAEliminar = noticia }
                )
            }
        }
    }

    if (mostrarFormulario) {
        NoticiaFormDialog(
            noticia = noticiaEnEdicion,
            categorias = categorias,
            procesando = procesando,
            errorServidor = errorMensaje,
            onDismiss = {
                if (!procesando) {
                    mostrarFormulario = false
                    noticiaEnEdicion = null
                }
            },
            onGuardar = ::guardarNoticia
        )
    }

    noticiaAEliminar?.let { noticia ->
        AlertDialog(
            onDismissRequest = { if (!procesando) noticiaAEliminar = null },
            title = { Text("Eliminar noticia") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("¿Deseas eliminar “${noticia.titulo}”? Esta acción no se puede deshacer.")
                    errorMensaje?.let {
                        Text(it, color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !procesando,
                    onClick = {
                        scope.launch {
                            procesando = true
                            errorMensaje = null
                            try {
                                val response = RetrofitClient.apiService.eliminarNoticia(
                                    "Bearer ${sessionManager.obtenerToken()}",
                                    noticia.id
                                )
                                if (response.isSuccessful) {
                                    noticiaAEliminar = null
                                    solicitud++
                                } else {
                                    errorMensaje = mensajeErrorApi(
                                        response.code(),
                                        response.errorBody()?.string()
                                    )
                                }
                            } catch (e: Exception) {
                                errorMensaje = "No se pudo eliminar la noticia: ${e.message}"
                            } finally {
                                procesando = false
                            }
                        }
                    }
                ) {
                    Text("Eliminar", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !procesando,
                    onClick = { noticiaAEliminar = null }
                ) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun TarjetaNoticia(
    noticia: Noticia,
    esAdministrador: Boolean,
    onEditar: () -> Unit,
    onEliminar: () -> Unit
) {
    var expandida by remember(noticia.id) { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expandida = !expandida },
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
                text = noticia.titulo,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = noticia.resumen,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (expandida) {
                Text(
                    text = noticia.contenido,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                noticia.fuente?.takeIf { it.isNotBlank() }?.let {
                    Text("Fuente: $it", style = MaterialTheme.typography.labelMedium)
                }
                noticia.url_fuente?.takeIf { it.isNotBlank() }?.let {
                    Text("Enlace: $it", style = MaterialTheme.typography.labelMedium)
                }
                noticia.estado_noticia?.takeIf { it.isNotBlank() }?.let {
                    Text("Estado: $it", style = MaterialTheme.typography.labelSmall)
                }
            }
            Text(
                text = if (expandida) "Mostrar menos" else "Leer noticia",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            if (esAdministrador) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onEditar) { Text("Editar") }
                    OutlinedButton(onClick = onEliminar) {
                        Text("Eliminar", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
private fun NoticiaFormDialog(
    noticia: Noticia?,
    categorias: List<CategoriaGlobal>,
    procesando: Boolean,
    errorServidor: String?,
    onDismiss: () -> Unit,
    onGuardar: (NoticiaRequest, Uri?) -> Unit
) {
    var titulo by remember(noticia?.id) { mutableStateOf(noticia?.titulo.orEmpty()) }
    var resumen by remember(noticia?.id) { mutableStateOf(noticia?.resumen.orEmpty()) }
    var contenido by remember(noticia?.id) { mutableStateOf(noticia?.contenido.orEmpty()) }
    var fuente by remember(noticia?.id) { mutableStateOf(noticia?.fuente.orEmpty()) }
    var urlFuente by remember(noticia?.id) { mutableStateOf(noticia?.url_fuente.orEmpty()) }
    var estado by remember(noticia?.id) {
        mutableStateOf(noticia?.estado_noticia ?: "publicada")
    }
    var categoriaId by remember(noticia?.id, categorias) {
        mutableStateOf(noticia?.categoria_global_id ?: categorias.firstOrNull()?.id)
    }
    var categoriasAbiertas by remember { mutableStateOf(false) }
    var estadosAbiertos by remember { mutableStateOf(false) }
    var errorLocal by remember(noticia?.id) { mutableStateOf<String?>(null) }
    var imagenSeleccionada by remember(noticia?.id) { mutableStateOf<Uri?>(null) }
    val selectorImagen = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
        onResult = { imagenSeleccionada = it }
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (noticia == null) "Publicar noticia" else "Editar noticia") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(titulo, { titulo = it }, label = { Text("Título") })
                OutlinedTextField(resumen, { resumen = it }, label = { Text("Resumen") })
                OutlinedTextField(
                    contenido,
                    { contenido = it },
                    label = { Text("Contenido") },
                    minLines = 3
                )
                OutlinedTextField(fuente, { fuente = it }, label = { Text("Fuente (opcional)") })
                OutlinedTextField(
                    urlFuente,
                    { urlFuente = it },
                    label = { Text("URL de fuente (opcional)") }
                )
                OutlinedButton(
                    onClick = { selectorImagen.launch("image/*") },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (imagenSeleccionada == null) "Seleccionar imagen (opcional)" else "Cambiar imagen")
                }
                if (imagenSeleccionada != null) {
                    Text("La imagen nueva se cargará al guardar.")
                } else if (!noticia?.imagen_destacada.isNullOrBlank()) {
                    Text("La imagen actual se conservará.")
                }
                Column {
                    OutlinedButton(
                        onClick = { categoriasAbiertas = true },
                        enabled = categorias.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            categorias.firstOrNull { it.id == categoriaId }?.nombre
                                ?: "Selecciona una categoría"
                        )
                    }
                    DropdownMenu(
                        expanded = categoriasAbiertas,
                        onDismissRequest = { categoriasAbiertas = false }
                    ) {
                        categorias.forEach { categoria ->
                            DropdownMenuItem(
                                text = { Text(categoria.nombre) },
                                onClick = {
                                    categoriaId = categoria.id
                                    categoriasAbiertas = false
                                }
                            )
                        }
                    }
                }
                Column {
                    OutlinedButton(
                        onClick = { estadosAbiertos = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Estado: $estado")
                    }
                    DropdownMenu(
                        expanded = estadosAbiertos,
                        onDismissRequest = { estadosAbiertos = false }
                    ) {
                        listOf("publicada", "borrador").forEach { opcion ->
                            DropdownMenuItem(
                                text = { Text(opcion) },
                                onClick = {
                                    estado = opcion
                                    estadosAbiertos = false
                                }
                            )
                        }
                    }
                }
                errorServidor?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                errorLocal?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !procesando,
                onClick = {
                    when {
                        titulo.isBlank() || resumen.isBlank() || contenido.isBlank() ->
                            errorLocal = "Completa el título, resumen y contenido."
                        categoriaId == null ->
                            errorLocal = "Selecciona una categoría."
                        else -> onGuardar(
                            NoticiaRequest(
                                titulo = titulo.trim(),
                                resumen = resumen.trim(),
                                contenido = contenido.trim(),
                                categoria_global_id = categoriaId!!,
                                estado_noticia = estado,
                                fuente = fuente.trim(),
                                url_fuente = urlFuente.trim()
                            ),
                            imagenSeleccionada
                        )
                    }
                }
            ) {
                Text(if (procesando) "Guardando…" else "Guardar")
            }
        },
        dismissButton = {
            TextButton(enabled = !procesando, onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

// Convierte la imagen elegida en la parte multipart que el backend envía a Cloudinary.
private fun crearParteImagen(context: Context, uri: Uri): MultipartBody.Part {
    val mimeType = context.contentResolver.getType(uri)?.lowercase()
        ?: throw IllegalArgumentException("No se pudo identificar el formato de la imagen.")
    val extension = when (mimeType) {
        "image/jpeg" -> "jpg"
        "image/png" -> "png"
        "image/webp" -> "webp"
        else -> throw IllegalArgumentException("La imagen debe ser JPG, PNG o WebP.")
    }
    val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
        ?: throw IllegalArgumentException("No se pudo leer la imagen seleccionada.")
    require(bytes.size <= 5 * 1024 * 1024) { "La imagen debe pesar 5 MB o menos." }
    val mediaType = MediaType.parse(mimeType)
        ?: throw IllegalArgumentException("El formato de imagen no es válido.")

    return MultipartBody.Part.createFormData(
        "imagen_destacada",
        "noticia_${System.currentTimeMillis()}.$extension",
        RequestBody.create(mediaType, bytes)
    )
}

// Devuelve el mensaje de validación enviado por Laravel cuando una operación falla.
private fun mensajeErrorApi(codigo: Int, detalle: String?): String =
    detalle?.takeIf { it.isNotBlank() } ?: "La solicitud falló (HTTP $codigo)."

@Composable
internal fun MensajeCatalogo(mensaje: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Text(
            text = mensaje,
            modifier = Modifier.padding(16.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
