package com.example.intentapp.auth

import android.content.Context

interface SessionStore {
    var token: String?
}

class PreferencesSessionStore(context: Context) : SessionStore {
    private val preferences = context.applicationContext.getSharedPreferences("auth_session", Context.MODE_PRIVATE)

    override var token: String?
        get() = preferences.getString("token", null)
        set(value) {
            preferences.edit().apply {
                if (value == null) remove("token") else putString("token", value)
            }.apply()
        }
}
