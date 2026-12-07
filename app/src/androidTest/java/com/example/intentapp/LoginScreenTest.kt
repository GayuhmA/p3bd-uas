package com.example.intentapp

import android.text.method.PasswordTransformationMethod
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.Espresso.pressBackUnconditionally
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.closeSoftKeyboard
import androidx.test.espresso.action.ViewActions.replaceText
import androidx.test.espresso.action.ViewActions.scrollTo
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isDescendantOfA
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import org.hamcrest.Matchers.allOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.Before
import org.junit.After
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import com.example.intentapp.auth.AuthApiException
import com.example.intentapp.auth.AuthRepository
import com.example.intentapp.auth.AuthService
import com.example.intentapp.auth.LoginSession
import com.example.intentapp.auth.SessionStore
import com.example.intentapp.profile.ProfileActivity
import java.io.IOException
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LoginScreenTest {
    private val application = ApplicationProvider.getApplicationContext<IntentApplication>()
    private lateinit var originalRepository: AuthRepository
    private lateinit var service: FixtureAuthService
    private lateinit var session: SessionStore

    @Before fun useIsolatedTestService() {
        originalRepository = application.authRepository
        service = FixtureAuthService()
        session = object : SessionStore { override var token: String? = null }
        application.authRepository = AuthRepository(service, session)
    }

    @After fun restoreApplication() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            val monitor = ActivityLifecycleMonitorRegistry.getInstance()
            listOf(Stage.RESUMED, Stage.STARTED, Stage.STOPPED).forEach { stage ->
                monitor.getActivitiesInStage(stage).toList().forEach { it.finish() }
            }
        }
        application.authRepository = originalRepository
    }

    @Test fun emptySubmissionShowsErrorsAndEditingClearsThem() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            onView(withId(R.id.login_button)).perform(scrollTo(), click())
            scenario.onActivity { activity ->
                assertEquals(activity.getString(R.string.login_username_required),
                    activity.findViewById<TextInputLayout>(R.id.username_layout).error)
                assertEquals(activity.getString(R.string.login_password_required),
                    activity.findViewById<TextInputLayout>(R.id.password_layout).error)
            }
            onView(withId(R.id.username_input)).perform(replaceText("user"), closeSoftKeyboard())
            scenario.onActivity { activity ->
                assertFalse(activity.findViewById<TextInputLayout>(R.id.username_layout).isErrorEnabled)
            }
        }
    }

    @Test fun passwordVisibilityTogglePreservesTheEnteredPassword() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            onView(withId(R.id.password_input)).perform(scrollTo(), replaceText("test password"), closeSoftKeyboard())
            scenario.onActivity { activity ->
                assertTrue(activity.findViewById<TextInputEditText>(R.id.password_input)
                    .transformationMethod is PasswordTransformationMethod)
            }
            onView(allOf(withId(com.google.android.material.R.id.text_input_end_icon),
                isDescendantOfA(withId(R.id.password_layout)))).perform(click())
            scenario.onActivity { activity ->
                val password = activity.findViewById<TextInputEditText>(R.id.password_input)
                assertFalse(password.transformationMethod is PasswordTransformationMethod)
                assertEquals("test password", password.text.toString())
            }
        }
    }

    @Test fun recreationRestoresUsernameButDoesNotPersistPassword() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            onView(withId(R.id.username_input)).perform(replaceText("user"))
            onView(withId(R.id.password_input)).perform(replaceText("secret"), closeSoftKeyboard())
            scenario.recreate()
            onView(withId(R.id.username_input)).check(matches(withText("user")))
            onView(withId(R.id.password_input)).check(matches(withText("")))
        }
    }

    @Test fun incorrectCredentialsStayOnLoginAndShowError() {
        service.loginError = AuthApiException(401, "Username atau password salah.")
        ActivityScenario.launch(MainActivity::class.java).use {
            onView(withId(R.id.username_input)).perform(replaceText("user"))
            onView(withId(R.id.password_input)).perform(replaceText("secret"), closeSoftKeyboard())
            onView(withId(R.id.login_button)).perform(scrollTo(), click())
            onView(withId(R.id.login_status)).check(matches(allOf(isDisplayed(), withText(R.string.login_invalid_credentials))))
        }
    }

    @Test fun successfulBackendResponseOpensHome() {
        ActivityScenario.launch(MainActivity::class.java).use {
            onView(withId(R.id.username_input)).perform(scrollTo(), replaceText("user"))
            onView(withId(R.id.password_input)).perform(scrollTo(), replaceText("fixture-password"), closeSoftKeyboard())
            onView(withId(R.id.login_button)).perform(scrollTo(), click())
            try {
                onView(withId(R.id.home_brand)).check(matches(allOf(isDisplayed(), withText(R.string.home_brand))))
            } finally {
                pressBackUnconditionally()
            }
        }
    }

    @Test fun savedSessionIsVerifiedBeforeOpeningHome() {
        session.token = "saved-token"
        ActivityScenario.launch(MainActivity::class.java).use {
            onView(withId(R.id.home_brand)).check(matches(isDisplayed()))
            assertEquals("saved-token", service.profileToken)
            pressBackUnconditionally()
        }
    }

    @Test fun profileShowsBackendNameAndLogoutReturnsToLogin() {
        session.token = "saved-token"
        ActivityScenario.launch(ProfileActivity::class.java).use {
            onView(withId(R.id.profile_name)).check(matches(withText("Nama dari API pengujian")))
            onView(withId(R.id.logout_button)).perform(scrollTo(), click())
            onView(withId(R.id.login_title)).check(matches(isDisplayed()))
            assertEquals("saved-token", service.logoutToken)
            assertFalse(application.authRepository.hasSession)
        }
    }

    @Test fun expiredSessionReturnsToLogin() {
        session.token = "expired-token"
        service.profileError = AuthApiException(401, "Unauthenticated.")
        ActivityScenario.launch(ProfileActivity::class.java).use {
            onView(withId(R.id.login_title)).check(matches(isDisplayed()))
            assertFalse(application.authRepository.hasSession)
        }
    }

    @Test fun networkFailureShowsRetryAndStillAllowsLogout() {
        session.token = "saved-token"
        service.profileError = IOException("offline")
        service.logoutError = IOException("offline")
        ActivityScenario.launch(ProfileActivity::class.java).use {
            onView(withId(R.id.profile_status)).check(matches(withText(R.string.auth_network_error)))
            onView(withId(R.id.profile_retry)).check(matches(isDisplayed()))
            onView(withId(R.id.logout_button)).perform(scrollTo(), click())
            onView(withId(R.id.login_title)).check(matches(isDisplayed()))
            assertFalse(application.authRepository.hasSession)
        }
    }

    // Fixtures are installed only by instrumentation; the application always uses RemoteAuthService.
    private class FixtureAuthService : AuthService {
        var loginError: Exception? = null
        var profileError: Exception? = null
        var logoutError: Exception? = null
        var profileToken: String? = null
        var logoutToken: String? = null

        override suspend fun login(username: String, password: String): LoginSession {
            loginError?.let { throw it }
            return LoginSession("fixture-token", "Nama dari API pengujian")
        }

        override suspend fun profile(token: String): String {
            profileToken = token
            profileError?.let { throw it }
            return "Nama dari API pengujian"
        }

        override suspend fun logout(token: String) {
            logoutToken = token
            logoutError?.let { throw it }
        }
    }

}
