package com.example.ecopilot.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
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
import com.example.ecopilot.network.PuntoRecoleccion
import com.example.ecopilot.network.RetrofitClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.*

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun PuntosRecoleccionScreen() {
    val context = LocalContext.current

    var puntos by remember { mutableStateOf<List<PuntoRecoleccion>>(emptyList()) }
    var cargando by remember { mutableStateOf(true) }
    var errorMensaje by remember { mutableStateOf<String?>(null) }

    var ubicacionUsuario by remember { mutableStateOf<Pair<Double, Double>?>(null) }
    var puntoDestinoRuta by remember { mutableStateOf<PuntoRecoleccion?>(null) }
    var mensajeUbicacion by remember {
        mutableStateOf("Activa tu ubicación para ordenar por cercanía y trazar rutas en el mapa.")
    }

    val fusedLocationClient = remember {
        LocationServices.getFusedLocationProviderClient(context)
    }

    @SuppressLint("MissingPermission")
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

    LaunchedEffect(Unit) {
        try {
            val response = RetrofitClient.apiService.obtenerPuntos()
            if (response.isSuccessful) {
                val lista = response.body() ?: emptyList()
                puntos = lista.filter {
                    it.estado_punto == null || it.estado_punto.equals("activo", ignoreCase = true)
                }
            } else {
                errorMensaje = "Error al cargar puntos (${response.code()})"
            }
        } catch (e: Exception) {
            errorMensaje = "Sin conexión con el servidor: ${e.message}"
        } finally {
            cargando = false
        }
    }

    val puntosOrdenados = remember(puntos, ubicacionUsuario) {
        val userLoc = ubicacionUsuario
        if (userLoc == null) {
            puntos.map { Pair(it, null as Double?) }
        } else {
            puntos.map { punto ->
                val distKm = calcularDistanciaKm(
                    userLoc.first, userLoc.second,
                    punto.latitud, punto.longitud
                )
                Pair(punto, distKm)
            }.sortedBy { it.second }
        }
    }

    val puntosJson = remember(puntosOrdenados) {
        val array = JSONArray()
        puntosOrdenados.forEach { (punto, distKm) ->
            val obj = JSONObject().apply {
                put("nombre", punto.nombre_lugar)
                put("direccion", punto.direccion)
                put("lat", punto.latitud)
                put("lng", punto.longitud)
                put("distancia", if (distKm != null) String.format("%.2f km", distKm) else "")
            }
            array.put(obj)
        }
        array.toString()
    }

    val uLat = ubicacionUsuario?.first ?: "null"
    val uLng = ubicacionUsuario?.second ?: "null"
    val dLat = puntoDestinoRuta?.latitud ?: "null"
    val dLng = puntoDestinoRuta?.longitud ?: "null"
    val dNombre = JSONObject.quote(puntoDestinoRuta?.nombre_lugar ?: "")

    val jsCall = remember(puntosJson, uLat, uLng, dLat, dLng, dNombre) {
        "if (typeof window.actualizarMapa === 'function') { window.actualizarMapa($puntosJson, $uLat, $uLng, $dLat, $dLng, $dNombre); }"
    }

    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    LaunchedEffect(jsCall, webViewRef) {
        webViewRef?.evaluateJavascript(jsCall, null)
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
                        text = "${puntos.size} puntos oficiales",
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
            }
        }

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
                        WebView(ctx).apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                            settings.cacheMode = WebSettings.LOAD_DEFAULT
                            settings.userAgentString = "EcoPilotAndroid/1.0"
                            webChromeClient = WebChromeClient()
                            webViewClient = object : WebViewClient() {
                                override fun onPageFinished(view: WebView?, url: String?) {
                                    super.onPageFinished(view, url)
                                    view?.evaluateJavascript(jsCall, null)
                                }
                            }
                            webViewRef = this
                            loadDataWithBaseURL(
                                null,
                                generarHtmlMapaLeaflet(),
                                "text/html",
                                "UTF-8",
                                null
                            )
                        }
                    },
                    update = { webView ->
                        webViewRef = webView
                        webView.evaluateJavascript(jsCall, null)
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
                    }
                }
            }
        }
    }
}

