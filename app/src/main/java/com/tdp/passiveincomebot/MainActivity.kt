package com.tdp.passiveincomebot

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.graphics.Typeface
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import org.json.JSONArray
import org.json.JSONObject
import java.util.Date
import java.text.SimpleDateFormat
import java.util.Locale

class MainActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("passive_income_bot", MODE_PRIVATE) }
    private lateinit var content: LinearLayout
    private val dateKey: String get() = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WifiCheckWorker.schedule(this)
        render()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun text(value: String, size: Float = 16f, bold: Boolean = false): TextView =
        TextView(this).apply {
            this.text = value
            textSize = size
            setTextColor(0xFF172033.toInt())
            if (bold) setTypeface(null, Typeface.BOLD)
            setPadding(0, dp(5), 0, dp(5))
        }

    private fun button(label: String, action: () -> Unit): Button =
        Button(this).apply {
            text = label
            isAllCaps = false
            setOnClickListener { action() }
        }

    private fun addLine(parent: LinearLayout, view: View, bottom: Int = 8) {
        parent.addView(view, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(bottom) })
    }

    private fun entries(): JSONArray = try {
        JSONArray(prefs.getString("entries", "[]"))
    } catch (_: Exception) {
        JSONArray()
    }

    private fun todayTotal(): Double {
        val all = entries()
        var total = 0.0
        for (i in 0 until all.length()) {
            val item = all.optJSONObject(i) ?: continue
            if (item.optString("date") == dateKey) total += item.optDouble("amount", 0.0)
        }
        return total
    }

    private fun networkStatus(): String {
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork ?: return "Tidak ada koneksi internet"
        val caps = cm.getNetworkCapabilities(network) ?: return "Koneksi tidak diketahui"
        val wifi = caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
        val cellular = caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
        val unmetered = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
        return when {
            wifi && unmetered -> "Wi-Fi terhubung • jaringan tidak terukur"
            wifi -> "Wi-Fi terhubung • kuota/biaya jaringan perlu diperiksa"
            cellular -> "Data seluler aktif • berbagi bandwidth dinonaktifkan"
            else -> "Internet aktif • jenis jaringan lain"
        }
    }

    private fun batteryStatus(): String {
        val intent = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            ?: return "Status baterai tidak tersedia"
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        val temp = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1)
        val percent = if (level >= 0 && scale > 0) level * 100 / scale else -1
        val temperature = if (temp >= 0) String.format(Locale.US, "%.1f°C", temp / 10.0) else "tidak tersedia"
        return "Baterai: ${if (percent >= 0) "$percent%" else "tidak diketahui"} • Suhu baterai: $temperature"
    }

    private fun lastCheckStatus(): String {
        val last = prefs.getLong("last_wifi_check", 0L)
        if (last == 0L) return "Pemeriksaan Wi-Fi terjadwal: menunggu kondisi terpenuhi"
        val time = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(last))
        return "Pemeriksaan Wi-Fi terakhir: $time"
    }

    private fun render() {
        val scroll = ScrollView(this)
        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(24), dp(20), dp(28))
            setBackgroundColor(0xFFF4F6FA.toInt())
        }
        scroll.addView(content)
        setContentView(scroll)

        addLine(content, text("PASSIVE INCOME BOT", 23f, true), 2)
        addLine(content, text("V2 • Nubia Android • Wi-Fi-first monitor", 14f))
        addLine(content, text("Status perangkat", 18f, true), 4)
        addLine(content, text(networkStatus(), 15f, true), 2)
        addLine(content, text(batteryStatus(), 14f), 2)
        addLine(content, text(lastCheckStatus(), 13f), 12)

        addLine(content, text("Ringkasan reward hari ini", 18f, true), 4)
        val total = todayTotal()
        addLine(content, text("$" + String.format(Locale.US, "%.2f", total), 34f, true), 0)
        addLine(content, text("Target pribadi: $1–$3 (bukan jaminan pendapatan)", 13f))
        val progress = (total * 100.0).coerceIn(0.0, 100.0)
        addLine(content, text("Progress ke target minimum: " +
            String.format(Locale.US, "%.0f", progress) + "%", 14f, true), 14)

        addLine(content, button("Catat reward yang sudah benar-benar diterima") { showAddRewardDialog() })
        addLine(content, button("Perbarui status perangkat") { render() })
        addLine(content, text("Sumber penghasilan", 18f, true), 4)
        addLine(content, text(
            "Belum ada platform yang terhubung. Hubungkan hanya melalui aplikasi atau API resmi platform. " +
            "V2 saat ini memantau jenis koneksi dan membuat pemeriksaan berkala saat jaringan tidak terukur.",
            14f
        ))
        addLine(content, text("Riwayat reward", 18f, true), 4)

        val all = entries()
        if (all.length() == 0) {
            addLine(content, text("Belum ada reward tercatat. Catat hanya saldo yang sudah dikreditkan platform.", 14f))
        } else {
            for (i in all.length() - 1 downTo 0) {
                val item = all.optJSONObject(i) ?: continue
                val line = item.optString("date") + "  •  " + item.optString("platform") +
                    "\n$" + String.format(Locale.US, "%.2f", item.optDouble("amount", 0.0))
                addLine(content, text(line, 14f))
            }
        }

        addLine(content, text("Catatan keamanan dan operasi", 17f, true), 2)
        addLine(content, text(
            "Aplikasi ini belum menghasilkan uang otomatis dan belum mengendalikan aplikasi pihak ketiga. " +
            "Pemeriksaan berkala memakai WorkManager dan dapat ditunda Android saat mode hemat daya/Doze. " +
            "Jangan masukkan password, OTP, PIN bank, private key, atau seed phrase. Jangan gunakan deposit.",
            13f
        ))
        addLine(content, text("Versi 2.0.0 • Reward tersimpan lokal di perangkat", 12f))
    }

    private fun showAddRewardDialog() {
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), 0)
        }
        val platform = EditText(this).apply { hint = "Nama platform / sumber reward" }
        val amount = EditText(this).apply {
            hint = "Jumlah USD yang sudah diterima"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or
                android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
        }
        panel.addView(platform)
        panel.addView(amount)

        val dialog = AlertDialog.Builder(this)
            .setTitle("Catat reward terverifikasi")
            .setMessage("Masukkan reward yang sudah masuk, bukan estimasi atau saldo tertunda.")
            .setView(panel)
            .setNegativeButton("Batal", null)
            .setPositiveButton("Simpan", null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val source = platform.text.toString().trim()
                val value = amount.text.toString().trim().replace(',', '.').toDoubleOrNull()
                if (source.isBlank() || value == null || value <= 0.0) {
                    amount.error = "Isi sumber dan nominal USD yang valid"
                    return@setOnClickListener
                }
                val list = entries()
                list.put(JSONObject().apply {
                    put("platform", source)
                    put("amount", value)
                    put("date", dateKey)
                    put("recorded_at", System.currentTimeMillis())
                })
                prefs.edit().putString("entries", list.toString()).apply()
                dialog.dismiss()
                render()
            }
        }
        dialog.show()
    }
}
