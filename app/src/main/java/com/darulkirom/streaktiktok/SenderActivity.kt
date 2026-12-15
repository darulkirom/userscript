package com.darulkirom.streaktiktok

import android.annotation.SuppressLint
import android.os.Bundle
import android.webkit.CookieManager
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.ComponentActivity

class SenderActivity : ComponentActivity() {
    private var webView: WebView? = null
    private var sender: TikTokSender? = null

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val wv = WebView(this)
        webView = wv
        setContentView(wv)

        if (intent.getBooleanExtra("login", false)) {
            val cm = CookieManager.getInstance()
            cm.setAcceptCookie(true)
            cm.setAcceptThirdPartyCookies(wv, true)
            wv.settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                useWideViewPort = true
                loadWithOverviewMode = true
                userAgentString = TikTokSender.DESKTOP_UA
            }
            wv.webViewClient = WebViewClient()
            Toast.makeText(this, "Login ke TikTok, lalu tekan Back jika sudah masuk", Toast.LENGTH_LONG).show()
            Prefs.log(this, "Login manual dibuka")
            wv.loadUrl("https://www.tiktok.com/login")
            return
        }

        val s = Prefs.load(this)
        Prefs.log(this, "Mulai kirim (layar terlihat) ke @${s.username.trim().removePrefix("@")}")
        sender = TikTokSender(this, wv, s, Prefs.pickMessage(s), timeoutMs = 240_000L) { status, msg ->
            Prefs.log(this, "Hasil (layar): $status - $msg")
            Toast.makeText(this, "$status: $msg", Toast.LENGTH_LONG).show()
            if (status == "ok") wv.postDelayed({ finish() }, 1500)
        }
        sender?.start()
    }

    override fun onPause() {
        val cm = CookieManager.getInstance()
        cm.flush()
        if (intent.getBooleanExtra("login", false)) {
            val has = cm.getCookie("https://www.tiktok.com")?.contains("sessionid") == true
            Prefs.log(this, "Login manual selesai, sessionid tersimpan: ${if (has) "ya" else "tidak"}")
        }
        super.onPause()
    }

    override fun onDestroy() {
        sender?.cancel()
        webView?.destroy()
        super.onDestroy()
    }
}
