package com.lumisort.admin

import android.content.Context
import android.net.Uri
import android.webkit.WebResourceRequest
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WebAdminParityTest {

  private fun readBundledHtml(context: Context): String =
    context.assets.open(WebAdminConfig.ADMIN_PANEL_ASSET).bufferedReader(Charsets.UTF_8).use { it.readText() }

  @Test
  fun bundledAsset_containsExactAll19TabsInOrder() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val html = readBundledHtml(context)
    val expectedTabs =
      listOf(
        "website-admin",
        "publish-apk",
        "dashboard",
        "new-update",
        "live-now",
        "ad-earnings",
        "players",
        "coins",
        "reports-bans",
        "notifications",
        "auto-posting",
        "downloads",
        "referral-system",
        "download-locations",
        "download-country",
        "most-viewed",
        "level-manage",
        "game-controls",
        "profile",
      )
    var lastIdx = -1
    for (tab in expectedTabs) {
      val marker = "data-tab=\"$tab\""
      val idx = html.indexOf(marker)
      assertTrue("Missing tab $tab in bundled Web Admin HTML", idx >= 0)
      assertTrue("Tab $tab is out of order in bundled Web Admin HTML", idx > lastIdx)
      lastIdx = idx
      assertTrue("Missing section tab-$tab in bundled Web Admin HTML", html.contains("id=\"tab-$tab\""))
    }
  }

  @Test
  fun bundledAsset_containsExactLoginAndBridgeAndFirebaseConfig() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val html = readBundledHtml(context)

    // Login door, empty/wrong/hint flows, dots, eye toggle, hidden recovery dot
    val requiredMarkers =
      listOf(
        "id=\"loginGate\"",
        "id=\"firstTimeGmailBtn\"",
        "id=\"passwordGate\"",
        "id=\"pwForm\"",
        "id=\"pwInput\"",
        "id=\"pwSubmitBtn\"",
        "id=\"pwError\"",
        "id=\"openHintWrap\"",
        "id=\"openHintBtn\"",
        "id=\"hintUnlockForm\"",
        "id=\"hintUnlockInput\"",
        "id=\"openRecoveryDot2\"",
        "id=\"recoveryModal\"",
        "id=\"googleSignInBtn\"",
        "class=\"eye-toggle-btn\"",
        "class=\"input masked-input\"",
        "class=\"auth-card\"",
        ">A.M</div>",
        "<h1 id=\"pwGateTitle\">Lumi Sort</h1>",
        "<label id=\"pwInputLabel\" for=\"pwInput\">Enter Your Password</label>",
        "placeholder=\"Enter Your Password\"",
        "btnEl.innerHTML = visible ? EYE_OPEN_SVG : EYE_OFF_SVG;",
        "\"Wrong Password\"",
        "\"Wrong Hint\"",
        "Open Hint",
        // Profile > Change Password & Hint flow (no Gmail re-auth prompt)
        "id=\"currentPwDisplay\"",
        "data-target=\"currentPwDisplay\"",
        "id=\"openNewPwFieldsBtn\"",
        ">Create New Password</button>",
        "id=\"newPwInput\"",
        "id=\"newPwConfirmInput\"",
        "id=\"currentHintDisplay\"",
        "data-target=\"currentHintDisplay\"",
        "id=\"openNewHintFieldsBtn\"",
        ">Create New Hint</button>",
        "id=\"newHintInput\"",
        "id=\"newHintConfirmInput\"",
        "New Password and Confirm Password do not match. Nothing was saved.",
        "New Hint and Confirm Hint do not match. Nothing was saved.",
        "sessionCurrentPassword",
        // Key features must stay present
        "id=\"extra_glass_enabled\"",
        "id=\"store_enabled\"",
        "id=\"store_discount_percent\"",
        "id=\"adminTargetLevelInput\"",
        // Notification subscribed count + 0-subscriber warning + exact target proof + Downloads Uninstall card
        "id=\"oneSignalSubCountBox\"",
        "id=\"oneSignalSendingToText\"",
        "id=\"oneSignalLastSendResult\"",
        "id=\"oneSignalZeroSubWarn\"",
        "included_segments: [\"Subscribed Users\"]",
        "id=\"dlUninstallCount\"",
        "Uninstall Your App",
        "Downloaded Today",
        "Total Unique Downloads",
        "fetchOneSignalAppStats",
        "window.__onOneSignalStatsResult",
        // Exact Firebase config from Web
        context.getString(R.string.firebase_api_key),
        context.getString(R.string.firebase_auth_domain),
        context.getString(R.string.firebase_project_id),
        context.getString(R.string.firebase_storage_bucket),
        context.getString(R.string.firebase_messaging_sender_id),
        context.getString(R.string.firebase_app_id),
        context.getString(R.string.firestore_database_id),
        // Android WebView bridge hooks
        "window.AndroidAdminBridge",
        "window.__onAndroidOAuthResult",
        "window.__onOneSignalPushResult",
        "signInWithCredential",
        "reauthenticateWithCredential",
        "sendOneSignalViaAndroidBridge",
        "v1.4.4",
      )
    for (marker in requiredMarkers) {
      assertTrue("Missing marker in bundled Web Admin HTML: $marker", html.contains(marker))
    }
    assertFalse("Must NOT send to Total Subscriptions segment", html.contains("Total Subscriptions"))
    assertFalse("Must NOT target included_player_ids", html.contains("included_player_ids"))
    assertFalse("Must NOT target include_player_ids", html.contains("include_player_ids"))
    assertFalse("Old A.N text must be completely replaced by A.M", html.contains("A.N"))
    assertFalse("Visible Forgot Password text must not exist in login gate", html.contains("Forgot password?"))
    assertFalse("Profile Change Password must not ask Gmail re-auth", html.contains("id=\"verifyGmailForPwBtn\""))
    assertFalse("Old Admin Password label must be replaced", html.contains(">Admin Password</label>"))
    assertFalse("Old placeholder must be replaced", html.contains("placeholder=\"Enter admin password\""))
    assertFalse("Password gate must not keep LS badge", html.contains("<section id=\"passwordGate\" class=\"auth-shell hidden\">\n    <div class=\"auth-card\" style=\"max-width:380px;\">\n      <div class=\"brand-icon\" style=\"width:48px;height:48px;border-radius:14px;font-size:17px;\">LS</div>"))
  }

  @Test
  fun webAdminConfig_urlFiltering_andInterceptAsset_workCorrectly() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    assertTrue(WebAdminConfig.isBundledAdminPanelUrl(Uri.parse(WebAdminConfig.ADMIN_PANEL_URL)))
    assertTrue(WebAdminConfig.isBundledAdminPanelUrl(Uri.parse("https://sarkarlepika888-debug.github.io/Lumi-Sort-apk/admin/index.html#dashboard")))
    assertTrue(WebAdminConfig.isBundledAdminPanelUrl(Uri.parse("https://sarkarlepika888-debug.github.io/Lumi-Sort-apk/admin/")))
    assertFalse(WebAdminConfig.isBundledAdminPanelUrl(Uri.parse("http://sarkarlepika888-debug.github.io/Lumi-Sort-apk/admin/index.html")))
    assertFalse(WebAdminConfig.isBundledAdminPanelUrl(Uri.parse("https://evil.example/Lumi-Sort-apk/admin/index.html")))
    assertFalse(WebAdminConfig.isBundledAdminPanelUrl(Uri.parse("https://sarkarlepika888-debug.github.io/Lumi-Sort-apk/admin/app-auth.html")))

    assertTrue(WebAdminConfig.isSafeExternalUrl(Uri.parse("https://example.com")))
    assertTrue(WebAdminConfig.isSafeExternalUrl(Uri.parse("mailto:test@example.com")))
    assertFalse(WebAdminConfig.isSafeExternalUrl(Uri.parse("javascript:alert(1)")))
    assertFalse(WebAdminConfig.isSafeExternalUrl(Uri.parse("file:///etc/passwd")))
    assertFalse(WebAdminConfig.isSafeExternalUrl(Uri.parse("content://media/external")))

    val req =
      object : WebResourceRequest {
        override fun getUrl(): Uri = Uri.parse(WebAdminConfig.ADMIN_PANEL_URL)
        override fun isForMainFrame(): Boolean = true
        override fun isRedirect(): Boolean = false
        override fun hasGesture(): Boolean = false
        override fun getMethod(): String = "GET"
        override fun getRequestHeaders(): MutableMap<String, String> = mutableMapOf()
      }
    val intercepted = WebAdminConfig.interceptBundledAsset(context, req)
    assertNotNull(intercepted)
    assertEquals("text/html", intercepted?.mimeType)
    assertEquals("UTF-8", intercepted?.encoding)
    assertEquals(200, intercepted?.statusCode)
    val body = intercepted?.data?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
    assertTrue(body.contains("id=\"passwordGate\""))

    val otherReq =
      object : WebResourceRequest {
        override fun getUrl(): Uri = Uri.parse("https://www.gstatic.com/firebasejs/11.1.0/firebase-app.js")
        override fun isForMainFrame(): Boolean = false
        override fun isRedirect(): Boolean = false
        override fun hasGesture(): Boolean = false
        override fun getMethod(): String = "GET"
        override fun getRequestHeaders(): MutableMap<String, String> = mutableMapOf()
      }
    assertNull(WebAdminConfig.interceptBundledAsset(context, otherReq))
  }

  @Test
  fun webAdminConfig_bridgeHelpers_sanitizeAndEscapeSafely() {
    assertEquals("signin", WebAdminConfig.sanitizeOAuthMode(null))
    assertEquals("signin", WebAdminConfig.sanitizeOAuthMode("unknown"))
    assertEquals("reauth", WebAdminConfig.sanitizeOAuthMode(" REAUTH "))
    assertEquals("switch", WebAdminConfig.sanitizeOAuthMode("switch"))

    assertTrue(WebAdminConfig.isValidRequestId("os_173545_1"))
    assertFalse(WebAdminConfig.isValidRequestId("bad');alert(1);//"))
    assertFalse(WebAdminConfig.isValidRequestId(""))

    assertEquals("Key os_v2_abc", WebAdminConfig.buildOneSignalAuthHeader("os_v2_abc"))
    assertEquals("Basic legacy123", WebAdminConfig.buildOneSignalAuthHeader("legacy123"))
    assertEquals("Key already_prefixed", WebAdminConfig.buildOneSignalAuthHeader("Key already_prefixed"))

    val cb = WebAdminConfig.buildOneSignalCallbackScript("os_1", 200, "{\"ok\":\"a\nb\"}", "")
    assertTrue(cb.contains("window.__onOneSignalPushResult"))
    assertTrue(cb.contains("\\n"))

    assertTrue(WebAdminConfig.isValidOneSignalAppId("c4028b6e-6036-4e89-b368-ba85ce21aeca"))
    assertFalse(WebAdminConfig.isValidOneSignalAppId("not-a-uuid/../../secret"))
    val statsCb = WebAdminConfig.buildOneSignalStatsCallbackScript("oss_1", 200, "{\"players\":5,\"messageable_players\":3}", "")
    assertTrue(statsCb.contains("window.__onOneSignalStatsResult"))
    assertTrue(statsCb.contains("messageable_players"))

    val deliver = WebAdminConfig.buildOAuthDeliveryScript("{\"mode\":\"signin\"}")
    assertTrue(deliver.contains("__onAndroidOAuthResult"))
    assertTrue(deliver.contains("setTimeout"))
  }
}
