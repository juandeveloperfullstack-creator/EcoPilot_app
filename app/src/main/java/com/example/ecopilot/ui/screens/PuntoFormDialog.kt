package com.example.ecopilot.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.ecopilot.network.PuntoRecoleccion
import com.example.ecopilot.network.PuntoRequest
import com.example.ecopilot.network.Zona

// Formulario compartido de alta y edición, validado antes de enviar el registro a Laravel.
@Composable
internal fun PuntoFormDialog(
    punto: PuntoRecoleccion?,
    zonas: List<Zona>,
    procesando: Boolean,
    errorServidor: String?,
    onDismiss: () -> Unit,
    onGuardar: (PuntoRequest) -> Unit
) {
    var nombre by remember(punto?.id) { mutableStateOf(punto?.nombre_lugar.orEmpty()) }
    var direccion by remember(punto?.id) { mutableStateOf(punto?.direccion.orEmpty()) }
    var latitud by remember(punto?.id) { mutableStateOf(punto?.latitud?.toString().orEmpty()) }
    var longitud by remember(punto?.id) { mutableStateOf(punto?.longitud?.toString().orEmpty()) }
    var telefono by remember(punto?.id) { mutableStateOf(punto?.telefono.orEmpty()) }
    var horario by remember(punto?.id) { mutableStateOf(punto?.horario_atencion.orEmpty()) }
    var estado by remember(punto?.id) { mutableStateOf(punto?.estado_punto ?: "activo") }
    var zonaId by remember(punto?.id, zonas) {
        mutableStateOf(punto?.zona_id ?: zonas.firstOrNull { it.estado == 1 }?.id)
    }
    var zonasAbiertas by remember { mutableStateOf(false) }
    var estadosAbiertos by remember { mutableStateOf(false) }
    var error by remember(punto?.id) { mutableStateOf<String?>(null) }
    val zonasActivas = zonas.filter { it.estado == 1 }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (punto == null) "Registrar punto" else "Editar punto") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(nombre, { nombre = it }, label = { Text("Nombre del lugar") })
                OutlinedTextField(direccion, { direccion = it }, label = { Text("Dirección") })
                OutlinedTextField(latitud, { latitud = it }, label = { Text("Latitud") })
                OutlinedTextField(longitud, { longitud = it }, label = { Text("Longitud") })
                OutlinedTextField(telefono, { telefono = it }, label = { Text("Teléfono (opcional)") })
                OutlinedTextField(horario, { horario = it }, label = { Text("Horario de atención") })

                Column {
                    OutlinedButton(
                        onClick = { zonasAbiertas = true },
                        enabled = zonasActivas.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(zonasActivas.firstOrNull { it.id == zonaId }?.nombre ?: "Selecciona una zona")
                    }
                    DropdownMenu(
                        expanded = zonasAbiertas,
                        onDismissRequest = { zonasAbiertas = false }
                    ) {
                        zonasActivas.forEach { zona ->
                            DropdownMenuItem(
                                text = { Text(zona.nombre) },
                                onClick = {
                                    zonaId = zona.id
                                    zonasAbiertas = false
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
                        listOf("activo", "inactivo").forEach { opcion ->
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
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !procesando,
                onClick = {
                    val latitudNumero = latitud.toDoubleOrNull()
                    val longitudNumero = longitud.toDoubleOrNull()
                    when {
                        nombre.isBlank() || direccion.isBlank() || horario.isBlank() ->
                            error = "Completa el nombre, dirección y horario."
                        latitudNumero == null || latitudNumero !in -90.0..90.0 ->
                            error = "Ingresa una latitud entre -90 y 90."
                        longitudNumero == null || longitudNumero !in -180.0..180.0 ->
                            error = "Ingresa una longitud entre -180 y 180."
                        zonaId == null ->
                            error = "Selecciona una zona activa."
                        else -> onGuardar(
                            PuntoRequest(
                                nombre_lugar = nombre.trim(),
                                direccion = direccion.trim(),
                                latitud = latitudNumero,
                                longitud = longitudNumero,
                                telefono = telefono.trim().takeIf { it.isNotEmpty() },
                                horario_atencion = horario.trim(),
                                estado_punto = estado,
                                zona_id = zonaId!!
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
