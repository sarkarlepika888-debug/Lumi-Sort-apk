package com.lumisort.admin

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.json.JSONObject

object WebAdminConfig {
  const val ADMIN_PANEL_URL = "https://sarkarlepika888-debug.github.io/Lumi-Sort-apk/admin/index.html"
  const val ADMIN_PANEL_HOST = "sarkarlepika888-debug.github.io"
  const val ADMIN_PANEL_PATH = "/Lumi-Sort-apk/admin/index.html"
  const val ADMIN_PANEL_ASSET = "admin/index.html"
  const val BRIDGE_NAME = "AndroidAdminBridge"
  const val AUTH_PREFS_NAME = "admin_auth_prefs"
  const val KEY_PENDING_OAUTH_STATE = "pending_oauth_state"
  const val KEY_PENDING_OAUTH_MODE = "pending_oauth_mode"
  private const val ONESIGNAL_ENDPOINT = "https://api.onesignal.com/notifications"
  private const val ONESIGNAL_APP_STATS_BASE = "https://api.onesignal.com/apps/"
  private val REQ_ID_REGEX = Regex("^[A-Za-z0-9_-]{1,64}$")
  private val UUID_REGEX = Regex("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$")
  private val VALID_MODES = setOf("signin", "switch", "reauth")

  fun isBundledAdminPanelUrl(uri: Uri?): Boolean {
    if (uri == null) return false
    if (!"https".equals(uri.scheme, ignoreCase = true)) return false
    if (!ADMIN_PANEL_HOST.equals(uri.host, ignoreCase = true)) return false
    val path = uri.path.orEmpty()
    return path == ADMIN_PANEL_PATH || path == "/Lumi-Sort-apk/admin/"
  }

  fun isSafeExternalUrl(uri: Uri?): Boolean {
    if (uri == null) return false
    val scheme = uri.scheme?.lowercase(Locale.ROOT).orEmpty()
    return scheme == "https" || scheme == "http" || scheme == "mailto" || scheme == "tel"
  }

  fun sanitizeOAuthMode(raw: String?): String {
    val clean = raw?.trim()?.lowercase(Locale.ROOT).orEmpty()
    return if (clean in VALID_MODES) clean else "signin"
  }

  fun isValidRequestId(reqId: String?): Boolean =
    !reqId.isNullOrBlank() && REQ_ID_REGEX.matches(reqId)

  fun isValidOneSignalAppId(appId: String?): Boolean =
    !appId.isNullOrBlank() && UUID_REGEX.matches(appId.trim())

  fun buildOneSignalAuthHeader(rawKey: String): String {
    val clean = rawKey.trim()
    if (clean.startsWith("Key ", ignoreCase = true) || clean.startsWith("Basic ", ignoreCase = true)) {
      return clean
    }
    return if (clean.startsWith("os_v2_", ignoreCase = true)) "Key $clean" else "Basic $clean"
  }

  fun buildOAuthDeliveryScript(payloadJson: String): String =
    """
    (function deliver(p, tries) {
      if (typeof window.__onAndroidOAuthResult === "function") {
        window.__onAndroidOAuthResult(p);
      } else if (tries > 0) {
        setTimeout(function() { deliver(p, tries - 1); }, 150);
      }
    })($payloadJson, 60);
    """.trimIndent()

  fun buildOneSignalCallbackScript(reqId: String, status: Int, text: String, error: String): String {
    val qReq = JSONObject.quote(reqId)
    val qText = JSONObject.quote(text)
    val qErr = JSONObject.quote(error)
    return "window.__onOneSignalPushResult && window.__onOneSignalPushResult($qReq, $status, $qText, $qErr);"
  }

  fun buildOneSignalStatsCallbackScript(reqId: String, status: Int, text: String, error: String): String {
    val qReq = JSONObject.quote(reqId)
    val qText = JSONObject.quote(text)
    val qErr = JSONObject.quote(error)
    return "window.__onOneSignalStatsResult && window.__onOneSignalStatsResult($qReq, $status, $qText, $qErr);"
  }

  fun interceptBundledAsset(context: Context, request: WebResourceRequest?): WebResourceResponse? {
    val uri = request?.url ?: return null
    if (!"GET".equals(request.method, ignoreCase = true)) return null
    if (!isBundledAdminPanelUrl(uri)) return null
    return try {
      val headers =
        mapOf(
          "Cache-Control" to "no-store, no-cache, must-revalidate",
          "X-Content-Type-Options" to "nosniff",
        )
      WebResourceResponse(
        "text/html",
        "UTF-8",
        200,
        "OK",
        headers,
        context.assets.open(ADMIN_PANEL_ASSET),
      )
    } catch (_: Throwable) {
      null
    }
  }

  fun openExternalUri(activity: Activity, uri: Uri) {
    if (!isSafeExternalUrl(uri)) return
    try {
      val intent =
        Intent(Intent.ACTION_VIEW, uri).apply {
          addCategory(Intent.CATEGORY_BROWSABLE)
        }
      activity.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
      // Ignore if device has no handler for this external link.
    } catch (_: Throwable) {
      // Never crash on malformed links.
    }
  }

