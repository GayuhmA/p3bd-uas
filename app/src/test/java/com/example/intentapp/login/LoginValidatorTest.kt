package com.example.intentapp.login

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LoginValidatorTest {
    @Test fun `missing credentials mark both fields`() {
        val result = LoginValidator.validate(null, null)
        assertTrue(result.usernameMissing)
        assertTrue(result.passwordMissing)
        assertFalse(result.isValid)
    }

    @Test fun `whitespace username is rejected`() {
        assertTrue(LoginValidator.validate("  \t", "secret").usernameMissing)
    }

    @Test fun `password spaces are preserved as meaningful characters`() {
        assertTrue(LoginValidator.validate("user", "  ").isValid)
    }

    @Test fun `valid username with empty password marks only password`() {
        val result = LoginValidator.validate("user", "")
        assertFalse(result.usernameMissing)
        assertTrue(result.passwordMissing)
    }
}
