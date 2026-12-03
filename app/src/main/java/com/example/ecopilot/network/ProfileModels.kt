package com.example.ecopilot.network

data class MiPerfilResponse(
    val user: User,
    val profile: PerfilUsuario?,
    val stats: EstadisticasPerfil = EstadisticasPerfil()
)

data class PerfilUsuario(
    val nombre: String? = null,
    val apellido: String? = null,
    val alias: String? = null,
    val telefono: String? = null,
    val ciudad: String? = null,
    val biografia: String? = null,
    val foto_perfil: String? = null
)

data class EstadisticasPerfil(
    val recyclingRecords: Int = 0,
    val claimedRewards: Int = 0
)

data class EliminarCuentaRequest(
    val password: String
)
