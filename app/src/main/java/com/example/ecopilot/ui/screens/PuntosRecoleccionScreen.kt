package com.example.ecopilot.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Color
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.example.ecopilot.data.SessionManager
import com.example.ecopilot.network.PuntoRecoleccion
import com.example.ecopilot.network.PuntoRequest
import com.example.ecopilot.network.RetrofitClient
import com.example.ecopilot.network.Zona
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.XYTileSource
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import kotlin.math.*

@SuppressLint("MissingPermission")
@Composable
fun PuntosRecoleccionScreen() {
    val context = LocalContext.current
    val sessionManager = remember { SessionManager(context) }
    val scope = rememberCoroutineScope()

    // Servidor de mapas OpenStreetMap France (gratuito, público, sin 403, sin marcas de agua y sin API Key)
    val tileSourceOsmFr = remember {
        XYTileSource(
            "OSM-FR",
            0, 19, 256, ".png",
            arrayOf(
                "https://a.tile.openstreetmap.fr/osmfr/",
                "https://b.tile.openstreetmap.fr/osmfr/",
                "https://c.tile.openstreetmap.fr/osmfr/"
            ),
            "© OpenStreetMap France, © OpenStreetMap"
        )
    }

    var puntos by remember { mutableStateOf<List<PuntoRecoleccion>>(emptyList()) }
    var zonas by remember { mutableStateOf<List<Zona>>(emptyList()) }
    var cargando by remember { mutableStateOf(true) }
    var procesando by remember { mutableStateOf(false) }
    var errorMensaje by remember { mutableStateOf<String?>(null) }
    var solicitud by remember { mutableIntStateOf(0) }
    var mostrarFormulario by remember { mutableStateOf(false) }
    var puntoEnEdicion by remember { mutableStateOf<PuntoRecoleccion?>(null) }
    var puntoAEliminar by remember { mutableStateOf<PuntoRecoleccion?>(null) }
    val esAdministrador = sessionManager.obtenerRolId() == 1

    var ubicacionUsuario by remember { mutableStateOf<Pair<Double, Double>?>(null) }
    var puntoDestinoRuta by remember { mutableStateOf<PuntoRecoleccion?>(null) }
    var mensajeUbicacion by remember {
        mutableStateOf("Activa tu ubicación para ordenar por cercanía y trazar rutas en el mapa.")
    }

    val fusedLocationClient = remember {
        LocationServices.getFusedLocationProviderClient(context)
    }

    fun obtenerGpsReal() {
        mensajeUbicacion = "Buscando tu ubicación GPS..."
        fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
            .addOnSuccessListener { location ->
                if (location != null) {
                    ubicacionUsuario = Pair(location.latitude, location.longitude)
                    mensajeUbicacion = "Ubicación detectada. Toca 'Trazar ruta en el mapa' en cualquier punto."
                } else {
                    mensajeUbicacion = "No se pudo obtener el GPS. Verifica que la ubicación esté encendida."
                }
            }
            .addOnFailureListener {
                mensajeUbicacion = "Error al leer GPS: ${it.message}"
            }
    }

    val permisoGpsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permisos ->
        val concedido = permisos[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permisos[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (concedido) {
            obtenerGpsReal()
        } else {
            mensajeUbicacion = "Permiso de ubicación denegado."
        }
    }

    LaunchedEffect(solicitud) {
        cargando = true
        errorMensaje = null
        val token = sessionManager.obtenerToken()
        try {
            withContext(Dispatchers.IO) {
                if (token.isNotBlank()) {
                    val usuarioResponse = RetrofitClient.apiService.obtenerUsuarioActual("Bearer $token")
                    if (usuarioResponse.isSuccessful) {
                        sessionManager.guardarRolId(usuarioResponse.body()?.rol_id)
                    } else {
                        sessionManager.guardarRolId(null)
                    }
                }

                if (sessionManager.obtenerRolId() == 1) {
                    val zonasResponse = RetrofitClient.apiService.obtenerZonas()
                    if (zonasResponse.isSuccessful) {
                        zonas = zonasResponse.body().orEmpty()
                    } else {
                        errorMensaje = "No se pudieron cargar las zonas (${zonasResponse.code()})."
                    }
                }

                val response = RetrofitClient.apiService.obtenerPuntos()
                if (response.isSuccessful) {
                    puntos = response.body().orEmpty()
                } else {
                    errorMensaje = "Error al cargar puntos (${response.code()})."
                }
            }
        } catch (e: Exception) {
            errorMensaje = "Sin conexión con el servidor: ${e.message}"
        } finally {
            cargando = false
        }
    }

    val puntosVisibles = remember(puntos, esAdministrador) {
        if (esAdministrador) puntos else puntos.filter {
            it.estado_punto == null || it.estado_punto.equals("activo", ignoreCase = true)
        }
    }

    val puntosOrdenados = remember(puntosVisibles, ubicacionUsuario) {
        val userLoc = ubicacionUsuario
        if (userLoc == null) {
            puntosVisibles.map { Pair(it, null as Double?) }
        } else {
            puntosVisibles.map { punto ->
                val distKm = calcularDistanciaKm(
                    userLoc.first, userLoc.second,
                    punto.latitud, punto.longitud
                )
                Pair(punto, distKm)
            }.sortedBy { it.second }
        }
    }
    val mapRenderKey = remember(puntosOrdenados, ubicacionUsuario, puntoDestinoRuta) {
        Triple(puntosOrdenados, ubicacionUsuario, puntoDestinoRuta)
    }

    fun guardarPunto(request: PuntoRequest) {
        scope.launch {
            procesando = true
            errorMensaje = null
            try {
                val token = "Bearer ${sessionManager.obtenerToken()}"
                val actual = puntoEnEdicion
                val response = withContext(Dispatchers.IO) {
                    if (actual == null) {
                        RetrofitClient.apiService.crearPunto(token, request)
                    } else {
                        RetrofitClient.apiService.actualizarPunto(token, actual.id, request)
                    }
                }
                if (response.isSuccessful) {
                    mostrarFormulario = false
                    puntoEnEdicion = null
                    solicitud++
                } else {
                    val errorStr = withContext(Dispatchers.IO) { response.errorBody()?.string() }
                    errorMensaje = mensajeErrorPuntos(
                        response.code(),
                        errorStr
                    )
                }
            } catch (e: Exception) {
                errorMensaje = "No se pudo guardar el punto: ${e.message}"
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
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Puntos de Recolección en Popayán",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Encuentra puntos oficiales y visualiza la ruta directamente en el mapa.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${puntosVisibles.size} puntos oficiales",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )

                    Button(
                        onClick = {
                            val tienePermiso = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.ACCESS_FINE_LOCATION
                            ) == PackageManager.PERMISSION_GRANTED

                            if (tienePermiso) {
                                obtenerGpsReal()
                            } else {
                                permisoGpsLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            }
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("📍 Usar mi ubicación")
                    }
                }

                Text(
                    text = mensajeUbicacion,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (esAdministrador) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            modifier = Modifier.weight(1f),
                            enabled = !procesando,
                            onClick = {
                                puntoEnEdicion = null
                                mostrarFormulario = true
                            }
                        ) {
                            Text("Registrar punto")
                        }
                        OutlinedButton(
                            modifier = Modifier.weight(1f),
                            enabled = !cargando && !procesando,
                            onClick = { solicitud++ }
                        ) {
                            Text("Actualizar")
                        }
                    }
                }
            }
        }

        // --- MAPA NATIVO OPENSTREETMAP FRANCE ---
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(290.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                AndroidView(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(16.dp)),
                    factory = { ctx ->
                        val appCtx = ctx.applicationContext
                        Configuration.getInstance().load(appCtx, appCtx.getSharedPreferences("osmdroid_pref", Context.MODE_PRIVATE))
                        Configuration.getInstance().userAgentValue = "Mozilla/5.0 (Android 14; Mobile) EcoPilotApp/1.0"

                        MapView(ctx).apply {
                            setTileSource(tileSourceOsmFr)
                            setMultiTouchControls(true)
                            controller.setZoom(14.0)
                            controller.setCenter(GeoPoint(2.4448, -76.6147))
                        }
                    },
                    update = { mapView ->
                        // Form and network state also recompose this screen; redraw only when map data changes.
                        if (mapView.tag != mapRenderKey) {
                            mapView.tag = mapRenderKey
                            mapView.overlays.clear()

                            val geoPoints = mutableListOf<GeoPoint>()

                            // 1. Marcadores de puntos de recolección
                            puntosOrdenados.forEach { (punto, distKm) ->
                                val pt = GeoPoint(punto.latitud, punto.longitud)
                                geoPoints.add(pt)
                                val marker = Marker(mapView).apply {
                                    position = pt
                                    title = punto.nombre_lugar
                                    snippet = "${punto.direccion}${if (distKm != null) " - A %.2f km".format(distKm) else ""}"
                                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                                }
                                mapView.overlays.add(marker)
                            }

                            // 2. Marcador de ubicación del usuario
                            ubicacionUsuario?.let { (uLat, uLng) ->
                                val uPt = GeoPoint(uLat, uLng)
                                geoPoints.add(uPt)
                                val userMarker = Marker(mapView).apply {
                                    position = uPt
                                    title = "Tu ubicación actual"
                                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                                }
                                mapView.overlays.add(userMarker)
                            }

                            // 3. Ruta si hay destino seleccionado
                            if (ubicacionUsuario != null && puntoDestinoRuta != null) {
                                val userPt = GeoPoint(ubicacionUsuario!!.first, ubicacionUsuario!!.second)
                                val destPt = GeoPoint(puntoDestinoRuta!!.latitud, puntoDestinoRuta!!.longitud)

                                val polyline = Polyline().apply {
                                    addPoint(userPt)
                                    addPoint(destPt)
                                    outlinePaint.color = Color.parseColor("#1B5E20")
                                    outlinePaint.strokeWidth = 10f
                                }
                                mapView.overlays.add(polyline)

                                try {
                                    val box = BoundingBox.fromGeoPoints(listOf(userPt, destPt))
                                    mapView.post { mapView.zoomToBoundingBox(box, false, 100) }
                                } catch (_: Exception) {
                                    mapView.controller.setCenter(destPt)
                                }
                            } else if (puntoDestinoRuta != null) {
                                val destPt = GeoPoint(puntoDestinoRuta!!.latitud, puntoDestinoRuta!!.longitud)
                                mapView.controller.setCenter(destPt)
                                mapView.controller.setZoom(16.0)
                            } else if (geoPoints.isNotEmpty()) {
                                try {
                                    val box = BoundingBox.fromGeoPoints(geoPoints)
                                    mapView.post { mapView.zoomToBoundingBox(box, false, 80) }
                                } catch (_: Exception) {
                                    mapView.controller.setCenter(GeoPoint(2.4448, -76.6147))
                                }
                            }

                            mapView.invalidate()
                        }
                    }
                )
            }
        }

        if (puntoDestinoRuta != null) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "🧭 Ruta activa hacia: ${puntoDestinoRuta!!.nombre_lugar}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { puntoDestinoRuta = null }) {
                            Text("Limpiar")
                        }
                    }
                }
            }
        }

        if (cargando) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
        } else if (errorMensaje != null) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errorMensaje!!,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(puntosOrdenados) { (punto, distanciaKm) ->
                val esRutaActiva = puntoDestinoRuta?.id == punto.id

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (esRutaActiva) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        }
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = punto.nombre_lugar,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )

                            if (distanciaKm != null) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = "A ${String.format("%.2f", distanciaKm)} km",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        Text(
                            text = "📍 ${punto.direccion}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Text(
                            text = "🕒 Horario: ${punto.horario_atencion}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (esAdministrador) {
                            Text(
                                text = "Estado: ${punto.estado_punto ?: "activo"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (!punto.telefono.isNullOrBlank()) {
                            Text(
                                text = "📞 Teléfono: ${punto.telefono}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Button(
                            onClick = {
                                puntoDestinoRuta = punto
                                if (ubicacionUsuario == null) {
                                    val tienePermiso = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.ACCESS_FINE_LOCATION
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (tienePermiso) {
                                        obtenerGpsReal()
                                    } else {
                                        permisoGpsLauncher.launch(
                                            arrayOf(
                                                Manifest.permission.ACCESS_FINE_LOCATION,
                                                Manifest.permission.ACCESS_COARSE_LOCATION
                                            )
                                        )
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(if (esRutaActiva) "✅ Mostrando ruta en el mapa" else "🧭 Trazar ruta en el mapa")
                        }
                        if (esAdministrador) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        puntoEnEdicion = punto
                                        mostrarFormulario = true
                                    }
                                ) {
                                    Text("Editar")
                                }
                                OutlinedButton(
                                    modifier = Modifier.weight(1f),
                                    onClick = { puntoAEliminar = punto }
                                ) {
                                    Text("Eliminar", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (mostrarFormulario) {
        PuntoFormDialog(
            punto = puntoEnEdicion,
            zonas = zonas,
            procesando = procesando,
            errorServidor = errorMensaje,
            onDismiss = {
                if (!procesando) {
                    mostrarFormulario = false
                    puntoEnEdicion = null
                }
            },
            onGuardar = ::guardarPunto
        )
    }

    puntoAEliminar?.let { punto ->
        AlertDialog(
            onDismissRequest = { if (!procesando) puntoAEliminar = null },
            title = { Text("Eliminar punto") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("¿Deseas eliminar “${punto.nombre_lugar}”? Esta acción no se puede deshacer.")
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
                                val response = withContext(Dispatchers.IO) {
                                    RetrofitClient.apiService.eliminarPunto(
                                        "Bearer ${sessionManager.obtenerToken()}",
                                        punto.id
                                    )
                                }
                                if (response.isSuccessful) {
                                    if (puntoDestinoRuta?.id == punto.id) puntoDestinoRuta = null
                                    puntoAEliminar = null
                                    solicitud++
                                } else {
                                    val errorStr = withContext(Dispatchers.IO) { response.errorBody()?.string() }
                                    errorMensaje = mensajeErrorPuntos(
                                        response.code(),
                                        errorStr
                                    )
                                }
                            } catch (e: Exception) {
                                errorMensaje = "No se pudo eliminar el punto: ${e.message}"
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
                    onClick = { puntoAEliminar = null }
                ) {
                    Text("Cancelar")
                }
            }
        )
    }
}

// Incluye el detalle de validación que retorna Laravel para facilitar la corrección del formulario.
private fun mensajeErrorPuntos(codigo: Int, detalle: String?): String =
    detalle?.takeIf { it.isNotBlank() } ?: "La solicitud falló (HTTP $codigo)."

private fun calcularDistanciaKm(
    lat1: Double, lon1: Double,
    lat2: Double, lon2: Double
): Double {
    val radioTierraKm = 6371.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2).pow(2)
    val c = 2 * atan2(sqrt(a), sqrt(1 - a))
    return radioTierraKm * c
}
