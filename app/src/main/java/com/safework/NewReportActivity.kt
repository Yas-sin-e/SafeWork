package com.safework

import android.Manifest
import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.Uri
import android.os.Bundle
import android.speech.RecognizerIntent
import android.view.View
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.safework.databinding.ActivityNewReportBinding
import java.io.File
import java.util.Locale

class NewReportActivity : BaseActivity() {
    private lateinit var b: ActivityNewReportBinding
    private var photoFile: File? = null
    private var lat = 0.0
    private var lon = 0.0
    private var aiRaw = ""
    private var aiUsed = false

    private val takePicture = registerForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok && photoFile != null) {
            b.imgPreview.setImageBitmap(ImageUtils.load(photoFile!!.absolutePath, 800))
            b.imgPreview.visibility = View.VISIBLE
        } else photoFile = null
    }

    private val speech = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        val t = r.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (t != null) b.etDesc.append((if (b.etDesc.text.isEmpty()) "" else " ") + t)
    }

    private val askLocation = registerForActivityResult(ActivityResultContracts.RequestPermission()) { fetchLocation() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityNewReportBinding.inflate(layoutInflater)
        setContentView(b.root)
        b.header.bellBox.visibility = View.GONE
        b.header.backBtn.visibility = View.VISIBLE
        b.header.backBtn.setOnClickListener { finish() }

        b.spType.adapter = spinnerAdapter(TypeDanger.values().map { it.label })
        b.spGravite.adapter = spinnerAdapter(Gravite.values().map { it.label })
        b.spGravite.setSelection(1)
        b.spZone.adapter = spinnerAdapter(ZONES)

        b.btnPhoto.setOnClickListener {
            val f = ImageUtils.newPhotoFile(this)
            photoFile = f
            takePicture.launch(ImageUtils.uriFor(this, f))
        }

        b.btnAi.setOnClickListener {
            val f = photoFile
            if (f == null) { toast("Prenez d'abord une photo"); return@setOnClickListener }
            b.tvAiStatus.visibility = View.VISIBLE
            b.btnAi.isEnabled = false
            AiService.analyzePhoto(f.absolutePath) { r ->
                if (isFinishing) return@analyzePhoto
                b.tvAiStatus.visibility = View.GONE
                b.btnAi.isEnabled = true
                r.onSuccess { a ->
                    b.spType.setSelection(a.type.ordinal)
                    b.spGravite.setSelection(a.gravite.ordinal)
                    b.etDesc.setText(a.description)
                    aiRaw = a.raw
                    aiUsed = true
                    toast("Proposition de l'IA : vérifiez et corrigez si besoin")
                }.onFailure { toast("Analyse indisponible, saisissez manuellement") }
            }
        }

        b.btnMic.setOnClickListener {
            val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "fr-FR")
            try { speech.launch(i) } catch (e: ActivityNotFoundException) { toast("Dictée vocale non disponible") }
        }

        b.tvMap.setOnClickListener {
            if (lat == 0.0 && lon == 0.0) toast("Position GPS non disponible")
            else startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("geo:$lat,$lon?q=$lat,$lon")))
        }

        b.btnSend.setOnClickListener {
            val desc = b.etDesc.text.toString().trim()
            if (desc.isEmpty()) { b.etDesc.error = "Décrivez le danger"; return@setOnClickListener }
            val photo = photoFile?.takeIf { it.exists() && it.length() > 0 }
            SafeWorkDb.get(this).insertIncident(
                Incident(
                    type = TypeDanger.values()[b.spType.selectedItemPosition].name,
                    gravite = Gravite.values()[b.spGravite.selectedItemPosition].name,
                    description = desc,
                    photoPath = photo?.absolutePath ?: "",
                    latitude = lat, longitude = lon,
                    zone = ZONES[b.spZone.selectedItemPosition],
                    statut = Statut.OUVERT.name,
                    dateCreation = System.currentTimeMillis(),
                    idAuteur = Session.user!!.id,
                    analyseIa = aiRaw, valide = aiUsed
                )
            )
            toast("Signalement envoyé ✅")
            finish()
        }

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED)
            fetchLocation()
        else askLocation.launch(Manifest.permission.ACCESS_FINE_LOCATION)
    }

    @SuppressLint("MissingPermission")
    private fun fetchLocation() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) return
        val lm = getSystemService(LocationManager::class.java)
        val loc = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
            .mapNotNull { p -> runCatching { lm.getLastKnownLocation(p) }.getOrNull() }
            .maxByOrNull { it.time }
        if (loc != null) {
            lat = loc.latitude; lon = loc.longitude
            b.tvGps.text = String.format(Locale.US, "GPS : %.5f, %.5f", lat, lon)
        }
    }
}