private fun generarHtmlMapaLeaflet(): String {
    return """
        <!DOCTYPE html>
        <html>
        <head>
            <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no" />
            <link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css" />
            <script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
            <style>
                html, body, #map, #fallback {
                    height: 100%;
                    width: 100%;
                    margin: 0;
                    padding: 0;
                    position: relative;
                }
                #map {
                    background: #e8efe9;
                }
                #estado {
                    position: fixed;
                    top: 8px;
                    left: 8px;
                    z-index: 9999;
                    background: rgba(20, 30, 22, 0.85);
                    color: #ffffff;
                    padding: 4px 8px;
                    border-radius: 6px;
                    font-family: sans-serif;
                    font-size: 11px;
                }
                #fallback {
                    display: none;
                    background: #eef4ee;
                }
                canvas {
                    width: 100%;
                    height: 100%;
                    display: block;
                }
            </style>
        </head>
        <body>
            <div id="estado">Cargando mapa...</div>
            <div id="map"></div>
            <div id="fallback"><canvas id="planoCanvas"></canvas></div>

            <script>
                var estadoEl = document.getElementById('estado');
                var mapDiv = document.getElementById('map');
                var fallbackDiv = document.getElementById('fallback');
                var leafletDisponible = (typeof L !== 'undefined');
                var map = null;
                var capaMarcadores = null;
                var capaRuta = null;
                var ultimoEstado = { puntos: [], uLat: null, uLng: null, dLat: null, dLng: null, dNombre: '' };

                function setEstado(texto) {
                    if (estadoEl) estadoEl.textContent = texto;
                }

                function dibujarPlanoLocal(st) {
                    mapDiv.style.display = 'none';
                    fallbackDiv.style.display = 'block';
                    var canvas = document.getElementById('planoCanvas');
                    if (!canvas) return;
                    var rect = fallbackDiv.getBoundingClientRect();
                    canvas.width = Math.max(1, Math.floor(rect.width));
                    canvas.height = Math.max(1, Math.floor(rect.height));
                    var ctx = canvas.getContext('2d');
                    ctx.clearRect(0, 0, canvas.width, canvas.height);

                    // Cuadrícula de referencia tipo plano urbano
                    ctx.strokeStyle = '#d4e0d5';
                    ctx.lineWidth = 1;
                    for (var x = 0; x < canvas.width; x += 28) {
                        ctx.beginPath();
                        ctx.moveTo(x, 0);
                        ctx.lineTo(x, canvas.height);
                        ctx.stroke();
                    }
                    for (var y = 0; y < canvas.height; y += 28) {
                        ctx.beginPath();
                        ctx.moveTo(0, y);
                        ctx.lineTo(canvas.width, y);
                        ctx.stroke();
                    }

                    var coords = [];
                    (st.puntos || []).forEach(function(p) {
                        if (typeof p.lat === 'number' && typeof p.lng === 'number') {
                            coords.push({ lat: p.lat, lng: p.lng, label: p.nombre, tipo: 'punto', dist: p.distancia });
                        }
                    });
                    if (st.uLat !== null && st.uLng !== null) {
                        coords.push({ lat: st.uLat, lng: st.uLng, label: 'Tu ubicación', tipo: 'usuario', dist: '' });
                    }
                    if (coords.length === 0) {
                        coords.push({ lat: 2.4448, lng: -76.6147, label: 'Popayán', tipo: 'punto', dist: '' });
                    }

                    var minLat = coords[0].lat, maxLat = coords[0].lat;
                    var minLng = coords[0].lng, maxLng = coords[0].lng;
                    coords.forEach(function(c) {
                        if (c.lat < minLat) minLat = c.lat;
                        if (c.lat > maxLat) maxLat = c.lat;
                        if (c.lng < minLng) minLng = c.lng;
                        if (c.lng > maxLng) maxLng = c.lng;
                    });

                    var padX = 48, padY = 48;
                    var spanLat = Math.max(0.005, maxLat - minLat);
                    var spanLng = Math.max(0.005, maxLng - minLng);

                    function aPantalla(lat, lng) {
                        var px = padX + ((lng - minLng) / spanLng) * Math.max(1, canvas.width - padX * 2);
                        var py = canvas.height - padY - ((lat - minLat) / spanLat) * Math.max(1, canvas.height - padY * 2);
                        return { x: px, y: py };
                    }

                    // Trazar ruta si hay usuario y destino seleccionado
                    if (st.uLat !== null && st.uLng !== null && st.dLat !== null && st.dLng !== null) {
                        var pOrig = aPantalla(st.uLat, st.uLng);
                        var pDest = aPantalla(st.dLat, st.dLng);
                        var pInter = { x: pDest.x, y: pOrig.y };

                        ctx.strokeStyle = '#1b5e20';
                        ctx.lineWidth = 4;
                        ctx.beginPath();
                        ctx.moveTo(pOrig.x, pOrig.y);
                        ctx.lineTo(pInter.x, pInter.y);
                        ctx.lineTo(pDest.x, pDest.y);
                        ctx.stroke();
                    }

                    // Dibujar puntos y usuario
                    coords.forEach(function(c) {
                        var pt = aPantalla(c.lat, c.lng);
                        ctx.beginPath();
                        ctx.arc(pt.x, pt.y, c.tipo === 'usuario' ? 8 : 9, 0, Math.PI * 2);
                        ctx.fillStyle = c.tipo === 'usuario' ? '#1565c0' : '#2e7d32';
                        ctx.fill();
                        ctx.lineWidth = 2.5;
                        ctx.strokeStyle = '#ffffff';
                        ctx.stroke();

                        ctx.font = 'bold 11px sans-serif';
                        ctx.fillStyle = '#142117';
                        var texto = c.label + (c.dist ? ' (' + c.dist + ')' : '');
                        ctx.fillText(texto, pt.x + 12, pt.y + 4);
                    });

                    setEstado('Mapa local activo');
                }

                if (leafletDisponible) {
                    try {
                        map = L.map('map').setView([2.4448, -76.6147], 14);
                        var tileLayer = L.tileLayer('https://a.basemaps.cartocdn.com/light_all/{z}/{x}/{y}{r}.png', {
                            maxZoom: 19,
                            attribution: '&copy; OpenStreetMap &copy; CARTO'
                        });
                        var erroresTiles = 0;
                        tileLayer.on('tileerror', function() {
                            erroresTiles++;
                            if (erroresTiles >= 4) {
                                dibujarPlanoLocal(ultimoEstado);
                            }
                        });
                        tileLayer.addTo(map);
                        capaMarcadores = L.layerGroup().addTo(map);
                        capaRuta = L.layerGroup().addTo(map);
                        setEstado('Mapa listo');
                    } catch (err) {
                        dibujarPlanoLocal(ultimoEstado);
                    }
                } else {
                    dibujarPlanoLocal(ultimoEstado);
                }

                window.actualizarMapa = function(puntos, uLat, uLng, dLat, dLng, dNombre) {
                    ultimoEstado = {
                        puntos: puntos || [],
                        uLat: uLat,
                        uLng: uLng,
                        dLat: dLat,
                        dLng: dLng,
                        dNombre: dNombre || ''
                    };

                    if (!map || !capaMarcadores || !capaRuta) {
                        dibujarPlanoLocal(ultimoEstado);
                        return;
                    }

                    map.invalidateSize();
                    capaMarcadores.clearLayers();
                    capaRuta.clearLayers();
                    var bounds = [];

                    (puntos || []).forEach(function(p) {
                        var textoDist = p.distancia ? '<br><b>Distancia:</b> ' + p.distancia : '';
                        L.circleMarker([p.lat, p.lng], {
                            radius: 9,
                            fillColor: '#2e7d32',
                            color: '#ffffff',
                            weight: 2,
                            fillOpacity: 0.95
                        }).bindPopup('<b>' + p.nombre + '</b><br>' + p.direccion + textoDist)
                          .addTo(capaMarcadores);
                        bounds.push([p.lat, p.lng]);
                    });

                    if (uLat !== null && uLng !== null) {
                        L.circleMarker([uLat, uLng], {
                            radius: 8,
                            fillColor: '#1565c0',
                            color: '#ffffff',
                            weight: 2,
                            fillOpacity: 0.95
                        }).bindPopup('<b>Tu ubicación actual</b>')
                          .addTo(capaMarcadores);
                        bounds.push([uLat, uLng]);
                    }

                    if (uLat !== null && uLng !== null && dLat !== null && dLng !== null) {
                        var urlRuta = 'https://router.project-osrm.org/route/v1/driving/' +
                            uLng + ',' + uLat + ';' + dLng + ',' + dLat +
                            '?overview=full&geometries=geojson';

                        fetch(urlRuta)
                            .then(function(res) { return res.json(); })
                            .then(function(data) {
                                if (data.routes && data.routes.length > 0) {
                                    var coords = data.routes[0].geometry.coordinates.map(function(c) {
                                        return [c[1], c[0]];
                                    });
                                    var linea = L.polyline(coords, {
                                        color: '#1b5e20',
                                        weight: 5,
                                        opacity: 0.9
                                    }).addTo(capaRuta);
                                    map.fitBounds(linea.getBounds(), { padding: [35, 35] });
                                } else {
                                    var lineaDirecta = L.polyline([[uLat, uLng], [dLat, dLng]], {
                                        color: '#2e7d32',
                                        weight: 4,
                                        dashArray: '8, 8'
                                    }).addTo(capaRuta);
                                    map.fitBounds(lineaDirecta.getBounds(), { padding: [35, 35] });
                                }
                            })
                            .catch(function() {
                                var lineaDirecta = L.polyline([[uLat, uLng], [dLat, dLng]], {
                                    color: '#2e7d32',
                                    weight: 4,
                                    dashArray: '8, 8'
                                }).addTo(capaRuta);
                                map.fitBounds(lineaDirecta.getBounds(), { padding: [35, 35] });
                            });
                    } else if (dLat !== null && dLng !== null) {
                        map.setView([dLat, dLng], 16);
                    } else if (bounds.length > 0) {
                        map.fitBounds(bounds, { padding: [35, 35] });
                    }
                };
            </script>
        </body>
        </html>
    """.trimIndent()
}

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