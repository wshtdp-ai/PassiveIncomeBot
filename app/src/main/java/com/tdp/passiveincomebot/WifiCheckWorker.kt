package com.tdp.passiveincomebot

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

/**
 * Lightweight periodic check. It does not generate traffic or interact with earning platforms.
 * Android may delay execution to preserve battery.
 */
class WifiCheckWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result {
        val prefs = applicationContext.getSharedPreferences("passive_income_bot", Context.MODE_PRIVATE)
        prefs.edit()
            .putLong("last_wifi_check", System.currentTimeMillis())
            .putString("monitor_note", "Pemeriksaan berkala berjalan pada koneksi Wi-Fi tidak berkuota.")
            .apply()
        return Result.success()
    }

    companion object {
        private const val UNIQUE_WORK = "passive_income_wifi_check"

        fun schedule(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.UNMETERED)
                .setRequiresBatteryNotLow(true)
                .build()

            val request = PeriodicWorkRequestBuilder<WifiCheckWorker>(15, TimeUnit.MINUTES)
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_WORK,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
