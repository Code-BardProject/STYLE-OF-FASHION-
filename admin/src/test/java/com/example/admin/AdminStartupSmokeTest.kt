package com.example.admin

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.admin.auth.AuthScreen
import com.example.admin.i18n.AdminLanguage
import com.example.admin.i18n.LocalAdminStrings
import com.example.admin.i18n.adminStringsFor
import com.example.admin.notifications.AdminNotificationHelper
import com.example.admin.ui.theme.KronaTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AdminStartupSmokeTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `firebase config and admin notification channel initialize cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertTrue(context.getString(R.string.default_web_client_id).isNotBlank())
        assertTrue(context.getString(R.string.firestore_database_id).isNotBlank())
        assertTrue(context.getString(R.string.google_app_id).isNotBlank())
        assertEquals("gen-lang-client-0810010808", context.getString(R.string.project_id))
        AdminNotificationHelper.ensureChannel(context)
    }

    @Test
    fun `all admin localization languages instantiate without ClassFormatError`() {
        AdminLanguage.entries.forEach { lang ->
            val s = adminStringsFor(lang)
            assertTrue(s.authGoogleBtn.isNotBlank())
            assertTrue(s.authOrEmail.isNotBlank())
            assertTrue(!s.authSecurityFooter.contains("Firebase", ignoreCase = true))
        }
    }

    @Test
    fun `admin auth screen renders google button and email form without crashing`() {
        composeRule.setContent {
            CompositionLocalProvider(LocalAdminStrings provides adminStringsFor(AdminLanguage.RU)) {
                KronaTheme(darkTheme = false) {
                    AuthScreen(
                        onAuthSuccess = {},
                        currentLanguage = AdminLanguage.RU,
                        enableAutoSignIn = false
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("google_sign_in_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("admin_auth_email_input").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("admin_auth_password_input").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("admin_email_auth_submit_button").performScrollTo().assertIsDisplayed()
    }
}
