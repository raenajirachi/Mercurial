package com.raenajirachi.mercurial

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.*
import android.widget.RemoteViews
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min

class MercurialWidgetProvider : AppWidgetProvider() {

    companion object {
        const val ACTION_CYCLE_ZOOM = "com.raenajirachi.mercurial.ACTION_CYCLE_ZOOM"
        private val ZOOM_STEPS = intArrayOf(24, 6, 2)
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) {
            updateWidget(context, appWidgetManager, id)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_CYCLE_ZOOM) {
            val prefs = context.getSharedPreferences("mercurial_widget_prefs", Context.MODE_PRIVATE)
            val cur = prefs.getInt("zoom_span_h", 24)
            val next = ZOOM_STEPS[(ZOOM_STEPS.indexOf(cur) + 1) % ZOOM_STEPS.size]
            prefs.edit().putInt("zoom_span_h", next).apply()

            val mgr = AppWidgetManager.getInstance(context)
            val ids = mgr.getAppWidgetIds(ComponentName(context, MercurialWidgetProvider::class.java))
            onUpdate(context, mgr, ids)
        }
    }

    private fun updateWidget(context: Context, manager: AppWidgetManager, widgetId: Int) {
        val prefs = context.getSharedPreferences("mercurial_widget_prefs", Context.MODE_PRIVATE)
        val raw = prefs.getString("snapshot_json", null)
        val spanH = prefs.getInt("zoom_span_h", 24)

        val views = RemoteViews(context.packageName, R.layout.widget_mercurial)
        views.setTextViewText(R.id.widget_zoom_btn, "Zoom: ${spanH}h")

        val snap = try { if (raw != null) JSONObject(raw) else null } catch (_: Exception) { null }
        val medName = snap?.optString("medName", "Mercurial") ?: "Mercurial"
        views.setTextViewText(R.id.widget_title, "$medName · Curve")

        // Render curve bitmap
        val bmp = renderCurveBitmap(snap, spanH.toDouble())
        views.setImageViewBitmap(R.id.widget_curve_img, bmp)

        // Zoom cycle PendingIntent
        val zoomIntent = Intent(context, MercurialWidgetProvider::class.java).apply { action = ACTION_CYCLE_ZOOM }
        val zoomPi = PendingIntent.getBroadcast(
            context, 10, zoomIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_zoom_btn, zoomPi)

        // Action PendingIntents
        views.setOnClickPendingIntent(R.id.widget_curve_img, makeLaunchPi(context, "curve", 11))
        views.setOnClickPendingIntent(R.id.widget_btn_dose, makeLaunchPi(context, "log-dose", 12))
        views.setOnClickPendingIntent(R.id.widget_btn_drink, makeLaunchPi(context, "log-drink", 13))

        manager.updateAppWidget(widgetId, views)
    }

    private fun makeLaunchPi(context: Context, action: String, reqCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("widget_action", action)
        }
        return PendingIntent.getActivity(
            context, reqCode, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun bateman(dt: Double, ka: Double, ke: Double): Double {
        if (dt <= 0.0) return 0.0
        val tPeak = ln(ka / ke) / (ka - ke)
        val peakVal = exp(-ke * tPeak) - exp(-ka * tPeak)
        if (peakVal <= 0.0) return 0.0
        return max(0.0, (exp(-ke * dt) - exp(-ka * dt)) / peakVal)
    }

    private fun renderCurveBitmap(snap: JSONObject?, spanH: Double): Bitmap {
        val w = 720
        val h = 220
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0E1211") }
        canvas.drawRoundRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), 32f, 32f, bgPaint)

        val padL = 24f; val padR = 24f; val padT = 22f; val padB = 22f
        val plotW = w - padL - padR
        val plotH = h - padT - padB

        val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(24, 255, 255, 255)
            strokeWidth = 2f
        }
        canvas.drawLine(padL, padT, w - padR, padT, gridPaint)
        canvas.drawLine(padL, padT + plotH / 2f, w - padR, padT + plotH / 2f, gridPaint)
        canvas.drawLine(padL, h - padB, w - padR, h - padB, gridPaint)

        val cal = Calendar.getInstance()
        val nowH = cal.get(Calendar.HOUR_OF_DAY) + cal.get(Calendar.MINUTE) / 60.0
        val startH = if (spanH >= 24.0) 0.0 else max(0.0, min(24.0 - spanH, nowH - spanH / 2.0))
        val endH = startH + spanH

        val doses = snap?.optJSONArray("doses") ?: JSONArray()
        val intake = snap?.optJSONArray("intake") ?: JSONArray()
        val rel = snap?.optString("releaseType", "Extended") ?: "Extended"
        val baseMg = max(1.0, snap?.optDouble("strengthMg", 40.0) ?: 40.0)
        val metaSpeed = 0.75 + ((snap?.optDouble("stimMeta", 50.0) ?: 50.0) / 100.0) * 0.5
        val cafSens = 0.5 + ((snap?.optDouble("cafSens", 50.0) ?: 50.0) / 100.0)

        fun stimAt(hour: Double): Double {
            var total = 0.0
            for (i in 0 until doses.length()) {
                val d = doses.optJSONObject(i) ?: continue
                val c = Calendar.getInstance().apply { timeInMillis = d.optLong("timestamp", 0L) }
                val dt = hour - (c.get(Calendar.HOUR_OF_DAY) + c.get(Calendar.MINUTE) / 60.0)
                if (dt <= 0.0) continue
                val isExtra = d.optString("type") == "Extra"
                val scale = if (isExtra) min(1.0, d.optDouble("mg", 10.0) / baseMg) else 1.0
                val ka = if (isExtra || rel == "Immediate") 1.65 * metaSpeed else 0.46 * metaSpeed
                val ke = if (isExtra || rel == "Immediate") 0.42 * metaSpeed else 0.145 * metaSpeed
                total += bateman(dt, ka, ke) * scale
            }
            return min(1.0, total)
        }

        fun cafAt(hour: Double): Double {
            var total = 0.0
            for (i in 0 until intake.length()) {
                val ev = intake.optJSONObject(i) ?: continue
                val mg = ev.optDouble("mg", 0.0)
                if (mg <= 0.0) continue
                val c = Calendar.getInstance().apply { timeInMillis = ev.optLong("timestamp", 0L) }
                val dt = hour - (c.get(Calendar.HOUR_OF_DAY) + c.get(Calendar.MINUTE) / 60.0)
                if (dt <= 0.0) continue
                total += bateman(dt, 3.6, 0.1386) * (mg / 150.0) * 0.65 * cafSens
            }
            return min(1.0, total)
        }

        val steps = 80
        val stimPath = Path()
        val cafPath = Path()
        var hasStim = false
        var hasCaf = false

        for (i in 0..steps) {
            val hr = startH + (spanH * i) / steps
            val x = padL + ((hr - startH) / spanH).toFloat() * plotW
            val sv = stimAt(hr)
            val cv = cafAt(hr)
            if (sv > 0.01) hasStim = true
            if (cv > 0.01) hasCaf = true
            val sy = padT + (1.0 - sv).toFloat() * plotH
            val cy = padT + (1.0 - cv).toFloat() * plotH
            if (i == 0) { stimPath.moveTo(x, sy); cafPath.moveTo(x, cy) }
            else { stimPath.lineTo(x, sy); cafPath.lineTo(x, cy) }
        }

        if (hasStim) {
            val stimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#8ADBC4")
                style = Paint.Style.STROKE
                strokeWidth = 6f
                strokeCap = Paint.Cap.ROUND
            }
            canvas.drawPath(stimPath, stimPaint)
        }

        if (hasCaf) {
            val cafPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#E6B76A")
                style = Paint.Style.STROKE
                strokeWidth = 5f
                pathEffect = DashPathEffect(floatArrayOf(12f, 10f), 0f)
            }
            canvas.drawPath(cafPath, cafPaint)
        }

        if (nowH in startH..endH) {
            val nx = padL + ((nowH - startH) / spanH).toFloat() * plotW
            val nowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#A6B4AE")
                strokeWidth = 3f
                pathEffect = DashPathEffect(floatArrayOf(8f, 8f), 0f)
            }
            canvas.drawLine(nx, padT, nx, h - padB, nowPaint)
        }

        return bmp
    }
}
