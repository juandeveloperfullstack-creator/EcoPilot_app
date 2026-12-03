package com.example.ecopilot.network

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import okhttp3.OkHttpClient

object RetrofitClient {
    // El teléfono y el equipo XAMPP deben estar conectados a la misma red local.
    private const val BASE_URL = "http://192.168.18.28/"

    val apiService: ApiService by lazy {
        // El encabezado Host permite que Apache seleccione el virtual host de Laravel.
        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val request = chain.request()
                    .newBuilder()
                    .header("Host", "api.ecopilot.test")
                    .build()
                chain.proceed(request)
            }
            .build()

        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)
    }
}