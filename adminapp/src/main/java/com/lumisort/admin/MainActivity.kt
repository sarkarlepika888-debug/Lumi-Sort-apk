package com.lumisort.admin

import android.annotation.SuppressLint
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Message
import android.view.View
import android.webkit.CookieManager
import android.webkit.JsPromptResult
import android.webkit.JsResult
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.EditText
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.lifecycleScope
import org.json.JSONObject

/**
 * Hosts the EXACT same Web Admin Panel (admin/index.html) inside a secure WebView on origin
 * https://sarkarlepika888-debug.github.io/Lumi-Sort-apk/admin/index.html so login screen,
 * empty Submit -> Open Hint, wrong password, eye toggles, hidden '.' recovery dot, all 19 tabs,
 * Downloads, Referrals, Levels, Profile, and Firebase data are 100% identical to Web.
 */
class MainActivity : ComponentActivity() {
  private var webViewRef: WebView? = null
  private var pageLoaded = false
  private var pendingOAuthJson: String? = null
  private var pendingFileCallback: ValueCallback<Array<Uri>>? = null

  private val filePickerLauncher =
    registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
      val cb = pendingFileCallback
      pendingFileCallback = null
      if (cb == null) return@registerForActivityResult
      val uris =
        if (result.resultCode == RESULT_OK) {
          WebChromeClient.FileChooserParams.parseResult(result.resultCode, result.data)
        } else {
          null
        }
      cb.onReceiveValue(uris)
    }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      window.decorView.importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
    }

    onBackPressedDispatcher.addCallback(
      this,
      object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
          val wv = webViewRef
          if (wv == null) {
            isEnabled = false
            onBackPressedDispatcher.onBackPressed()
            return
          }
          val closeOverlayJs =
            """
            (function(){
              var ids = ["recoveryModal", "resetSetupModal", "coinModal"];
              for (var i = 0; i < ids.length; i++) {
                var el = document.getElementById(ids[i]);
                if (el && !el.classList.contains("hidden")) {
                  el.classList.add("hidden");
                  return "closed";
                }
              }
              var sb = document.getElementById("sidebar");
              var bd = document.getElementById("sidebarBackdrop");
              if (sb && sb.classList.contains("open")) {
                sb.classList.remove("open");
                if (bd) bd.classList.remove("show");
                return "closed";
              }
              return "none";
            })();
            """.trimIndent()
          wv.evaluateJavascript(closeOverlayJs) { result ->
            if (result?.contains("closed") != true) {
              moveTaskToBack(true)
            }
          }
        }
      },
    )

    consumeOAuthIntent(intent)

    setContent {
      Scaffold(
        modifier = Modifier.fillMaxSize().background(Color.White),
        containerColor = Color.White,
      ) { innerPadding ->
        AndroidView(
          factory = { context -> createAdminWebView(context) },
          modifier = Modifier.fillMaxSize().padding(innerPadding).imePadding(),
        )
      }
    }
  }

  @SuppressLint("SetJavaScriptEnabled")
  private fun createAdminWebView(context: Context): WebView {
    val wv = WebView(context)
    webViewRef = wv

    CookieManager.getInstance().setAcceptCookie(true)
    CookieManager.getInstance().setAcceptThirdPartyCookies(wv, true)

    wv.settings.apply {
      javaScriptEnabled = true
      domStorageEnabled = true
      @Suppress("DEPRECATION")
      databaseEnabled = true
      allowFileAccess = false
      allowContentAccess = false
      mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
      setSupportMultipleWindows(true)
      javaScriptCanOpenWindowsAutomatically = false
      mediaPlaybackRequiresUserGesture = true
      useWideViewPort = true
      loadWithOverviewMode = true
      cacheMode = WebSettings.LOAD_DEFAULT
    }

    wv.setBackgroundColor(android.graphics.Color.WHITE)
    wv.addJavascriptInterface(
      AdminWebBridge(activity = this, webView = wv, scope = lifecycleScope),
      WebAdminConfig.BRIDGE_NAME,
    )

    wv.webViewClient =
      object : WebViewClient() {
        override fun shouldInterceptRequest(
          view: WebView?,
          request: WebResourceRequest?,
        ): WebResourceResponse? =
          WebAdminConfig.interceptBundledAsset(this@MainActivity, request)
            ?: super.shouldInterceptRequest(view, request)

        override fun shouldOverrideUrlLoading(
          view: WebView?,
          request: WebResourceRequest?,
        ): Boolean {
          val uri = request?.url ?: return false
          if (WebAdminConfig.isBundledAdminPanelUrl(uri)) return false
          if (WebAdminConfig.isSafeExternalUrl(uri)) {
            WebAdminConfig.openExternalUri(this@MainActivity, uri)
          }
          return true
        }

        override fun onPageFinished(view: WebView?, url: String?) {
          super.onPageFinished(view, url)
          pageLoaded = true
          flushPendingOAuth()
        }
      }

    wv.webChromeClient =
      object : WebChromeClient() {
        override fun onJsAlert(
          view: WebView?,
          url: String?,
          message: String?,
          result: JsResult?,
        ): Boolean {
          if (isFinishing || isDestroyed) {
            result?.cancel()
            return true
          }
          AlertDialog.Builder(this@MainActivity)
            .setMessage(message.orEmpty())
            .setPositiveButton("OK") { _, _ -> result?.confirm() }
            .setOnCancelListener { result?.cancel() }
            .show()
          return true
        }

        override fun onJsConfirm(
          view: WebView?,
          url: String?,
          message: String?,
          result: JsResult?,
        ): Boolean {
          if (isFinishing || isDestroyed) {
            result?.cancel()
            return true
          }
          AlertDialog.Builder(this@MainActivity)
            .setMessage(message.orEmpty())
            .setPositiveButton("OK") { _, _ -> result?.confirm() }
            .setNegativeButton("Cancel") { _, _ -> result?.cancel() }
            .setOnCancelListener { result?.cancel() }
            .show()
          return true
        }

        override fun onJsPrompt(
          view: WebView?,
          url: String?,
          message: String?,
          defaultValue: String?,
          result: JsPromptResult?,
        ): Boolean {
          if (isFinishing || isDestroyed) {
            result?.cancel()
            return true
          }
          val input = EditText(this@MainActivity).apply { setText(defaultValue.orEmpty()) }
          AlertDialog.Builder(this@MainActivity)
            .setMessage(message.orEmpty())
            .setView(input)
            .setPositiveButton("OK") { _, _ -> result?.confirm(input.text?.toString().orEmpty()) }
            .setNegativeButton("Cancel") { _, _ -> result?.cancel() }
            .setOnCancelListener { result?.cancel() }
            .show()
          return true
        }

        override fun onCreateWindow(
          view: WebView?,
          isDialog: Boolean,
          isUserGesture: Boolean,
          resultMsg: Message?,
        ): Boolean {
          val hit = view?.hitTestResult
          val extra = hit?.extra
          if (!extra.isNullOrBlank()) {
            WebAdminConfig.openExternalUri(this@MainActivity, Uri.parse(extra))
            return false
          }
          val transport = resultMsg?.obj as? WebView.WebViewTransport ?: return false
          val tempWebView = WebView(this@MainActivity)
          tempWebView.webViewClient =
            object : WebViewClient() {
              override fun shouldOverrideUrlLoading(
                v: WebView?,
                req: WebResourceRequest?,
              ): Boolean {
                val targetUri = req?.url
                if (targetUri != null) {
                  WebAdminConfig.openExternalUri(this@MainActivity, targetUri)
                }
                tempWebView.destroy()
                return true
              }
            }
          transport.webView = tempWebView
          resultMsg.sendToTarget()
          return true
        }

        override fun onShowFileChooser(
          webView: WebView?,
          filePathCallback: ValueCallback<Array<Uri>>?,
          fileChooserParams: FileChooserParams?,
        ): Boolean {
          pendingFileCallback?.onReceiveValue(null)
          pendingFileCallback = filePathCallback
          return try {
            val intent = fileChooserParams?.createIntent() ?: return false
            filePickerLauncher.launch(intent)
            true
          } catch (_: Throwable) {
            pendingFileCallback?.onReceiveValue(null)
            pendingFileCallback = null
            false
          }
        }
      }

    wv.loadUrl(WebAdminConfig.ADMIN_PANEL_URL)
    return wv
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    consumeOAuthIntent(intent)
  }

  private fun consumeOAuthIntent(incoming: Intent?) {
    val payload = AdminFirebase.parseOAuthCallbackUri(incoming?.data) ?: return
    incoming?.data = null

    val prefs = getSharedPreferences(WebAdminConfig.AUTH_PREFS_NAME, Context.MODE_PRIVATE)
    val expectedState = prefs.getString(WebAdminConfig.KEY_PENDING_OAUTH_STATE, null)
    val savedMode = WebAdminConfig.sanitizeOAuthMode(prefs.getString(WebAdminConfig.KEY_PENDING_OAUTH_MODE, "signin"))
    prefs
      .edit()
      .remove(WebAdminConfig.KEY_PENDING_OAUTH_STATE)
      .remove(WebAdminConfig.KEY_PENDING_OAUTH_MODE)
      .apply()

    val json =
      when {
        payload.error.isNotBlank() ->
          JSONObject()
            .put("mode", savedMode)
            .put("error", payload.error)
            .toString()
        expectedState.isNullOrBlank() || payload.state != expectedState ->
          JSONObject()
            .put("mode", savedMode)
            .put("error", "Sign-in verification expired. Please try again.")
            .toString()
        else ->
          JSONObject()
            .put("mode", savedMode)
            .put("idToken", payload.idToken)
            .put("accessToken", payload.accessToken)
            .toString()
      }

    pendingOAuthJson = json
    flushPendingOAuth()
  }

  private fun flushPendingOAuth() {
    val wv = webViewRef ?: return
    val json = pendingOAuthJson ?: return
    if (!pageLoaded) return
    pendingOAuthJson = null
    wv.evaluateJavascript(WebAdminConfig.buildOAuthDeliveryScript(json), null)
  }

  override fun onDestroy() {
    pendingFileCallback?.onReceiveValue(null)
    pendingFileCallback = null
    webViewRef?.apply {
      removeJavascriptInterface(WebAdminConfig.BRIDGE_NAME)
      stopLoading()
      destroy()
    }
    webViewRef = null
    super.onDestroy()
  }
}
