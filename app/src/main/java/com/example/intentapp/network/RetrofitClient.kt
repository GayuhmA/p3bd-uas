package com.example.intentapp.network

import com.google.gson.GsonBuilder
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitClient {

    private const val BASE_URL = "https://pad-1-backend.wasmer.app/"
    private const val TIMEOUT_SECONDS = 15L

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    }

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .readTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .writeTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .addInterceptor(loggingInterceptor)
        .build()

    private val gson = GsonBuilder()
        .serializeNulls()
        .create()

    private val retrofit = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(GsonConverterFactory.create(gson))
        .build()

    val authApiService: AuthApiService = retrofit.create(AuthApiService::class.java)
    val homeApiService: HomeApiService = retrofit.create(HomeApiService::class.java)
    val lombaApiService: LombaApiService = retrofit.create(LombaApiService::class.java)
    val iuranApiService: IuranApiService = retrofit.create(IuranApiService::class.java)
    val historiApiService: HistoriApiService = retrofit.create(HistoriApiService::class.java)
    val profileApiService: ProfileApiService = retrofit.create(ProfileApiService::class.java)
}

