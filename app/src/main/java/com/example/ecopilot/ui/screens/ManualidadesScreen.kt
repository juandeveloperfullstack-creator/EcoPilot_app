package com.example.ecopilot.ui.screens

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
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
import com.example.ecopilot.network.ContenidoEducativo
import com.example.ecopilot.network.ContenidoEducativoRequest
import com.example.ecopilot.network.RetrofitClient
import com.google.gson.JsonParseException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException

private const val ADMIN_ROLE_ID = 1

// Consulta el catálogo y ofrece su CRUD al rol administrador.
@Composable
fun ManualidadesScreen() {
    val context = LocalContext.current
    val sessionManager = remember { SessionManager(context) }
    val scope = rememberCoroutineScope()
    var contenidos by remember { mutableStateOf<List<ContenidoEducativo>>(emptyList()) }
    var categorias by remember { mutableStateOf<List<CategoriaGlobal>>(emptyList()) }
    var esAdministrador by remember {
        mutableStateOf(sessionManager.obtenerRolId() == ADMIN_ROLE_ID)
    }
    var cargando by remember { mutableStateOf(true) }
    var procesando by remember { mutableStateOf(false) }
    var errorMensaje by remember { mutableStateOf<String?>(null) }
    var solicitud by remember { mutableIntStateOf(0) }
    var mostrarFormulario by remember { mutableStateOf(false) }
    var contenidoEnEdicion by remember { mutableStateOf<ContenidoEducativo?>(null) }
    var contenidoAEliminar by remember { mutableStateOf<ContenidoEducativo?>(null) }

    LaunchedEffect(solicitud) {
        cargando = true
        errorMensaje = null
        val token = sessionManager.obtenerToken()
        try {
            if (token.isBlank()) {
                esAdministrador = false
                sessionManager.guardarRolId(null)
            } else {
                val usuarioResponse = RetrofitClient.apiService.obtenerUsuarioActual("Bearer $token")
                if (usuarioResponse.isSuccessful) {
                    val rolId = usuarioResponse.body()?.rol_id
                    sessionManager.guardarRolId(rolId)
                    esAdministrador = rolId == ADMIN_ROLE_ID
                } else {
                    sessionManager.guardarRolId(null)
                    esAdministrador = false
                }
            }

            val categoriasResponse = RetrofitClient.apiService.obtenerCategoriasGlobales()
            if (categoriasResponse.isSuccessful) {
                categorias = categoriasResponse.body().orEmpty()
            }

            val response = RetrofitClient.apiService.obtenerContenidosEducativos()
            if (response.isSuccessful) {
                contenidos = response.body().orEmpty()
            } else {
                errorMensaje = "No se pudieron cargar los recursos (${response.code()})."
            }
        } catch (e: IOException) {
            errorMensaje = "No hay conexión con el servidor: ${e.localizedMessage}"
        } catch (e: JsonParseException) {
            errorMensaje = "El servidor devolvió datos educativos con un formato no válido."
        } finally {
            cargando = false
        }
    }

    fun guardarContenido(request: ContenidoEducativoRequest) {
        scope.launch {
            procesando = true
            errorMensaje = null
            try {
                val actual = contenidoEnEdicion
                val response = withContext(Dispatchers.IO) {
                    if (actual == null) {
                        RetrofitClient.apiService.crearContenidoEducativo(request)
                    } else {
                        RetrofitClient.apiService.actualizarContenidoEducativo(actual.id, request)
                    }
                }
                if (response.isSuccessful) {
                    mostrarFormulario = false
                    contenidoEnEdicion = null
                    solicitud++
                } else {
                    val errorStr = withContext(Dispatchers.IO) { response.errorBody()?.string() }
                    errorMensaje = mensajeErrorContenido(
                        response.code(),
                        errorStr
                    )
                }
            } catch (e: IOException) {
                errorMensaje = "No se pudo guardar el recurso: ${e.localizedMessage}"
            } catch (e: JsonParseException) {
                errorMensaje = "El servidor devolvió una respuesta no válida."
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
                        text = "Manualidades y recursos ecológicos",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Tutoriales, lecturas e infografías registrados en EcoPilot.",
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
                        contenidoEnEdicion = null
                        mostrarFormulario = true
                    },
                    enabled = !procesando,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                ) {
                    Text("Agregar recurso")
                }
            }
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

            contenidos.isEmpty() -> item {
                MensajeCatalogo("Aún no hay recursos educativos registrados.")
            }

            else -> items(contenidos, key = { it.id }) { contenido ->
                TarjetaContenidoEducativo(
                    contenido = contenido,
                    esAdministrador = esAdministrador,
                    onAbrirRecurso = { url -> abrirRecurso(context, url) },
                    onEditar = {
                        contenidoEnEdicion = contenido
                        mostrarFormulario = true
                    },
                    onEliminar = { contenidoAEliminar = contenido }
                )
            }
        }
    }

    if (mostrarFormulario) {
        ContenidoEducativoFormDialog(
            contenido = contenidoEnEdicion,
            categorias = categorias,
            procesando = procesando,
            errorServidor = errorMensaje,
            onDismiss = {
                if (!procesando) {
                    mostrarFormulario = false
                    contenidoEnEdicion = null
                }
            },
            onGuardar = ::guardarContenido
        )
    }

    contenidoAEliminar?.let { contenido ->
        AlertDialog(
            onDismissRequest = { if (!procesando) contenidoAEliminar = null },
            title = { Text("Eliminar recurso") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("¿Deseas eliminar “${contenido.titulo}”? Esta acción no se puede deshacer.")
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
                                val response = RetrofitClient.apiService
                                    .eliminarContenidoEducativo(contenido.id)
                                if (response.isSuccessful) {
                                    contenidoAEliminar = null
                                    solicitud++
                                } else {
                                    errorMensaje = mensajeErrorContenido(
                                        response.code(),
                                        response.errorBody()?.string()
                                    )
                                }
                            } catch (e: IOException) {
                                errorMensaje = "No se pudo eliminar el recurso: ${e.localizedMessage}"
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
                    onClick = { contenidoAEliminar = null }
                ) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun TarjetaContenidoEducativo(
    contenido: ContenidoEducativo,
    esAdministrador: Boolean,
    onAbrirRecurso: (String) -> Unit,
    onEditar: () -> Unit,
    onEliminar: () -> Unit
) {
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
                text = contenido.titulo,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = contenido.tipo_formato,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.secondary
                )
                Text(
                    text = "Público: ${contenido.tipo_publico}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = contenido.descripcion,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            contenido.url_recurso
                ?.takeIf { it.isNotBlank() }
                ?.let { url ->
                    Button(
                        onClick = { onAbrirRecurso(url) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Abrir recurso")
                    }
                }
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
private fun ContenidoEducativoFormDialog(
    contenido: ContenidoEducativo?,
    categorias: List<CategoriaGlobal>,
    procesando: Boolean,
    errorServidor: String?,
    onDismiss: () -> Unit,
    onGuardar: (ContenidoEducativoRequest) -> Unit
) {
    var titulo by remember(contenido?.id) { mutableStateOf(contenido?.titulo.orEmpty()) }
    var tipoPublico by remember(contenido?.id) {
        mutableStateOf(contenido?.tipo_publico ?: "General")
    }
    var tipoFormato by remember(contenido?.id) {
        mutableStateOf(contenido?.tipo_formato ?: "Manualidad")
    }
    var descripcion by remember(contenido?.id) {
        mutableStateOf(contenido?.descripcion.orEmpty())
    }
    var urlRecurso by remember(contenido?.id) {
        mutableStateOf(contenido?.url_recurso.orEmpty())
    }
    var categoriaId by remember(contenido?.id, categorias) {
        mutableStateOf(contenido?.categoria_global_id ?: categorias.firstOrNull()?.id)
    }
    var menuCategorias by remember { mutableStateOf(false) }
    var errorLocal by remember(contenido?.id) { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (contenido == null) "Agregar recurso" else "Editar recurso") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(titulo, { titulo = it }, label = { Text("Título") })
                OutlinedTextField(
                    tipoPublico,
                    { tipoPublico = it },
                    label = { Text("Público (por ejemplo: General, Niños)") }
                )
                OutlinedTextField(
                    tipoFormato,
                    { tipoFormato = it },
                    label = { Text("Formato (por ejemplo: Manualidad, Video)") }
                )
                OutlinedTextField(
                    descripcion,
                    { descripcion = it },
                    label = { Text("Descripción") },
                    minLines = 3
                )
                OutlinedTextField(
                    urlRecurso,
                    { urlRecurso = it },
                    label = { Text("URL del recurso (opcional)") }
                )
                Column {
                    OutlinedButton(
                        onClick = { menuCategorias = true },
                        enabled = categorias.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            categorias.firstOrNull { it.id == categoriaId }?.nombre
                                ?: "Selecciona una categoría"
                        )
                    }
                    DropdownMenu(
                        expanded = menuCategorias,
                        onDismissRequest = { menuCategorias = false }
                    ) {
                        categorias.forEach { categoria ->
                            DropdownMenuItem(
                                text = { Text(categoria.nombre) },
                                onClick = {
                                    categoriaId = categoria.id
                                    menuCategorias = false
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
                        titulo.isBlank() || tipoPublico.isBlank() ||
                                tipoFormato.isBlank() || descripcion.isBlank() ->
                            errorLocal = "Completa el título, público, formato y descripción."
                        categoriaId == null ->
                            errorLocal = "Selecciona una categoría."
                        else -> onGuardar(
                            ContenidoEducativoRequest(
                                titulo = titulo.trim(),
                                tipo_publico = tipoPublico.trim(),
                                tipo_formato = tipoFormato.trim(),
                                descripcion = descripcion.trim(),
                                categoria_global_id = categoriaId!!,
                                url_recurso = urlRecurso.trim()
                            )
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

// Abre solo enlaces web y notifica cuando el dispositivo no tiene navegador disponible.
private fun abrirRecurso(context: Context, url: String) {
    val uri = Uri.parse(url)
    if (uri.scheme != "https" && uri.scheme != "http") return
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, uri))
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(
            context,
            "No hay una aplicación disponible para abrir este recurso.",
            Toast.LENGTH_LONG
        ).show()
    }
}

private fun mensajeErrorContenido(codigo: Int, detalle: String?): String =
    detalle?.takeIf { it.isNotBlank() } ?: "La solicitud falló (HTTP $codigo)."
