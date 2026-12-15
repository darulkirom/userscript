package com.darulkirom.streaktiktok

import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import org.json.JSONObject

data class SendResult(val status: String, val message: String)

class TikTokSender(
    private val context: Context,
    private val webView: WebView,
    private val s: Settings,
    private val message: String,
    private val timeoutMs: Long = 90_000L,
    private val onResult: (String, String) -> Unit
) {
    private val handler = Handler(Looper.getMainLooper())
    private var finished = false

    private val script: String by lazy {
        val cfg = JSONObject()
            .put("message", message)
            .put("profileBtn", s.selProfileBtn)
            .put("input", s.selInput)
            .put("send", s.selSend)
            .put("timeoutMs", timeoutMs)
        val raw = context.assets.open("send.js").bufferedReader().use { it.readText() }
        raw.replace("__CFG__", cfg.toString())
    }

    private fun injectCookies() {
        val cm = CookieManager.getInstance()
        cm.setAcceptCookie(true)
        s.cookie.replace("\n", "").split(";")
            .map { it.trim() }
            .filter { it.contains("=") }
            .forEach { pair ->
                cm.setCookie("https://www.tiktok.com", "$pair; Domain=.tiktok.com; Path=/; Secure")
            }
        cm.flush()
    }

    private fun finish(status: String, msg: String) {
        if (finished) return
        finished = true
        handler.removeCallbacksAndMessages(null)
        onResult(status, msg)
    }

    fun cancel() {
        finished = true
        handler.removeCallbacksAndMessages(null)
    }

    @SuppressLint("SetJavaScriptEnabled", "JavascriptInterface")
    fun start() {
        injectCookies()
        CookieManager.getInstance().setAcceptThirdPartyCookies(webView, true)
        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            useWideViewPort = true
            loadWithOverviewMode = true
            userAgentString = DESKTOP_UA
        }
        webView.addJavascriptInterface(Bridge(), "Android")
        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                if (!finished) view?.evaluateJavascript(script, null)
            }
        }
        handler.postDelayed({ finish("fail", "Timeout ${timeoutMs / 1000} detik") }, timeoutMs)
        val user = s.username.trim().removePrefix("@")
        webView.loadUrl("https://www.tiktok.com/@$user")
    }

    private inner class Bridge {
        @JavascriptInterface
        fun result(status: String, msg: String) {
            handler.post { finish(status, msg) }
        }

        @JavascriptInterface
        fun log(m: String) {
            Prefs.log(context, "js: $m")
        }
    }

    companion object {
        const val DESKTOP_UA =
            "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36"
    }
}
