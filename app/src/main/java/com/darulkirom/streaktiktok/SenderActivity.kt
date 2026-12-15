package com.darulkirom.streaktiktok

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.MotionEvent
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import org.json.JSONObject

class SenderActivity : ComponentActivity() {
    private var webView: WebView? = null
    private var sender: TikTokSender? = null
    private lateinit var out: TextView
    private var pickBtn: Button? = null
    private var picking = false
    private var lastPicked = ""
    private var big = false
    private var inspectJs: String? = null

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun show(t: String) {
        runOnUiThread { out.text = t }
    }

    private fun addLine(t: String) {
        runOnUiThread { out.text = t + "\n" + out.text.toString().take(5000) }
    }

    private fun injectInspector(v: WebView) {
        if (inspectJs == null) {
            inspectJs = assets.open("inspect.js").bufferedReader().use { it.readText() }
        }
        v.evaluateJavascript(inspectJs ?: return, null)
        if (picking) v.evaluateJavascript("window.__stkInspect && window.__stkInspect.pick(true)", null)
    }

    private fun btn(label: String, onClick: () -> Unit): Button {
        val b = Button(this)
        b.text = label
        b.isAllCaps = false
        b.textSize = 12f
        b.setOnClickListener { onClick() }
        return b
    }

    private fun saveSelector(which: Int) {
        if (lastPicked.isBlank()) {
            Toast.makeText(this, "Pick elemen dulu", Toast.LENGTH_SHORT).show()
            return
        }
        val s = Prefs.load(this)
        val ns = when (which) {
            0 -> s.copy(selProfileBtn = lastPicked)
            1 -> s.copy(selInput = lastPicked)
            else -> s.copy(selSend = lastPicked)
        }
        Prefs.save(this, ns)
        val nama = when (which) {
            0 -> "Tombol Pesan"
            1 -> "Kotak Chat"
            else -> "Tombol Kirim"
        }
        Toast.makeText(this, "Disimpan sebagai $nama", Toast.LENGTH_SHORT).show()
        Prefs.log(this, "Selector $nama = $lastPicked")
    }

    @SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val login = intent.getBooleanExtra("login", false)
        val mp = ViewGroup.LayoutParams.MATCH_PARENT
        val wc = ViewGroup.LayoutParams.WRAP_CONTENT
        val sw = resources.displayMetrics.widthPixels
        val sh = resources.displayMetrics.heightPixels

        val root = FrameLayout(this)
        root.setBackgroundColor(Color.parseColor("#1E1E1E"))
        setContentView(root)

        // ---- panel inspector (bawah) ----
        val insp = LinearLayout(this)
        insp.orientation = LinearLayout.VERTICAL
        insp.setBackgroundColor(Color.parseColor("#2B2B2B"))
        insp.setPadding(dp(8), dp(8), dp(8), dp(8))
        root.addView(insp, FrameLayout.LayoutParams(mp, (sh * 0.38).toInt(), Gravity.BOTTOM))

        val row1 = LinearLayout(this)
        row1.orientation = LinearLayout.HORIZONTAL
        val row2 = LinearLayout(this)
        row2.orientation = LinearLayout.HORIZONTAL
        val w1 = LinearLayout.LayoutParams(0, wc, 1f)

        out = TextView(this)
        out.setTextColor(Color.WHITE)
        out.textSize = 11f
        out.setTextIsSelectable(true)
        out.typeface = android.graphics.Typeface.MONOSPACE
        out.text = "Inspector siap. Dump = daftar elemen, Pick = ketuk elemen di halaman.\n\nLog terbaru:\n" + Prefs.logs(this)

        val wv = WebView(this)
        webView = wv

