package com.example.ecopilot.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.ecopilot.data.SessionManager
import com.example.ecopilot.network.LoginRequest
import com.example.ecopilot.network.RetrofitClient
import com.example.ecopilot.ui.components.EcoPageHeader
import com.example.ecopilot.ui.theme.EcoBackgroundGradient
import kotlinx.coroutines.launch

/**
 * **LoginScreen**: Pantalla de inicio de sesión de usuario.
 *
 * **Palabras clave / Conceptos clave:**
 * - `remember`: Preserva el estado (valores de las variables) durante las recomposiciones de la pantalla.
 * - `mutableStateOf`: Crea un estado reactivo; cuando su valor cambia, la interfaz se actualiza automáticamente.
 * - `OutlinedTextField`: Campo de entrada de texto con borde de estilo Material Design.
 * - `PasswordVisualTransformation`: Transforma los caracteres ingresados en puntos para ocultar la contraseña.
 * - `Callback / Event Handler`: Funciones como `onLoginExitoso` y `onIrARegistro` que notifican eventos al contenedor padre.
 *
 * @param onLoginExitoso Acción a realizar cuando el inicio de sesión es correcto.
 * @param onIrARegistro Acción para navegar a la pantalla de registro.
 */
@Composable
fun LoginScreen(
    onLoginExitoso: () -> Unit,
    onIrARegistro: () -> Unit
) {
    var correo by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var cargando by remember { mutableStateOf(false) }
    var mensajeError by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val sessionManager = remember { SessionManager(context) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(EcoBackgroundGradient)
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                EcoPageHeader(
                    eyebrow = "COMUNIDAD ECOPILOT",
                    title = "Bienvenido",
                    description = "Inicia sesión para continuar tu misión."
                )

                OutlinedTextField(
                    value = correo,
                    onValueChange = { correo = it },
                    label = { Text("Correo electrónico") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = {
                        password = it
                        if (it.isEmpty()) passwordVisible = false
                    },
                    label = { Text("Contraseña") },
                    singleLine = true,
                    visualTransformation = if (passwordVisible) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    trailingIcon = {
                        if (password.isNotEmpty()) {
                            TextButton(onClick = { passwordVisible = !passwordVisible }) {
                                Text(if (passwordVisible) "Ocultar" else "Mostrar")
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                if (mensajeError.isNotEmpty()) {
                    Text(
                        text = mensajeError,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Button(
                    onClick = {
                        if (correo.isBlank() || password.isBlank()) {
                            mensajeError = "Ingresa tu correo y contraseña"
                            return@Button
                        }
                        cargando = true
                        mensajeError = ""
                        scope.launch {
                            try {
                                val response = RetrofitClient.apiService.login(
                                    LoginRequest(email = correo.trim(), password = password)
                                )
                                if (response.isSuccessful) {
                                    val authData = response.body()
                                    if (authData != null) {
                                        sessionManager.guardarSesion(
                                            token = authData.token,
                                            nombre = authData.user.name,
                                            puntos = authData.user.puntos_totales,
                                            rolId = authData.user.rol_id
                                        )
                                    }
                                    onLoginExitoso()
                                } else {
                                    mensajeError = "Correo o contraseña incorrectos"
                                }
                            } catch (e: Exception) {
                                mensajeError = "Error: ${e.localizedMessage}"
                            } finally {
                                cargando = false
                            }
                        }
                    },
                    enabled = !cargando,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    if (cargando) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(text = "Iniciar sesión", color = MaterialTheme.colorScheme.onPrimary)
                    }
                }
                TextButton(onClick = { onIrARegistro() }) {
                    Text(
                        text = "¿No tienes cuenta? Regístrate aquí",
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }
    }
}