  fun performOneSignalPost(restApiKey: String, bodyJson: String): Triple<Int, String, String> {
    if (restApiKey.isBlank()) return Triple(0, "", "OneSignal REST API Key is missing.")
    var conn: HttpURLConnection? = null
    return try {
      conn =
        (URL(ONESIGNAL_ENDPOINT).openConnection() as HttpURLConnection).apply {
          requestMethod = "POST"
          connectTimeout = 12_000
          readTimeout = 20_000
          doOutput = true
          setRequestProperty("Content-Type", "application/json; charset=utf-8")
          setRequestProperty("Accept", "application/json")
          setRequestProperty("Authorization", buildOneSignalAuthHeader(restApiKey))
        }
      conn.outputStream.use { it.write(bodyJson.toByteArray(Charsets.UTF_8)) }
      val code = conn.responseCode
      val stream = if (code in 200..299) conn.inputStream else conn.errorStream
      val text =
        if (stream != null) {
          BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
        } else {
          ""
        }
      Triple(code, text, "")
    } catch (t: Throwable) {
      Triple(0, "", t.localizedMessage ?: "Network error while sending push.")
    } finally {
      conn?.disconnect()
    }
  }

  fun performOneSignalAppStatsGet(restApiKey: String, appId: String): Triple<Int, String, String> {
    val cleanId = appId.trim()
    if (!isValidOneSignalAppId(cleanId)) return Triple(0, "", "Invalid OneSignal App ID.")
    if (restApiKey.isBlank()) return Triple(0, "", "OneSignal REST API Key is missing.")
    var conn: HttpURLConnection? = null
    return try {
      conn =
        (URL("$ONESIGNAL_APP_STATS_BASE$cleanId").openConnection() as HttpURLConnection).apply {
          requestMethod = "GET"
          connectTimeout = 12_000
          readTimeout = 15_000
          setRequestProperty("Accept", "application/json")
          setRequestProperty("Authorization", buildOneSignalAuthHeader(restApiKey))
        }
      val code = conn.responseCode
      val stream = if (code in 200..299) conn.inputStream else conn.errorStream
      val text =
        if (stream != null) {
          BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
        } else {
          ""
        }
      Triple(code, text, "")
    } catch (t: Throwable) {
      Triple(0, "", t.localizedMessage ?: "Network error while checking OneSignal stats.")
    } finally {
      conn?.disconnect()
    }
  }
}

class AdminWebBridge(
  private val activity: Activity,
  private val webView: WebView,
  private val scope: CoroutineScope,
) {
  private val prefs =
    activity.getSharedPreferences(WebAdminConfig.AUTH_PREFS_NAME, Context.MODE_PRIVATE)

  @JavascriptInterface
  fun startGoogleSignIn(mode: String?) {
    val cleanMode = WebAdminConfig.sanitizeOAuthMode(mode)
    val state = AdminFirebase.generateOAuthState()
    prefs
      .edit()
      .putString(WebAdminConfig.KEY_PENDING_OAUTH_STATE, state)
      .putString(WebAdminConfig.KEY_PENDING_OAUTH_MODE, cleanMode)
      .apply()
    activity.runOnUiThread {
      val result = launchWebGoogleSignIn(activity, state)
      result.onFailure { err ->
        prefs
          .edit()
          .remove(WebAdminConfig.KEY_PENDING_OAUTH_STATE)
          .remove(WebAdminConfig.KEY_PENDING_OAUTH_MODE)
          .apply()
        val payload =
          JSONObject()
            .put("mode", cleanMode)
            .put("error", err.message ?: "Could not open browser for Google Sign-In.")
            .toString()
        webView.evaluateJavascript(WebAdminConfig.buildOAuthDeliveryScript(payload), null)
      }
    }
  }

  @JavascriptInterface
  fun sendOneSignalPush(reqId: String?, restApiKey: String?, bodyJson: String?) {
    if (!WebAdminConfig.isValidRequestId(reqId)) return
    val safeReqId = reqId!!
    scope.launch(Dispatchers.IO) {
      val (status, text, err) =
        WebAdminConfig.performOneSignalPost(
          restApiKey = restApiKey.orEmpty(),
          bodyJson = bodyJson.orEmpty(),
        )
      val script = WebAdminConfig.buildOneSignalCallbackScript(safeReqId, status, text, err)
      activity.runOnUiThread {
        webView.evaluateJavascript(script, null)
      }
    }
  }

  @JavascriptInterface
  fun fetchOneSignalAppStats(reqId: String?, restApiKey: String?, appId: String?) {
    if (!WebAdminConfig.isValidRequestId(reqId)) return
    val safeReqId = reqId!!
    scope.launch(Dispatchers.IO) {
      val (status, text, err) =
        WebAdminConfig.performOneSignalAppStatsGet(
          restApiKey = restApiKey.orEmpty(),
          appId = appId.orEmpty(),
        )
      val script = WebAdminConfig.buildOneSignalStatsCallbackScript(safeReqId, status, text, err)
      activity.runOnUiThread {
        webView.evaluateJavascript(script, null)
      }
    }
  }
}
