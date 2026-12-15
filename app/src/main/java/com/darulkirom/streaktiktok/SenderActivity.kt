package com.darulkirom.streaktiktok

import android.os.Bundle
import android.webkit.WebView
import android.widget.Toast
import androidx.activity.ComponentActivity

class SenderActivity : ComponentActivity() {
    private var webView: WebView? = null
    private var sender: TikTokSender? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val s = Prefs.load(this)
        val wv = WebView(this)
        webView = wv
        setContentView(wv)
        Prefs.log(this, "Mulai kirim (layar terlihat) ke @${s.username.trim().removePrefix("@")}")
        sender = TikTokSender(this, wv, s, Prefs.pickMessage(s), timeoutMs = 240_000L) { status, msg ->
            Prefs.log(this, "Hasil (layar): $status - $msg")
            Toast.makeText(this, "$status: $msg", Toast.LENGTH_LONG).show()
            if (status == "ok") wv.postDelayed({ finish() }, 1500)
        }
        sender?.start()
    }

    override fun onDestroy() {
        sender?.cancel()
        webView?.destroy()
        super.onDestroy()
    }
}
