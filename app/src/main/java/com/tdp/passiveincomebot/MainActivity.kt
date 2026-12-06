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
        addLine(content, text("Dashboard pencatatan reward resmi", 14f))
        addLine(content, text("Ringkasan hari ini", 18f, true), 4)

        val total = todayTotal()
        addLine(content, text("$" + String.format(Locale.US, "%.2f", total), 34f, true), 0)
        addLine(content, text("Target harian: $1–$3 (target pribadi, bukan jaminan pendapatan)", 13f))
        val progress = (total * 100.0).coerceIn(0.0, 100.0)
        addLine(content, text("Progress ke target minimum: " +
            String.format(Locale.US, "%.0f", progress) + "%", 14f, true), 14)

        addLine(content, button("Catat reward yang sudah benar-benar diterima") { showAddRewardDialog() })
        addLine(content, button("Muat ulang dashboard") { render() })
        addLine(content, text("Riwayat reward", 18f, true), 4)

        val all = entries()
        if (all.length() == 0) {
            addLine(content, text("Belum ada reward tercatat. Catat hanya saldo yang sudah dikreditkan oleh platform.", 14f))
        } else {
            for (i in all.length() - 1 downTo 0) {
                val item = all.optJSONObject(i) ?: continue
                val line = item.optString("date") + "  •  " + item.optString("platform") +
                    "\n$" + String.format(Locale.US, "%.2f", item.optDouble("amount", 0.0))
                addLine(content, text(line, 14f))
            }
        }

        addLine(content, text("Catatan keamanan", 17f, true), 2)
        addLine(content, text(
            "Aplikasi ini bukan mesin penambang dan tidak menghasilkan uang secara otomatis. " +
            "Jangan masukkan password, OTP, private key, atau seed phrase. Hindari platform yang meminta deposit.",
            13f
        ))
        addLine(content, text("Versi 1.0.0 • Data tersimpan lokal di perangkat", 12f))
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
