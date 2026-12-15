package com.darulkirom.streaktiktok

import android.annotation.SuppressLint
import android.app.AlertDialog
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity

class SenderActivity : ComponentActivity() {
    private var webView: WebView? = null
    private var sender: TikTokSender? = null
    private var erudaJs: String? = null
    private var devOpen = false

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    /** Pasang Eruda (DevTools) ke halaman. Panel tertutup di awal; tombol gear Eruda juga muncul di halaman. */
    private fun injectDevtools(v: WebView) {
        if (erudaJs == null) {
            erudaJs = try {
                assets.open("eruda.js").bufferedReader().use { it.readText() }
            } catch (e: Exception) {
                null
            }
        }
        val js = erudaJs ?: return
        devOpen = false
        v.evaluateJavascript(
            js + "\n;try{if(!window.__erudaInit){eruda.init();window.__erudaInit=true;}}catch(e){}",
            null
        )
    }

    private fun toggleDevtools(v: WebView) {
        val js = if (devOpen) "(window.eruda?(eruda.hide(),'ok'):'none')" else "(window.eruda?(eruda.show(),'ok'):'none')"
        v.evaluateJavascript(js) { r ->
            if (r != null && r.contains("none")) {
                Toast.makeText(this, "DevTools belum termuat di halaman ini (tunggu halaman selesai dimuat)", Toast.LENGTH_SHORT).show()
            } else {
                devOpen = !devOpen
            }
        }
    }

    private fun barButton(label: String, onClick: () -> Unit): Button {
        val b = Button(this)
        b.text = label
        b.isAllCaps = false
        b.textSize = 12f
        b.minWidth = 0
        b.minimumWidth = 0
        b.setOnClickListener { onClick() }
        return b
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WebView.setWebContentsDebuggingEnabled(true)
        val login = intent.getBooleanExtra("login", false)
        val mp = ViewGroup.LayoutParams.MATCH_PARENT
        val wc = ViewGroup.LayoutParams.WRAP_CONTENT

        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        setContentView(root)

        val wv = WebView(this)
        webView = wv

        // bilah atas: kembali, judul, log, DevTools
        val bar = LinearLayout(this)
        bar.orientation = LinearLayout.HORIZONTAL
        bar.gravity = Gravity.CENTER_VERTICAL
        bar.setBackgroundColor(Color.parseColor("#1E1E1E"))
        bar.setPadding(dp(4), dp(24), dp(4), dp(4))

        bar.addView(barButton("←") { finish() }, LinearLayout.LayoutParams(wc, wc))
        val title = TextView(this)
        title.text = if (login) "Login TikTok" else "Streak TikTok"
        title.setTextColor(Color.WHITE)
        title.textSize = 15f
        title.setPadding(dp(8), 0, dp(8), 0)
        bar.addView(title, LinearLayout.LayoutParams(0, wc, 1f))
        bar.addView(barButton("Log") {
            AlertDialog.Builder(this)
                .setTitle("Log")
                .setMessage(Prefs.logs(this).ifBlank { "(kosong)" })
                .setPositiveButton("Tutup", null)
                .show()
        }, LinearLayout.LayoutParams(wc, wc))
        bar.addView(barButton("🛠") { toggleDevtools(wv) }, LinearLayout.LayoutParams(wc, wc))

        root.addView(bar, LinearLayout.LayoutParams(mp, wc))
        root.addView(wv, LinearLayout.LayoutParams(mp, 0, 1f))

        if (login) {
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
            wv.webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView?, url: String?) {
                    view?.let { injectDevtools(it) }
                }
            }
            Toast.makeText(this, "Login ke TikTok, lalu tekan ← jika sudah masuk", Toast.LENGTH_LONG).show()
            Prefs.log(this, "Login manual dibuka")
            wv.loadUrl("https://www.tiktok.com/login")
            return
        }

        val s = Prefs.load(this)
        Prefs.log(this, "Mulai kirim (layar terlihat) ke @${s.username.trim().removePrefix("@")}")
        sender = TikTokSender(
            this, wv, s, Prefs.pickMessage(s),
            timeoutMs = 240_000L,
            onPage = { injectDevtools(it) }
        ) { status, msg ->
            Prefs.log(this, "Hasil (layar): $status - $msg")
            Toast.makeText(this, "$status: $msg", Toast.LENGTH_LONG).show()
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
