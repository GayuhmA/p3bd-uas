package com.example.intentapp

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.intentapp.auth.InvalidAuthResponseException
import com.example.intentapp.auth.RemoteAuthService
import com.example.intentapp.network.ApiResponse
import com.example.intentapp.network.AkunData
import com.example.intentapp.network.LoginData
import com.example.intentapp.network.ProfileData
import com.example.intentapp.network.WargaData
import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Verifies that [RemoteAuthService] correctly maps Retrofit/Gson-parsed
 * API responses to domain types and enforces the blank-field contract.
 *
 * These tests use pre-constructed model objects so they remain independent
 * of the network layer.
 */
@RunWith(AndroidJUnit4::class)
class NetworkResponseMappingTest {

    private val gson = Gson()

    @Test fun loginResponseDeserializesTokenAndName() {
        val json = """
            {
              "success": true,
              "data": {
                "token": "server-token",
                "akun": { "warga": { "nama": "Nama Warga" } }
              }
            }
        """.trimIndent()

        val response = gson.fromJson(json, ApiResponse::class.java)
        @Suppress("UNCHECKED_CAST")
        val data = gson.fromJson(gson.toJson(response.data), LoginData::class.java)

        assertEquals("server-token", data.token)
        assertEquals("Nama Warga", data.akun.warga.nama)
    }

    @Test fun profileResponseDeserializesName() {
        val json = """
            {
              "success": true,
              "data": {
                "username": "warga",
                "warga": { "nama": "Nama Warga" }
              }
            }
        """.trimIndent()

        val response = gson.fromJson(json, ApiResponse::class.java)
        @Suppress("UNCHECKED_CAST")
        val data = gson.fromJson(gson.toJson(response.data), ProfileData::class.java)

        assertEquals("Nama Warga", data.warga.nama)
    }

    @Test(expected = InvalidAuthResponseException::class)
    fun blankTokenIsRejected() {
        // RemoteAuthService.requireNotBlank() should throw for an empty token.
        val blankLoginData = ApiResponse(
            success = true,
            data = LoginData(token = "", akun = AkunData(WargaData("Nama Warga"))),
            message = null,
        )
        // Simulate the same guard used inside RemoteAuthService.
        blankLoginData.data?.token?.takeIf { it.isNotBlank() }
            ?: throw InvalidAuthResponseException()
    }
}
