package com.example.intentapp.login

import android.graphics.Rect
import android.view.ViewGroup
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsAnimationCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.doOnLayout
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePadding
import com.example.intentapp.databinding.ActivityMainBinding

/** Resizes the scroll viewport above the IME and reveals the complete focused field. */
internal class LoginWindowLayout(private val binding: ActivityMainBinding) {
    private var keyboardVisible = false
    private var topInset = 0

    fun attach() = with(binding) {
        val panelBottomPadding = loginPanel.paddingBottom
        ViewCompat.setOnApplyWindowInsetsListener(root) { _, insets ->
            val safeArea = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout(),
            )
            val keyboard = insets.getInsets(WindowInsetsCompat.Type.ime())
            val keyboardWasVisible = keyboardVisible
            keyboardVisible = insets.isVisible(WindowInsetsCompat.Type.ime())
            topInset = safeArea.top

            // A real viewport boundary keeps both drawing and focus scrolling above the IME.
            // Bottom padding alone leaves the scroll view's visible bounds behind the keyboard.
            val topMargin = if (keyboardVisible) safeArea.top else 0
            val bottomMargin = if (keyboardVisible) keyboard.bottom else 0
            val params = loginScroll.layoutParams as ViewGroup.MarginLayoutParams
            if (params.topMargin != topMargin || params.bottomMargin != bottomMargin) {
                loginScroll.updateLayoutParams<ViewGroup.MarginLayoutParams> {
                    this.topMargin = topMargin
                    this.bottomMargin = bottomMargin
                }
            }
            loginScroll.updatePadding(left = safeArea.left, right = safeArea.right)
            loginPanel.updatePadding(
                bottom = panelBottomPadding + if (keyboardVisible) 0 else safeArea.bottom,
            )
            updateHeaderHeight()
            loginScroll.doOnLayout {
                if (keyboardVisible) revealFocusedField()
                else if (keyboardWasVisible) loginScroll.scrollTo(0, 0)
            }
            insets
        }

        ViewCompat.setWindowInsetsAnimationCallback(root,
            object : WindowInsetsAnimationCompat.Callback(DISPATCH_MODE_CONTINUE_ON_SUBTREE) {
                override fun onProgress(
                    insets: WindowInsetsCompat,
                    runningAnimations: MutableList<WindowInsetsAnimationCompat>,
                ): WindowInsetsCompat = insets

                override fun onEnd(animation: WindowInsetsAnimationCompat) {
                    if (keyboardVisible) revealFocusedField()
                }
            },
        )
        // Moving from username to password does not necessarily dispatch new IME insets.
        listOf(usernameInput, passwordInput).forEach { field ->
            field.setOnFocusChangeListener { _, hasFocus ->
                if (hasFocus && keyboardVisible) loginScroll.post { revealFocusedField() }
            }
        }
        root.addOnLayoutChangeListener { _, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom ->
            if (right - left != oldRight - oldLeft || bottom - top != oldBottom - oldTop) {
                updateHeaderHeight()
            }
        }
        root.doOnLayout { updateHeaderHeight() }
        ViewCompat.requestApplyInsets(root)
    }

    private fun revealFocusedField() = with(binding) {
        val field = when {
            usernameInput.hasFocus() -> usernameLayout
            passwordInput.hasFocus() -> passwordLayout
            else -> return@with
        }
        val bounds = Rect(0, -dp(24), field.width, field.height + dp(16))
        loginScroll.offsetDescendantRectToMyCoords(field, bounds)
        val viewportTop = loginScroll.scrollY
        val viewportBottom = viewportTop + loginScroll.height
        val delta = when {
            bounds.bottom > viewportBottom -> bounds.bottom - viewportBottom
            bounds.top < viewportTop -> bounds.top - viewportTop
            else -> 0
        }
        if (delta != 0) loginScroll.scrollBy(0, delta)
    }

    private fun updateHeaderHeight() = with(binding) {
        if (root.height == 0) return@with
        val availableWidth = root.width - loginScroll.paddingLeft - loginScroll.paddingRight
        val heroHeight = when {
            keyboardVisible -> dp(12)
            availableWidth > root.height -> maxOf(dp(96), topInset + dp(24))
            else -> minOf(
                (root.height * 0.45f).toInt(),
                (availableWidth * 1.08f).toInt(),
                dp(440),
            ).coerceAtLeast(topInset + dp(48))
        }
        if (loginHeader.layoutParams.height != heroHeight) {
            loginHeader.updateLayoutParams { height = heroHeight }
        }
    }

    private fun dp(value: Int): Int = (value * binding.root.resources.displayMetrics.density).toInt()
}
