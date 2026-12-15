package com.darulkirom.streaktiktok

import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import org.json.JSONArray
import org.json.JSONObject

data class SendResult(val status: String, val message: String)

class TikTokSender(
    private val context: Context,
    private val webView: WebView,
    private val s: Settings,
    private val message: String,
    private val timeoutMs: Long = 90_000L,
    private val onPage: (WebView) -> Unit = {},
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

    /** Terima: "a=b; c=d", "Cookie: a=b; c=d", JSON array [{name,value}], atau format Netscape (tab). */
    private fun parseCookies(raw: String): List<Pair<String, String>> {
        val t = raw.trim()
        if (t.isEmpty()) return emptyList()
        val out = ArrayList<Pair<String, String>>()
        try {
            if (t.startsWith("[")) {
                val arr = JSONArray(t)
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val n = o.optString("name")
                    if (n.isNotEmpty()) out.add(n to o.optString("value"))
                }
                return out
            }
        } catch (_: Exception) {
            // jatuh ke parser teks
        }
        if (t.contains("\t")) {
            t.lines().forEach { line ->
                if (line.isBlank() || line.startsWith("# ")) return@forEach
                val p = line.split("\t")
                if (p.size >= 7) out.add(p[5].trim() to p[6].trim())
            }
            if (out.isNotEmpty()) return out
        }
        val body = t.replace(Regex("^(?i)cookie:\\s*"), "").replace("\n", "").replace("\r", "")
        body.split(";").forEach { part ->
            val kv = part.trim()
            val i = kv.indexOf('=')
            if (i > 0) out.add(kv.substring(0, i).trim() to kv.substring(i + 1).trim())
        }
        return out
    }

    private fun injectCookies() {
        val cm = CookieManager.getInstance()
        cm.setAcceptCookie(true)
        val list = parseCookies(s.cookie)
        list.forEach { (n, v) ->
            cm.setCookie("https://www.tiktok.com", "$n=$v; Domain=.tiktok.com; Path=/; Secure; SameSite=None")
        }
        cm.flush()
        val hasSession = list.any { it.first == "sessionid" || it.first == "sessionid_ss" || it.first == "sid_tt" }
        Prefs.log(
            context,
            "cookie dipasang: ${list.size} (${list.joinToString(",") { it.first }.take(160)}); sessionid: ${if (hasSession) "ada" else "TIDAK ADA - login kemungkinan gagal"}"
        )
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
        if (s.cookie.isNotBlank()) {
            injectCookies()
        } else {
            Prefs.log(context, "cookie kosong, pakai sesi login manual (jika ada)")
        }
        CookieManager.getInstance().setAcceptThirdPartyCookies(webView, true)
        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            cacheMode = android.webkit.WebSettings.LOAD_DEFAULT
            builtInZoomControls = true
            displayZoomControls = false
            useWideViewPort = true
            loadWithOverviewMode = true
            userAgentString = DESKTOP_UA
        }
        webView.addJavascriptInterface(Bridge(), "Android")
        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                if (!finished) view?.evaluateJavascript(script, null)
                view?.let { onPage(it) }
            }
        }
        handler.postDelayed({ finish("fail", "Timeout ${timeoutMs / 1000} detik") }, timeoutMs)
        val user = s.username.trim().removePrefix("@")
        webView.loadUrl("https://www.tiktok.com/@$user")
    }

    inner class Bridge {
        @JavascriptInterface
        fun result(status: String, msg: String) {
            handler.post { finish(status, msg) }
        }

        @JavascriptInterface
        fun saveSelector(target: String, selector: String) {
            handler.post {
                val current = Prefs.load(context)
                val updated = when (target) {
                    "input" -> current.copy(selInput = selector)
                    "send" -> current.copy(selSend = selector)
                    else -> current.copy(selProfileBtn = selector)
                }
                Prefs.save(context, updated)
                Prefs.log(context, "selector $target diperbarui: $selector")
            }
        }

        @JavascriptInterface
        fun log(m: String) {
            Prefs.log(context, "js: $m")
        }

        /** Enter asli dari sistem (dipercaya browser, beda dengan event buatan JS). */
        @JavascriptInterface
        fun nativeEnter() {
            handler.post {
                webView.requestFocus()
                webView.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
                webView.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
            }
        }
    }

    companion object {
        const val DESKTOP_UA =
            "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36"
    }
}
