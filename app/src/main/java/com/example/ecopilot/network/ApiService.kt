package com.example.ecopilot.network

import retrofit2.Response
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.http.Body
import retrofit2.http.Multipart
import retrofit2.http.Part
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Headers
import retrofit2.http.DELETE
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

/**
 * **ApiService**: Interfaz que define las peticiones HTTP enviadas al servidor (Laravel).
 *
 * **Librería usada: Retrofit**
 * - Conecta la app con el servidor backend mediante internet.
 * - `@POST`: Envía datos al servidor (iniciar sesión, registrarse, cerrar sesión).
 * - `@GET`: Pide información al servidor (lista de puntos de recolección).
 * - `@Body`: Envía datos estructurados (como correo y contraseña) en formato JSON.
 * - `@Header`: Envía datos de cabecera como el Token de autenticación del usuario.
 * - `suspend`: Ejecuta la petición en segundo plano para no congelar la pantalla.
 */
interface ApiService {

    /** Inicia sesión enviando correo y contraseña. Devuelve un token de acceso y datos del usuario. */
    @Headers("Accept: application/json")
    @POST("v1/login")
    suspend fun login(@Body request: LoginRequest): Response<AuthResponse>

    /** Crea una cuenta de usuario nueva con sus datos personales. */
    @Headers("Accept: application/json")
    @POST("v1/register")
    suspend fun register(@Body request: RegisterRequest): Response<AuthResponse>

    /** Notifica al servidor el cierre de sesión inhabilitando el token actual. */
    @Headers("Accept: application/json")
    @POST("v1/logout")
    suspend fun logout(
        @Header("Authorization") token: String
    ): Response<Unit>

    /** Consulta el rol asociado al token móvil para mostrar acciones administrativas. */
    @GET("v1/me")
    suspend fun obtenerUsuarioActual(
        @Header("Authorization") token: String
    ): Response<User>

    /** Recupera los datos y las estadísticas del perfil asociado al token actual. */
    @GET("v1/my-profile")
    suspend fun obtenerMiPerfil(
        @Header("Authorization") token: String
    ): Response<MiPerfilResponse>

    /** Crea o actualiza el perfil propio, con una foto opcional enviada como multipart. */
    @Multipart
    @Headers("Accept: application/json")
    @POST("v1/my-profile")
    suspend fun actualizarMiPerfil(
        @Header("Authorization") token: String,
        @Part("_method") method: RequestBody,
        @Part("nombre") nombre: RequestBody,
        @Part("apellido") apellido: RequestBody,
        @Part("alias") alias: RequestBody,
        @Part("telefono") telefono: RequestBody,
        @Part("ciudad") ciudad: RequestBody,
        @Part("biografia") biografia: RequestBody,
        @Part fotoPerfil: MultipartBody.Part?
    ): Response<MiPerfilResponse>

    /** Elimina la cuenta autenticada después de volver a validar su contraseña. */
    @Headers("Accept: application/json")
    @POST("v1/my-profile/delete")
    suspend fun eliminarMiCuenta(
        @Header("Authorization") token: String,
        @Body request: EliminarCuentaRequest
    ): Response<Unit>

    /** Obtiene la lista de puntos de recolección registrados en la ciudad. */
    @GET("v1/puntos")
    suspend fun obtenerPuntos(): Response<List<PuntoRecoleccion>>

    /** Crea un punto usando el token y las validaciones administrativas existentes. */
    @Headers("Accept: application/json")
    @POST("v1/puntos")
    suspend fun crearPunto(
        @Header("Authorization") token: String,
        @Body request: PuntoRequest
    ): Response<PuntoRecoleccion>

    /** Actualiza un punto existente desde la aplicación móvil. */
    @Headers("Accept: application/json")
    @PUT("v1/puntos/{id}")
    suspend fun actualizarPunto(
        @Header("Authorization") token: String,
        @Path("id") id: Int,
        @Body request: PuntoRequest
    ): Response<PuntoRecoleccion>

