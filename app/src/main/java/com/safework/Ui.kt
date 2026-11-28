package com.safework

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.util.AttributeSet
import android.view.View
import android.widget.ArrayAdapter
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

const val ORANGE = 0xFFFF6D00.toInt()
const val GREY = 0xFF5D7396.toInt()
const val WHITE = 0xFFFFFFFF.toInt()

fun fmt(ts: Long): String = SimpleDateFormat("dd/MM/yyyy", Locale.FRANCE).format(Date(ts))

fun Context.spinnerAdapter(items: List<String>, layout: Int = R.layout.spinner_item): ArrayAdapter<String> =
    ArrayAdapter(this, layout, items).apply { setDropDownViewResource(R.layout.spinner_item) }

/** "Statut : " en blanc + valeur colorée. */
fun colored(prefix: String, value: String, color: Int): CharSequence =
    SpannableString(prefix + value).apply {
        setSpan(ForegroundColorSpan(color), prefix.length, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
    }

/** Barre de navigation du bas : 0 Accueil, 1 Signalements, 2 Dashboard (responsable), 3 Profil. */
object BottomNav {
    fun setup(a: Activity, active: Int) {
        val user = Session.user ?: return
        listOf(R.id.navHome, R.id.navReports, R.id.navDash, R.id.navProfile).forEachIndexed { i, id ->
            val v = a.findViewById<TextView>(id)
            v.setTextColor(a.getColor(if (i == active) R.color.orange else R.color.muted))
            if (i == 2 && user.role != Role.RESPONSABLE) v.visibility = View.GONE
            v.setOnClickListener { go(a, i, active, user) }
        }
    }

    private fun go(a: Activity, i: Int, active: Int, user: User) {
        if (i == 3) { profile(a, user); return }
        if (i == active) return
        val intent = when (i) {
            0 -> Intent(a, HomeActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            1 -> Intent(a, IncidentListActivity::class.java).putExtra("mine", user.role == Role.OUVRIER)
            else -> Intent(a, DashboardActivity::class.java)
        }
        a.startActivity(intent)
        if (a !is HomeActivity) a.finish()
    }

    private fun profile(a: Activity, u: User) {
        AlertDialog.Builder(a)
            .setTitle(u.nom)
            .setMessage("${u.email}\nRôle : ${u.role.name.lowercase().replaceFirstChar { it.uppercase() }}")
            .setPositiveButton("Se déconnecter") { _, _ ->
                Session.logout(a)
                a.startActivity(Intent(a, LoginActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
            }
            .setNegativeButton("Fermer", null)
            .show()
    }
}

/** Frise des statuts (Ouvert → En cours → Clos). */
class StepperView @JvmOverloads constructor(c: Context, a: AttributeSet? = null) : View(c, a) {
    var step = 0
        set(v) { field = v; invalidate() }
    private val labels = Statut.values().map { it.label }
    private val d = resources.displayMetrics.density
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val t = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; textSize = 14 * d }

    override fun onDraw(c: Canvas) {
        val n = labels.size
        val cell = width / n.toFloat()
        val cy = 14 * d
        p.strokeWidth = 4 * d
        for (i in 0 until n - 1) {
            p.color = if (i < step) ORANGE else GREY
            c.drawLine(cell * i + cell / 2, cy, cell * (i + 1) + cell / 2, cy, p)
        }
        for (i in 0 until n) {
            val cx = cell * i + cell / 2
            p.color = if (i <= step) ORANGE else GREY
            c.drawCircle(cx, cy, 11 * d, p)
            t.color = if (i == step) WHITE else 0xFF9FB0C8.toInt()
            c.drawText(labels[i], cx, cy + 36 * d, t)
        }
    }
}

/** Histogramme "Par zone". */
class BarChartView @JvmOverloads constructor(c: Context, a: AttributeSet? = null) : View(c, a) {
    var data: List<Pair<String, Int>> = emptyList()
        set(v) { field = v; invalidate() }
    private val d = resources.displayMetrics.density
    private val bar = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ORANGE }
    private val t = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; color = WHITE; textSize = 13 * d }

    override fun onDraw(c: Canvas) {
        if (data.isEmpty()) return
        val max = maxOf(1, data.maxOf { it.second })
        val w = width / data.size.toFloat()
        val top = 24 * d
        val bottom = height - 28 * d
        data.forEachIndexed { i, (label, v) ->
            val h = (bottom - top) * v / max
            val cx = w * i + w / 2
            c.drawRoundRect(RectF(cx - w * 0.3f, bottom - h, cx + w * 0.3f, bottom), 10f, 10f, bar)
            c.drawText(v.toString(), cx, bottom - h - 6 * d, t)
            c.drawText(label, cx, height - 6 * d, t)
        }
    }
}

/** Anneau "Par gravité" : data = (couleur, valeur). */
class DonutChartView @JvmOverloads constructor(c: Context, a: AttributeSet? = null) : View(c, a) {
    var data: List<Pair<Int, Int>> = emptyList()
        set(v) { field = v; invalidate() }
    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }

    override fun onDraw(c: Canvas) {
        val stroke = minOf(width, height) * 0.22f
        p.strokeWidth = stroke
        val r = RectF(stroke / 2, stroke / 2, width - stroke / 2, height - stroke / 2)
        val total = data.sumOf { it.second }
        if (total == 0) { p.color = GREY; c.drawArc(r, 0f, 360f, false, p); return }
        var start = -90f
        data.forEach { (color, v) ->
            val sweep = 360f * v / total
            p.color = color
            c.drawArc(r, start, sweep, false, p)
            start += sweep
        }
    }
}
