package com.example.ecopilot.network

// Representa los campos que devuelve Laravel para cada noticia registrada.
data class Noticia(
    val id: Int,
    val categoria_global_id: Int? = null,
    val titulo: String,
    val resumen: String,
    val contenido: String,
    val imagen_destacada: String? = null,
    val fuente: String? = null,
    val url_fuente: String? = null,
    val estado_noticia: String? = null
)

// Mantiene los campos JSON que valida Laravel para crear y editar noticias.
data class NoticiaRequest(
    val titulo: String,
    val resumen: String,
    val contenido: String,
    val categoria_global_id: Int,
    val estado_noticia: String = "publicada",
    val fuente: String = "",
    val url_fuente: String = ""
)

// Representa los campos que devuelve Laravel para cada artículo de tienda.
data class TiendaItem(
    val id: Int,
    val nombre_item: String,
    val descripcion_beneficio: String? = null,
    val costo_moneda_virtual: Int,
    val stock: Int,
    val imagen_item: String? = null
)

// Representa los campos disponibles en los catálogos de ubicación y noticias.
data class Zona(
    val id: Int,
    val nombre: String,
    val estado: Int = 1
)

data class CategoriaGlobal(
    val id: Int,
    val nombre: String
)

// Modela los recursos educativos para presentarlos en la sección de manualidades.
data class ContenidoEducativo(
    val id: Int,
    val titulo: String,
    val tipo_publico: String,
    val tipo_formato: String,
    val descripcion: String,
    val url_recurso: String? = null,
    val categoria_global_id: Int? = null
)

// Payload de alta y edición según los campos validados por el controlador Laravel.
data class ContenidoEducativoRequest(
    val titulo: String,
    val tipo_publico: String,
    val tipo_formato: String,
    val descripcion: String,
    val categoria_global_id: Int,
    val url_recurso: String = ""
)
