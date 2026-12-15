package com.darulkirom.streaktiktok

import android.content.Context
import androidx.work.Constraints
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import java.util.Calendar
import java.util.concurrent.TimeUnit

object Scheduler {
    private const val TAG = "stk_daily"

    private fun delayToNext(s: Settings): Long {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, s.hour)
            set(Calendar.MINUTE, s.minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (!after(now)) add(Calendar.DAY_OF_YEAR, 1)
        }
        return target.timeInMillis - now.timeInMillis
    }

    fun enqueue(c: Context, delayMs: Long, attempt: Int, manual: Boolean) {
        val req = OneTimeWorkRequestBuilder<SendWorker>()
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setInputData(workDataOf("attempt" to attempt, "manual" to manual))
            .addTag(if (manual) "stk_manual" else TAG)
            .build()
        WorkManager.getInstance(c).enqueue(req)
    }

    /** Dipanggil dari UI: batalkan jadwal lama lalu pasang yang baru. */
    fun schedule(c: Context) {
        WorkManager.getInstance(c).cancelAllWorkByTag(TAG)
        enqueue(c, delayToNext(Prefs.load(c)), 0, false)
    }

    /** Dipanggil dari worker: jangan membatalkan, cukup pasang jadwal berikutnya. */
    fun scheduleNext(c: Context) {
        enqueue(c, delayToNext(Prefs.load(c)), 0, false)
    }

    fun cancel(c: Context) {
        WorkManager.getInstance(c).cancelAllWorkByTag(TAG)
    }

    fun runNow(c: Context) {
        enqueue(c, 0, 0, true)
    }
}
