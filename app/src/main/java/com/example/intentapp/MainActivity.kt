package com.example.intentapp

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.inputmethod.EditorInfo
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.intentapp.databinding.ActivityMainBinding
import com.example.intentapp.home.HomeActivity
import com.example.intentapp.login.LoginValidator
import com.example.intentapp.login.LoginViewModel
import com.example.intentapp.login.LoginWindowLayout
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding
    private var openingHome = false
    private val viewModel: LoginViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.DKGRAY),
        )
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        LoginWindowLayout(binding).attach()
        setUpForm()
        observeLogin()
    }

    private fun setUpForm() = with(binding) {
        ViewCompat.setAccessibilityHeading(loginTitle, true)
        usernameInput.doAfterTextChanged {
            usernameLayout.error = null
            usernameLayout.isErrorEnabled = false
            loginStatus.isVisible = false
            viewModel.clearError()
        }
        passwordInput.doAfterTextChanged {
            passwordLayout.error = null
            passwordLayout.isErrorEnabled = false
            loginStatus.isVisible = false
            viewModel.clearError()
        }
        loginButton.setOnClickListener { submitForm() }
        passwordInput.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                submitForm()
                true
            } else {
                false
            }
        }
    }

    private fun submitForm() = with(binding) {
        if (openingHome || viewModel.state.value.isLoading) return@with
        val validation = LoginValidator.validate(usernameInput.text, passwordInput.text)
        usernameLayout.error = if (validation.usernameMissing) getString(R.string.login_username_required) else null
        usernameLayout.isErrorEnabled = validation.usernameMissing
        passwordLayout.error = if (validation.passwordMissing) getString(R.string.login_password_required) else null
        passwordLayout.isErrorEnabled = validation.passwordMissing
        loginStatus.isVisible = false

        if (!validation.isValid) {
            val invalidField = if (validation.usernameMissing) usernameInput else passwordInput
            invalidField.requestFocus()
            invalidField.post { invalidField.requestRectangleOnScreen(android.graphics.Rect(0, 0, invalidField.width, invalidField.height), false) }
            return@with
        }

        WindowInsetsControllerCompat(window, root).hide(WindowInsetsCompat.Type.ime())
        viewModel.login(usernameInput.text.toString(), passwordInput.text.toString())
    }

    private fun observeLogin() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.state.collect { state ->
                    with(binding) {
                        loginButton.isEnabled = !state.isLoading && !state.isAuthenticated
                        usernameInput.isEnabled = !state.isLoading
                        passwordInput.isEnabled = !state.isLoading
                        loginButton.setText(if (state.isLoading) R.string.login_loading else R.string.login_action)
                        loginStatus.text = state.error
                        loginStatus.isVisible = state.error != null
                        if (state.error != null) {
                            loginStatus.post {
                                loginStatus.requestRectangleOnScreen(
                                    android.graphics.Rect(0, 0, loginStatus.width, loginStatus.height), false,
                                )
                            }
                        }
                        if (state.isAuthenticated && !openingHome) {
                            openingHome = true
                            passwordInput.text?.clear()
                            startActivity(Intent(this@MainActivity, HomeActivity::class.java).apply {
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                            })
                            finish()
                        }
                    }
                }
            }
        }
    }
}
