package com.example.ecopilot.data

import android.content.Context

/**
 * **SessionManager**: Gestor de sesión de usuario utilizando `SharedPreferences`.
 *
 * **Palabras clave / Conceptos clave:**
 * - `SharedPreferences`: Almacenamiento local clave-valor persistente en Android.
 * - `Context.MODE_PRIVATE`: Garantiza que solo esta aplicación pueda leer/escribir las preferencias.
 * - `IS_LOGGED_IN`: Clave (key) que almacena el estado booleano de autenticación.
 *
 * @property context El contexto de la aplicación necesario para acceder a `SharedPreferences`.
 */
class SessionManager(context: Context) {
    private val prefs = context.getSharedPreferences("ecopilot_session", Context.MODE_PRIVATE)

    /**
     * Guarda el estado de la sesión del usuario.
     * @param estaLogueado `true` si el usuario inició sesión, `false` de lo contrario.
     */
    fun guardarSesion(token: String, nombre: String, puntos: Int, rolId: Int? = null) {
        prefs.edit()
            .putBoolean("is_logged_in", true)
            .putString("auth_token", token)
            .putString("user_name", nombre)
            .putInt("user_points", puntos)
            .putInt("user_role_id", rolId ?: -1)
            .apply()
    }

    fun estaLogueado(): Boolean = prefs.getBoolean("is_logged_in", false)

    fun obtenerToken(): String = prefs.getString("auth_token", "") ?: ""

    fun obtenerNombre(): String = prefs.getString("user_name", "Explorador") ?: "Explorador"

    fun obtenerPuntos(): Int = prefs.getInt("user_points", 0)

    fun obtenerRolId(): Int? = prefs.getInt("user_role_id", -1).takeIf { it >= 0 }

    // Actualiza el rol confirmado por el endpoint autenticado del backend.
    fun guardarRolId(rolId: Int?) {
        prefs.edit().putInt("user_role_id", rolId ?: -1).apply()
    }

    fun obtenerBaseUrl(): String {
        return prefs.getString("custom_base_url", "http://192.168.18.28/") ?: "http://192.168.18.28/"
    }

    fun guardarBaseUrl(url: String) {
        var formatted = url.trim()
        if (formatted.isNotEmpty()) {
            if (!formatted.startsWith("http://") && !formatted.startsWith("https://")) {
                formatted = "http://$formatted"
            }
            if (!formatted.endsWith("/")) {
                formatted = "$formatted/"
            }
            prefs.edit().putString("custom_base_url", formatted).apply()
        }
    }

    fun cerrarSesion() {
        prefs.edit().clear().apply()
    }
}
