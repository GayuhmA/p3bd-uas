package com.example.intentapp.login

/** Local presence checks only; credential verification belongs to the authentication service. */
object LoginValidator {
    fun validate(username: CharSequence?, password: CharSequence?): LoginValidation =
        LoginValidation(
            usernameMissing = username.isNullOrBlank(),
            // Do not trim passwords: spaces may be part of a valid credential.
            passwordMissing = password.isNullOrEmpty(),
        )
}

data class LoginValidation(
    val usernameMissing: Boolean,
    val passwordMissing: Boolean,
) {
    val isValid: Boolean get() = !usernameMissing && !passwordMissing
}