    /** Elimina un punto con la autorización que aplica el backend. */
    @DELETE("v1/puntos/{id}")
    suspend fun eliminarPunto(
        @Header("Authorization") token: String,
        @Path("id") id: Int
    ): Response<Unit>

    /** Obtiene las noticias disponibles para el listado de la aplicación móvil. */
    @GET("v1/noticias")
    suspend fun obtenerNoticias(): Response<List<Noticia>>

    /** Crea una noticia usando la ruta móvil protegida por Sanctum. */
    @Multipart
    @Headers("Accept: application/json")
    @POST("v1/mobile/noticias")
    suspend fun crearNoticia(
        @Header("Authorization") token: String,
        @Part("titulo") titulo: RequestBody,
        @Part("resumen") resumen: RequestBody,
        @Part("contenido") contenido: RequestBody,
        @Part("categoria_global_id") categoriaId: RequestBody,
        @Part("estado_noticia") estado: RequestBody,
        @Part("fuente") fuente: RequestBody,
        @Part("url_fuente") urlFuente: RequestBody,
        @Part imagen: MultipartBody.Part?
    ): Response<Noticia>

    /** Actualiza una noticia mediante la ruta móvil protegida por Sanctum. */
    @Multipart
    @Headers("Accept: application/json")
    @POST("v1/mobile/noticias/{id}")
    suspend fun actualizarNoticia(
        @Header("Authorization") token: String,
        @Path("id") id: Int,
        @Part("_method") method: RequestBody,
        @Part("titulo") titulo: RequestBody,
        @Part("resumen") resumen: RequestBody,
        @Part("contenido") contenido: RequestBody,
        @Part("categoria_global_id") categoriaId: RequestBody,
        @Part("estado_noticia") estado: RequestBody,
        @Part("fuente") fuente: RequestBody,
        @Part("url_fuente") urlFuente: RequestBody,
        @Part imagen: MultipartBody.Part?
    ): Response<Noticia>

    /** Elimina una noticia mediante la ruta móvil protegida por Sanctum. */
    @DELETE("v1/mobile/noticias/{id}")
    suspend fun eliminarNoticia(
        @Header("Authorization") token: String,
        @Path("id") id: Int
    ): Response<Unit>

    /** Obtiene los artículos de tienda sin ejecutar compras ni modificar registros. */
    @GET("v1/items")
    suspend fun obtenerItemsTienda(): Response<List<TiendaItem>>

    /** Obtiene las zonas configuradas, necesarias para asignar el punto de recolección. */
    @GET("v1/zonas")
    suspend fun obtenerZonas(): Response<List<Zona>>

    /** Obtiene las categorías que exige el registro de noticias en Laravel. */
    @GET("v1/categorias-globales")
    suspend fun obtenerCategoriasGlobales(): Response<List<CategoriaGlobal>>

    /** Recupera los recursos educativos registrados para la sección de manualidades. */
    @GET("v1/contenidos")
    suspend fun obtenerContenidosEducativos(): Response<List<ContenidoEducativo>>

    /** Crea un recurso educativo con la validación del controlador existente. */
    @Headers("Accept: application/json")
    @POST("v1/contenidos")
    suspend fun crearContenidoEducativo(
        @Body request: ContenidoEducativoRequest
    ): Response<ContenidoEducativo>

    /** Actualiza un recurso educativo existente. */
    @Headers("Accept: application/json")
    @PUT("v1/contenidos/{id}")
    suspend fun actualizarContenidoEducativo(
        @Path("id") id: Int,
        @Body request: ContenidoEducativoRequest
    ): Response<ContenidoEducativo>

    /** Elimina un recurso educativo existente. */
    @DELETE("v1/contenidos/{id}")
    suspend fun eliminarContenidoEducativo(
        @Path("id") id: Int
    ): Response<Unit>
}