        row1.addView(btn("Dump") {
            wv.evaluateJavascript("window.__stkInspect && window.__stkInspect.dump()", null)
        }, w1)
        val pb = btn("Pick: OFF") {
            picking = !picking
            pickBtn?.text = if (picking) "Pick: ON" else "Pick: OFF"
            wv.evaluateJavascript("window.__stkInspect && window.__stkInspect.pick($picking)", null)
        }
        pickBtn = pb
        row1.addView(pb, LinearLayout.LayoutParams(0, wc, 1f))
        row1.addView(btn("Log") { show(Prefs.logs(this)) }, LinearLayout.LayoutParams(0, wc, 1f))
        row1.addView(btn("Salin") {
            val cm = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newPlainText("inspector", out.text))
            Toast.makeText(this, "Disalin", Toast.LENGTH_SHORT).show()
        }, LinearLayout.LayoutParams(0, wc, 1f))

        row2.addView(btn("→ Tombol Pesan") { saveSelector(0) }, LinearLayout.LayoutParams(0, wc, 1f))
        row2.addView(btn("→ Kotak Chat") { saveSelector(1) }, LinearLayout.LayoutParams(0, wc, 1f))
        row2.addView(btn("→ Tombol Kirim") { saveSelector(2) }, LinearLayout.LayoutParams(0, wc, 1f))

        insp.addView(row1, LinearLayout.LayoutParams(mp, wc))
        insp.addView(row2, LinearLayout.LayoutParams(mp, wc))
        val scroll = ScrollView(this)
        scroll.addView(out, ViewGroup.LayoutParams(mp, wc))
        insp.addView(scroll, LinearLayout.LayoutParams(mp, 0, 1f))

        // ---- jendela WebView mengambang (bisa digeser) ----
        val panel = LinearLayout(this)
        panel.orientation = LinearLayout.VERTICAL
        panel.setBackgroundColor(Color.WHITE)
        panel.elevation = dp(8).toFloat()
        val panelLp = FrameLayout.LayoutParams((sw * 0.94).toInt(), (sh * 0.5).toInt())
        root.addView(panel, panelLp)
        panel.x = dp(8).toFloat()
        panel.y = dp(24).toFloat()

        val header = LinearLayout(this)
        header.orientation = LinearLayout.HORIZONTAL
        header.setBackgroundColor(Color.parseColor("#3F51B5"))
        header.gravity = Gravity.CENTER_VERTICAL

        val handle = TextView(this)
        handle.text = "⠿  Tarik di sini untuk menggeser"
        handle.setTextColor(Color.WHITE)
        handle.textSize = 12f
        handle.setPadding(dp(10), dp(10), dp(10), dp(10))
        var dx = 0f
        var dy = 0f
        handle.setOnTouchListener { _, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    dx = panel.x - e.rawX
                    dy = panel.y - e.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val maxX = (root.width - dp(60)).toFloat()
                    val minX = -(panel.width - dp(60)).toFloat()
                    val maxY = (root.height - dp(40)).toFloat()
                    panel.x = (e.rawX + dx).coerceIn(minX, maxX)
                    panel.y = (e.rawY + dy).coerceIn(0f, maxY)
                    true
                }
                else -> true
            }
        }
        header.addView(handle, LinearLayout.LayoutParams(0, wc, 1f))
        header.addView(btn("⤢") {
            big = !big
            val lp = panel.layoutParams as FrameLayout.LayoutParams
            lp.width = (sw * (if (big) 1.0 else 0.94)).toInt()
            lp.height = (sh * (if (big) 0.8 else 0.5)).toInt()
            panel.layoutParams = lp
        }, LinearLayout.LayoutParams(dp(48), wc))
        header.addView(btn("✕") { finish() }, LinearLayout.LayoutParams(dp(48), wc))
        panel.addView(header, LinearLayout.LayoutParams(mp, wc))
        panel.addView(wv, LinearLayout.LayoutParams(mp, 0, 1f))

        wv.addJavascriptInterface(Insp(), "Insp")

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
                    view?.let { injectInspector(it) }
                }
            }
            Toast.makeText(this, "Login ke TikTok, lalu tekan Back jika sudah masuk", Toast.LENGTH_LONG).show()
            Prefs.log(this, "Login manual dibuka")
            wv.loadUrl("https://www.tiktok.com/login")
            return
        }

        val s = Prefs.load(this)
        Prefs.log(this, "Mulai kirim (layar terlihat) ke @${s.username.trim().removePrefix("@")}")
        sender = TikTokSender(
            this, wv, s, Prefs.pickMessage(s),
            timeoutMs = 240_000L,
            onPage = { injectInspector(it) }
        ) { status, msg ->
            Prefs.log(this, "Hasil (layar): $status - $msg")
            addLine("Hasil: $status - $msg")
            Toast.makeText(this, "$status: $msg", Toast.LENGTH_LONG).show()
        }
        sender?.start()
    }

    inner class Insp {
        @JavascriptInterface
        fun report(t: String) {
            show(t)
        }

        @JavascriptInterface
        fun picked(json: String) {
            runOnUiThread {
                picking = false
                pickBtn?.text = "Pick: OFF"
                try {
                    val o = JSONObject(json)
                    lastPicked = o.optString("selector")
                    out.text = "Dipilih:\n" + lastPicked + "\n\n" + o.optString("info")
                } catch (e: Exception) {
                    out.text = json
                }
            }
        }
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
