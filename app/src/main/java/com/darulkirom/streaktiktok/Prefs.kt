package com.darulkirom.streaktiktok

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class Settings(
    val username: String = "",
    val cookie: String = "",
    val messages: String = "🔥",
    val random: Boolean = false,
    val hour: Int = 9,
    val minute: Int = 0,
    val enabled: Boolean = false,
    val selProfileBtn: String = Prefs.DEF_PROFILE_BTN,
    val selInput: String = Prefs.DEF_INPUT,
    val selSend: String = Prefs.DEF_SEND
)

object Prefs {
    const val DEF_PROFILE_BTN = "[data-e2e=\"message-button\"]"
    const val DEF_INPUT = "[data-e2e=\"chat-input\"] [contenteditable=\"true\"], div[contenteditable=\"true\"], textarea"
    // Diperbarui 2026-12-15: TikTok ganti atribut tombol kirim DM dari "chat-send-button" ke "dm-new-send-btn"
    // (ditemukan manual lewat Eruda element picker).
    const val DEF_SEND = "[data-e2e=\"dm-new-send-btn\"]"

    private val fmt = SimpleDateFormat("dd/MM HH:mm:ss", Locale.getDefault())

    private fun sp(c: Context) = c.getSharedPreferences("stk", Context.MODE_PRIVATE)

    fun load(c: Context): Settings {
        val p = sp(c)
        val d = Settings()
        return Settings(
            username = p.getString("username", d.username) ?: d.username,
            cookie = p.getString("cookie", d.cookie) ?: d.cookie,
            messages = p.getString("messages", d.messages) ?: d.messages,
            random = p.getBoolean("random", d.random),
            hour = p.getInt("hour", d.hour),
            minute = p.getInt("minute", d.minute),
            enabled = p.getBoolean("enabled", d.enabled),
            selProfileBtn = p.getString("selProfileBtn", d.selProfileBtn) ?: d.selProfileBtn,
            selInput = p.getString("selInput", d.selInput) ?: d.selInput,
            selSend = p.getString("selSend", d.selSend) ?: d.selSend
        )
    }

    fun save(c: Context, s: Settings) {
        sp(c).edit()
            .putString("username", s.username)
            .putString("cookie", s.cookie)
            .putString("messages", s.messages)
            .putBoolean("random", s.random)
            .putInt("hour", s.hour)
            .putInt("minute", s.minute)
            .putBoolean("enabled", s.enabled)
            .putString("selProfileBtn", s.selProfileBtn)
            .putString("selInput", s.selInput)
            .putString("selSend", s.selSend)
            .apply()
    }

    fun pickMessage(s: Settings): String {
        val lines = s.messages.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.isEmpty()) return "🔥"
        return if (s.random) lines.random() else lines.first()
    }

    @Synchronized
    fun log(c: Context, m: String) {
        val p = sp(c)
        val old = (p.getString("log", "") ?: "").lines().filter { it.isNotBlank() }
        val line = "${fmt.format(Date())} $m"
        val all = (listOf(line) + old).take(40)
        p.edit().putString("log", all.joinToString("\n")).apply()
    }

    fun logs(c: Context): String = sp(c).getString("log", "") ?: ""
}
