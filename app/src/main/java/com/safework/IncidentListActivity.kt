package com.safework

import android.annotation.SuppressLint
import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.safework.databinding.ActivityIncidentListBinding
import com.safework.databinding.ItemIncidentBinding

class IncidentAdapter(private val onClick: (Incident) -> Unit) : RecyclerView.Adapter<IncidentAdapter.VH>() {
    var items: List<Incident> = emptyList()
        @SuppressLint("NotifyDataSetChanged") set(v) { field = v; notifyDataSetChanged() }

    class VH(val b: ItemIncidentBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(p: ViewGroup, t: Int) =
        VH(ItemIncidentBinding.inflate(LayoutInflater.from(p.context), p, false))

    override fun getItemCount() = items.size

    override fun onBindViewHolder(h: VH, pos: Int) {
        val i = items[pos]
        val g = Gravite.of(i.gravite)
        val s = Statut.of(i.statut)
        h.b.tvType.text = "Type : ${TypeDanger.of(i.type).label}"
        h.b.tvGravite.text = "Gravité : ${g.label.uppercase()}"
        h.b.tvGravite.backgroundTintList = ColorStateList.valueOf(g.color)
        h.b.tvStatut.text = colored("Statut : ", s.label, s.color)
        h.b.tvDate.text = "Date : ${fmt(i.dateCreation)}"
        val bmp = ImageUtils.load(i.photoPath, 220)
        h.b.thumb.setImageBitmap(bmp)
        h.b.thumb.visibility = if (bmp != null) View.VISIBLE else View.GONE
        h.b.root.setOnClickListener { onClick(i) }
    }
}

class IncidentListActivity : BaseActivity() {
    private lateinit var b: ActivityIncidentListBinding
    private lateinit var adapter: IncidentAdapter
    private var mine = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityIncidentListBinding.inflate(layoutInflater)
        setContentView(b.root)
        mine = intent.getBooleanExtra("mine", false)
        b.header.bellBox.visibility = View.GONE
        b.tvTitle.text = if (mine) "Mes signalements" else "Incidents"

        b.spStatut.adapter = spinnerAdapter(listOf("Statut") + Statut.values().map { it.label }, R.layout.spinner_filter)
        b.spGravite.adapter = spinnerAdapter(listOf("Gravité") + Gravite.values().map { it.label }, R.layout.spinner_filter)
        b.spZone.adapter = spinnerAdapter(listOf("Zone") + ZONES, R.layout.spinner_filter)

        val listener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) = load()
            override fun onNothingSelected(p: AdapterView<*>?) {}
        }
        b.spStatut.onItemSelectedListener = listener
        b.spGravite.onItemSelectedListener = listener
        b.spZone.onItemSelectedListener = listener

        adapter = IncidentAdapter { i ->
            startActivity(Intent(this, IncidentDetailActivity::class.java).putExtra("id", i.id))
        }
        b.recycler.layoutManager = LinearLayoutManager(this)
        b.recycler.adapter = adapter
        BottomNav.setup(this, 1)
    }

    override fun onResume() { super.onResume(); load() }

    private fun load() {
        val s = b.spStatut.selectedItemPosition
        val g = b.spGravite.selectedItemPosition
        val z = b.spZone.selectedItemPosition
        val list = SafeWorkDb.get(this).getIncidents(
            statut = if (s > 0) Statut.values()[s - 1].name else null,
            gravite = if (g > 0) Gravite.values()[g - 1].name else null,
            zone = if (z > 0) ZONES[z - 1] else null,
            auteur = if (mine) Session.user?.id else null
        )
        adapter.items = list
        b.tvEmpty.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
    }
}
