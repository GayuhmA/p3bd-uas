package com.example.intentapp

import android.app.Application
import com.example.intentapp.auth.AuthRepository
import com.example.intentapp.auth.PreferencesSessionStore
import com.example.intentapp.auth.RemoteAuthService
import com.example.intentapp.network.RetrofitClient

class IntentApplication : Application() {
    lateinit var authRepository: AuthRepository

    override fun onCreate() {
        super.onCreate()
        authRepository = AuthRepository(
            service = RemoteAuthService(RetrofitClient.authApiService),
            session = PreferencesSessionStore(this),
        )
    }
}
