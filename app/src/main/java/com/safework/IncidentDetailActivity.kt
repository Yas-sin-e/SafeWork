package com.safework

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.View
import androidx.activity.result.contract.ActivityResultContracts
import com.safework.databinding.ActivityIncidentDetailBinding
import java.io.File
import java.util.Calendar
import java.util.Locale

class IncidentDetailActivity : BaseActivity() {
    private lateinit var b: ActivityIncidentDetailBinding
    private lateinit var db: SafeWorkDb
    private lateinit var inc: Incident
    private var proofFile: File? = null
    private var echeance = ""
    private var suggestionRequested = false

    private val takeProof = registerForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val f = proofFile
        if (ok && f != null) {
            b.imgProof.setImageBitmap(ImageUtils.load(f.absolutePath, 500))
            b.imgProof.visibility = View.VISIBLE
            b.btnProof.text = "Preuve chargée ✅"
        } else proofFile = null
        refreshClose()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityIncidentDetailBinding.inflate(layoutInflater)
        setContentView(b.root)
        db = SafeWorkDb.get(this)
        b.header.bellBox.visibility = View.GONE
        b.header.backBtn.visibility = View.VISIBLE
        b.header.backBtn.setOnClickListener { finish() }

        inc = db.getIncident(intent.getLongExtra("id", 0)) ?: run { finish(); return }

        b.spAssign.adapter = spinnerAdapter(db.getUsers().map { it.nom })

        b.tvEcheance.setOnClickListener {
            val c = Calendar.getInstance()
            DatePickerDialog(this, { _, y, m, d ->
                echeance = String.format(Locale.FRANCE, "%02d/%02d/%04d", d, m + 1, y)
                b.tvEcheance.text = echeance
                b.tvEcheance.setTextColor(WHITE)
            }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show()
        }

        b.btnProof.setOnClickListener {
            val f = ImageUtils.newPhotoFile(this)
            proofFile = f
            takeProof.launch(ImageUtils.uriFor(this, f))
        }

        b.btnSave.setOnClickListener {
            if (echeance.isEmpty()) { toast("Choisissez une échéance"); return@setOnClickListener }
            db.assign(inc.id, b.spAssign.selectedItem.toString(), echeance)
            toast("Action enregistrée : statut « En cours »")
            render()
        }

        b.btnClose.setOnClickListener {
            val f = proofFile
            if (f == null) { toast("Chargez d'abord une photo de preuve"); return@setOnClickListener }
            db.close(inc.id, f.absolutePath)
            toast("Incident clos ✅")
            render()
        }

        render()
    }

    private fun refreshClose() {
        b.btnClose.isEnabled = proofFile != null
        b.btnClose.alpha = if (proofFile != null) 1f else 0.4f
    }

    private fun render() {
        inc = db.getIncident(inc.id) ?: return
        val isManager = Session.user?.role == Role.RESPONSABLE
        val t = TypeDanger.of(inc.type)
        val g = Gravite.of(inc.gravite)
        val s = Statut.of(inc.statut)

        b.tvTitle.text = "Détail incident #${inc.id}"
        val bmp = ImageUtils.load(inc.photoPath, 900)
        if (bmp != null) { b.imgMain.setImageBitmap(bmp); b.imgMain.visibility = View.VISIBLE } else b.imgMain.visibility = View.GONE

        val sb = StringBuilder("Type : ${t.label}\nGravité : ${g.label}\nZone : ${inc.zone}\nCréé le : ${fmt(inc.dateCreation)}")
        if (inc.assigneA.isNotBlank()) {
            sb.append("\nAssigné à : ${inc.assigneA}")
            if (inc.echeance.isNotBlank()) sb.append(" (échéance ${inc.echeance})")
        }
        if (s == Statut.CLOS) sb.append("\nClos le : ${fmt(inc.dateCloture)}")
        sb.append("\n\n${inc.description}")
        b.tvInfo.text = sb.toString()

        b.tvStatut.text = s.label
        b.tvStatut.setTextColor(s.color)
        b.stepper.step = s.ordinal

        val done = bmp2(inc.preuvePath)
        b.imgDone.visibility = if (s == Statut.CLOS && done != null) View.VISIBLE else View.GONE
        if (done != null) b.imgDone.setImageBitmap(done)

        b.groupAction.visibility = if (isManager && s != Statut.CLOS) View.VISIBLE else View.GONE
        b.boxIa.visibility = if (isManager) View.VISIBLE else View.GONE
        refreshClose()
        if (isManager) loadSuggestion()
    }

    private fun bmp2(path: String) = ImageUtils.load(path, 600)

    private fun loadSuggestion() {
        if (inc.actionIa.isNotBlank()) { b.tvIa.text = inc.actionIa; return }
        if (suggestionRequested) return
        suggestionRequested = true
        b.tvIa.text = "⏳ Génération en cours..."
        val prompt = "Incident de sécurité. Type : ${TypeDanger.of(inc.type).label}, gravité : ${Gravite.of(inc.gravite).label}. " +
            "Description : ${inc.description}. Propose en 2 phrases maximum, en français, des actions correctives concrètes."
        AiService.ask(prompt) { r ->
            if (isFinishing) return@ask
            val txt = r.getOrNull()
            if (!txt.isNullOrBlank()) { db.setActionIa(inc.id, txt); b.tvIa.text = txt }
            else b.tvIa.text = fallback(TypeDanger.of(inc.type))
        }
    }

    /** Suggestion locale si l'IA est indisponible (l'app reste utilisable sans IA). */
    private fun fallback(t: TypeDanger) = when (t) {
        TypeDanger.CHUTE -> "Poser des garde-corps, vérifier les harnais et baliser la zone."
        TypeDanger.ELECTRIQUE -> "Consigner l'installation, isoler les câbles et faire intervenir un électricien habilité."
        TypeDanger.INCENDIE -> "Évacuer, vérifier les extincteurs et supprimer la source de chaleur."
        TypeDanger.FUITE -> "Isoler la fuite, absorber le produit et sécuriser la zone."
        TypeDanger.EPI_MANQUANT -> "Rappeler le port des EPI et réapprovisionner le matériel."
        TypeDanger.ENCOMBREMENT -> "Sécuriser la zone de passage, baliser et ranger les câbles."
        TypeDanger.AUTRE -> "Évaluer le risque sur place et baliser la zone en attendant."
    }
}
