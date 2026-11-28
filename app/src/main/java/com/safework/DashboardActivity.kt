package com.safework

import android.os.Bundle
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.view.View
import android.widget.TextView
import com.safework.databinding.ActivityDashboardBinding
import java.util.Locale

class DashboardActivity : BaseActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val b = ActivityDashboardBinding.inflate(layoutInflater)
        setContentView(b.root)
        b.header.bellBox.visibility = View.GONE
        BottomNav.setup(this, 2)

        val s = SafeWorkDb.get(this).stats()
        b.tvTime.text = String.format(Locale.FRANCE, "%.1fh", s.tempsMoyenH)
        b.tvPct.text = "${s.pctResolus}%"
        b.barChart.data = s.parZone
        b.donut.data = s.parGravite.map { it.first.color to it.second }
        s.parGravite.forEach { (g, n) ->
            val sp = SpannableString("■ ${g.label} ($n)")
            sp.setSpan(ForegroundColorSpan(g.color), 0, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            b.legend.addView(TextView(this).apply {
                text = sp; textSize = 16f; setTextColor(WHITE); setPadding(0, 6, 0, 6)
            })
        }

        // Résumé IA (avec texte de secours calculé localement)
        val zoneMax = s.parZone.maxByOrNull { it.second }?.first ?: "-"
        val fallback = "${s.total} incidents au total, ${s.pctResolus}% résolus. Zone la plus touchée : $zoneMax."
        b.tvSummary.text = "⏳ Génération en cours..."
        val prompt = "Rédige en deux phrases, en français, une synthèse de ces statistiques de sécurité : " +
            "${s.total} incidents, ${s.ouverts} ouverts, ${s.pctResolus}% résolus, temps moyen de résolution " +
            "${"%.1f".format(Locale.US, s.tempsMoyenH)} h, incidents par zone ${s.parZone}, " +
            "par gravité ${s.parGravite.map { it.first.label to it.second }}."
        AiService.ask(prompt) { r ->
            if (!isFinishing) b.tvSummary.text = r.getOrNull()?.takeIf { it.isNotBlank() } ?: fallback
        }
    }
}
