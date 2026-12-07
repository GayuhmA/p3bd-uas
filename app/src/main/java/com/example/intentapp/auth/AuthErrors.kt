package com.example.intentapp.auth

import android.content.Context
import com.example.intentapp.R
import java.io.IOException
import java.net.SocketTimeoutException

fun Throwable.authMessage(context: Context): String = when (this) {
    is ForbiddenRoleException -> message?.takeIf { it.isNotBlank() } ?: context.getString(R.string.auth_role_forbidden)
    is AuthApiException -> when {
        status == 429 -> context.getString(R.string.auth_rate_limited)
        status >= 500 -> context.getString(R.string.auth_server_error)
        status == 401 -> context.getString(R.string.login_invalid_credentials)
        else -> message?.takeIf { it.isNotBlank() } ?: context.getString(R.string.auth_request_failed)
    }
    is SocketTimeoutException -> context.getString(R.string.auth_timeout)
    is IOException -> context.getString(R.string.auth_network_error)
    else -> context.getString(R.string.auth_response_error)
}
