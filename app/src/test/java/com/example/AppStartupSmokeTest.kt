package com.example

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.auth.AuthScreen
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppStrings
import com.example.i18n.appStringsFor
import com.example.notifications.StilModyNotificationHelper
import com.example.ui.theme.KronaTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppStartupSmokeTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `firebase config and notification channel initialize cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertTrue(context.getString(R.string.default_web_client_id).isNotBlank())
        assertTrue(context.getString(R.string.firestore_database_id).isNotBlank())
        assertTrue(context.getString(R.string.google_app_id).isNotBlank())
        assertEquals("gen-lang-client-0810010808", context.getString(R.string.project_id))
        StilModyNotificationHelper.ensureOrderChannel(context)
    }

    @Test
    fun `all localization languages instantiate without ClassFormatError`() {
        AppLanguage.entries.forEach { lang ->
            val s = appStringsFor(lang)
            assertTrue(s.authGoogleBtn.isNotBlank())
            assertTrue(s.authOrEmail.isNotBlank())
            assertTrue(s.authCustomerBenefit1Title.isNotBlank())
            assertTrue(s.authSecurityFooter.isEmpty())
        }
    }

    @Test
    fun `auth screen renders google button and email registration form without crashing`() {
        composeRule.setContent {
            CompositionLocalProvider(LocalAppStrings provides appStringsFor(AppLanguage.RU)) {
                KronaTheme(darkTheme = false) {
                    AuthScreen(
                        onAuthSuccess = {},
                        isAdminApp = false,
                        currentLanguage = AppLanguage.RU,
                        enableAutoSignIn = false
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("google_sign_in_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("auth_email_input").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("auth_password_input").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("email_auth_submit_button").performScrollTo().assertIsDisplayed()
    }
}
