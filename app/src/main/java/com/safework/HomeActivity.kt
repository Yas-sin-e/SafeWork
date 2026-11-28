package com.safework

import android.content.Intent
import android.os.Bundle
import android.view.View
import com.safework.databinding.ActivityHomeBinding

class HomeActivity : BaseActivity() {
    private lateinit var b: ActivityHomeBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val user = Session.user ?: run { finish(); return }
        b = ActivityHomeBinding.inflate(layoutInflater)
        setContentView(b.root)

        val roleLabel = if (user.role == Role.OUVRIER) "Ouvrier" else "Responsable"
        b.tvHello.text = "Bonjour, ${user.nom} ($roleLabel)"
        b.tvInitial.text = user.nom.first().uppercase()

        b.btnReport.setOnClickListener { startActivity(Intent(this, NewReportActivity::class.java)) }
        b.cardMine.setOnClickListener {
            startActivity(Intent(this, IncidentListActivity::class.java).putExtra("mine", true))
        }
        b.cardRecent.setOnClickListener {
            startActivity(Intent(this, IncidentListActivity::class.java).putExtra("mine", false))
        }
        b.cardResp.visibility = if (user.role == Role.RESPONSABLE) View.VISIBLE else View.GONE
        b.cardResp.setOnClickListener { startActivity(Intent(this, DashboardActivity::class.java)) }
        b.header.bell.setOnClickListener {
            toast("${SafeWorkDb.get(this).countOpen()} incident(s) ouvert(s)")
        }
        BottomNav.setup(this, 0)
    }

    override fun onResume() {
        super.onResume()
        val n = SafeWorkDb.get(this).countOpen()
        b.tvOpen.text = "$n incidents ouverts"
        b.header.bellDot.visibility = if (n > 0 && Session.user?.role == Role.RESPONSABLE) View.VISIBLE else View.GONE
    }
}
