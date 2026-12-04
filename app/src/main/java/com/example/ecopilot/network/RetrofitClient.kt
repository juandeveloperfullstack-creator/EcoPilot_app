package com.example.ecopilot.network

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object RetrofitClient {
    // Usando `adb reverse tcp:8000 tcp:8000`, la app en el dispositivo/emulador accede a la API local en localhost:8000
    private const val BASE_URL = "http://127.0.0.1:8000/"

    val apiService: ApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)
    }
}
