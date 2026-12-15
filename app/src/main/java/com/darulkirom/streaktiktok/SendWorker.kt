package com.darulkirom.streaktiktok

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.view.View
import android.webkit.WebView
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

class SendWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {

    override suspend fun doWork(): Result {
        val c = applicationContext
        val s = Prefs.load(c)
        val manual = inputData.getBoolean("manual", false)
        val attempt = inputData.getInt("attempt", 0)
        var retry = false

        if (s.username.isBlank() || s.cookie.isBlank()) {
            Prefs.log(c, "Username atau cookie kosong")
        } else {
            Prefs.log(c, "Mulai kirim ke @${s.username.trim().removePrefix("@")} (percobaan ${attempt + 1})")
            val r = try {
                runSend(c, s)
            } catch (e: Exception) {
                SendResult("fail", e.message ?: "error")
            }
            Prefs.log(c, "Hasil: ${r.status} - ${r.message}")
            retry = r.status == "fail" && attempt < 2
        }

        if (!manual) {
            if (retry) {
                Scheduler.enqueue(c, 30 * 60 * 1000L, attempt + 1, false)
            } else if (s.enabled) {
                Scheduler.scheduleNext(c)
            }
        }
        return Result.success()
    }

    private suspend fun runSend(ctx: Context, s: Settings): SendResult =
        withContext(Dispatchers.Main) {
            suspendCancellableCoroutine<SendResult> { cont ->
                val wv = WebView(ctx)
                wv.measure(
                    View.MeasureSpec.makeMeasureSpec(1280, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(900, View.MeasureSpec.EXACTLY)
                )
                wv.layout(0, 0, 1280, 900)
                val sender = TikTokSender(ctx, wv, s, Prefs.pickMessage(s)) { status, msg ->
                    wv.destroy()
                    if (cont.isActive) cont.resume(SendResult(status, msg))
                }
                cont.invokeOnCancellation {
                    Handler(Looper.getMainLooper()).post {
                        sender.cancel()
                        wv.destroy()
                    }
                }
                sender.start()
            }
        }
}
