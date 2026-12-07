package com.example.intentapp.auth

import android.app.Activity
import android.content.Intent
import com.example.intentapp.MainActivity

fun Activity.openLogin() {
    startActivity(Intent(this, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
    })
    finish()
}
