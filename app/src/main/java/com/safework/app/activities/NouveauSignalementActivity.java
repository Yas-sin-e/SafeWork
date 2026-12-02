package com.safework.app.activities;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.location.Address;
import android.location.Geocoder;
import android.net.ConnectivityManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.view.HapticFeedbackConstants;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.firestore.ListenerRegistration;
import com.safework.app.R;
import com.safework.app.config.FirebaseConfig;
import com.safework.app.databinding.ActivityNouveauSignalementBinding;
import com.safework.app.ia.AIService;
import com.safework.app.models.Incident;
import com.safework.app.models.Zone;
import com.safework.app.utils.Constantes;
import com.safework.app.utils.ImageUtils;
import com.safework.app.utils.UiUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Écran 4 — Nouveau signalement (objectif : moins de 30 secondes).
 * 1. photo (caméra ou galerie)  2. l'IA propose type, gravité et description (modifiables)
 * 3. formulaire avec Spinner  4. position GPS + adresse  5. envoi (mis en attente si hors-ligne).
 */
public class NouveauSignalementActivity extends AppCompatActivity {

    private ActivityNouveauSignalementBinding vue;
    private AIService ia;
    private Bitmap photo;
    private Uri uriPhoto;
    private List<String> etiquettesIA = new ArrayList<>();
    private String reponseIA;
    private boolean geminiDejaAppele;
    private String derniereDescriptionIA = "";   // dernier texte proposé par Gemini
    private List<String> correctionsEquipe = new ArrayList<>();   // désaccords IA / humain récents
    private Double latitude, longitude;
    private String adresse;
    private final List<Zone> zones = new ArrayList<>();
    private ListenerRegistration ecouteZones;

    // ---------- Résultats des écrans système (appareil photo, galerie, dictée, permission GPS) ----------

    private final ActivityResultLauncher<Uri> appareilPhoto =
            registerForActivityResult(new ActivityResultContracts.TakePicture(), ok -> { if (ok) photoChoisie(uriPhoto); });

    private final ActivityResultLauncher<PickVisualMediaRequest> galerie =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> { if (uri != null) photoChoisie(uri); });

    private final ActivityResultLauncher<Intent> dictee =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), r -> {
                if (r.getData() == null) return;
                ArrayList<String> mots = r.getData().getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
                if (mots != null && !mots.isEmpty()) {
                    String avant = UiUtils.texte(vue.saisieDescription.getText());
                    vue.saisieDescription.setText(avant.isEmpty() ? mots.get(0) : avant + " " + mots.get(0));
                }
            });

    private final ActivityResultLauncher<String[]> permissionGps =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), r -> chercherPosition());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!UiUtils.verifierSession(this)) return;
        EdgeToEdge.enable(this);
        vue = ActivityNouveauSignalementBinding.inflate(getLayoutInflater());
        setContentView(vue.getRoot());
        UiUtils.appliquerMarges(vue.racine);
        ia = new AIService(this);

        vue.entete.btnRetour.setVisibility(View.VISIBLE);
        vue.entete.btnRetour.setOnClickListener(v -> finish());
        UiUtils.remplirSpinner(vue.spinnerType, R.array.types);
        UiUtils.remplirSpinner(vue.spinnerGravite, R.array.gravites);
        vue.spinnerGravite.setSelection(1);   // « Moyenne » par défaut

        vue.btnPhoto.setOnClickListener(v -> {
            uriPhoto = ImageUtils.nouvelleUriPhoto(this);
            appareilPhoto.launch(uriPhoto);
        });
        vue.btnGalerie.setOnClickListener(v -> galerie.launch(new PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE).build()));
        vue.btnAnalyser.setOnClickListener(v -> analyserAvecGemini(true));
        vue.champDescription.setEndIconOnClickListener(v -> lancerDictee());
        vue.btnCarte.setOnClickListener(v -> ouvrirCarte());
        vue.btnEnvoyer.setOnClickListener(v -> envoyer());

        demanderPosition();

        // Corrections récentes de l'équipe, pour que Gemini apprenne de ses erreurs (sans bloquer l'écran)
        FirebaseConfig.chargerIncidentsRecents(20, new FirebaseConfig.Resultat<List<Incident>>() {
            @Override public void succes(List<Incident> liste) { correctionsEquipe = AIService.correctionsDepuis(liste); }
            @Override public void echec(String message) { /* pas grave : Gemini analysera sans ces exemples */ }
        });
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (FirebaseConfig.utilisateur == null) return;
        ecouteZones = FirebaseConfig.ecouterZones(new FirebaseConfig.Resultat<List<Zone>>() {
            @Override public void succes(List<Zone> liste) {
                zones.clear();
                zones.addAll(liste);
                UiUtils.remplirSpinner(vue.spinnerZone, zones);
            }
            @Override public void echec(String message) { UiUtils.message(NouveauSignalementActivity.this, message); }
        });
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (ecouteZones != null) ecouteZones.remove();
    }

    // =====================================================================================
    // Photo et IA
    // =====================================================================================

    /** Photo reçue : on l'affiche, puis ML Kit (immédiat, hors-ligne) puis Gemini (une fois par photo). */
    private void photoChoisie(Uri uri) {
        try {
            photo = ImageUtils.charger(this, uri, ImageUtils.TAILLE_PHOTO);
        } catch (Exception e) {
            UiUtils.message(this, R.string.erreur_photo);
            return;
        }
        // Nouvelle photo = nouvelle analyse automatique (sinon le chargement restait affiché
        // indéfiniment quand on changeait de photo). La limite de 20 analyses par jour s'applique.
        geminiDejaAppele = false;
        vue.apercu.setImageBitmap(photo);
        vue.apercu.setVisibility(View.VISIBLE);
        etatIA(true, getString(R.string.signalement_analyse_en_cours));

        ia.analyserPhotoLocale(photo, new FirebaseConfig.Resultat<List<String>>() {
            @Override public void succes(List<String> etiquettes) {
                etiquettesIA = etiquettes;
                String type = AIService.typeDepuisEtiquettes(etiquettes);
                if (!"AUTRE".equals(type)) vue.spinnerType.setSelection(Constantes.position(Constantes.TYPES, type));
                if (!geminiDejaAppele) analyserAvecGemini(false);
            }
            @Override public void echec(String message) {
                if (!geminiDejaAppele) analyserAvecGemini(false);
            }
        });
    }

    /**
     * Gemini comprend la scène : il pré-remplit les champs, que l'utilisateur peut modifier.
     * @param forcer true = « Analyser à nouveau » (nouvel appel même si la photo est dans le cache)
     */
    private void analyserAvecGemini(boolean forcer) {
        if (photo == null) return;
        geminiDejaAppele = true;
        etatIA(true, getString(R.string.signalement_analyse_en_cours));
        ia.analyserPhoto(photo, etiquettesIA, correctionsEquipe, forcer, new FirebaseConfig.Resultat<AIService.Suggestion>() {
            @Override public void succes(AIService.Suggestion s) {
                reponseIA = s.json;
                if (s.type != null) vue.spinnerType.setSelection(Constantes.position(Constantes.TYPES, s.type));
                String[] gravites = getResources().getStringArray(R.array.gravites);
                if (s.gravite != null && s.confiance >= 0.5) {
                    vue.spinnerGravite.setSelection(Constantes.position(Constantes.GRAVITES, s.gravite));
                    vue.graviteSuggeree.setVisibility(View.GONE);
                } else if (s.gravite != null) {
                    // Confiance faible : on suggère sans pré-remplir
                    vue.graviteSuggeree.setText(getString(R.string.signalement_ia_gravite_suggeree,
                            gravites[Constantes.position(Constantes.GRAVITES, s.gravite)]));
                    vue.graviteSuggeree.setVisibility(View.VISIBLE);
                } else {
                    vue.graviteSuggeree.setVisibility(View.GONE);   // pas de reste de la photo précédente
                }
                // On remplit la description si le champ est vide OU s'il contient encore la proposition
                // précédente de l'IA (nouvelle photo). Un texte tapé par l'utilisateur n'est jamais écrasé.
                String actuelle = UiUtils.texte(vue.saisieDescription.getText());
                if (!s.description.isEmpty() && (actuelle.isEmpty() || actuelle.equals(derniereDescriptionIA))) {
                    vue.saisieDescription.setText(s.description);
                    derniereDescriptionIA = s.description;
                }
                vue.mentionIA.setVisibility(View.VISIBLE);
                etatIA(false, getString(R.string.signalement_ia_badge));
            }
            @Override public void echec(String message) { etatIA(false, message); }
        });
    }

    private void etatIA(boolean enCours, String texte) {
        vue.boiteIA.setVisibility(View.VISIBLE);
        vue.progressionIA.setVisibility(enCours ? View.VISIBLE : View.GONE);
        vue.texteIA.setText(texte);
        vue.btnAnalyser.setVisibility(enCours ? View.GONE : View.VISIBLE);
    }

    private void lancerDictee() {
        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "fr-FR");
        try {
            dictee.launch(i);
        } catch (ActivityNotFoundException e) {
            UiUtils.message(this, R.string.dictee_indisponible);
        }
    }

    // =====================================================================================
    // Position GPS (seulement pendant l'utilisation)
    // =====================================================================================

    /** Explique d'abord pourquoi on a besoin de la position, puis demande la permission. */
    private void demanderPosition() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            chercherPosition();
            return;
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.permission_gps_titre)
                .setMessage(R.string.permission_gps_texte)
                .setPositiveButton(R.string.permission_continuer, (d, w) -> permissionGps.launch(new String[]{
                        Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION}))
                .setNegativeButton(R.string.action_annuler, (d, w) -> vue.texteGps.setText(R.string.signalement_gps_refuse))
                .show();
    }

    @SuppressLint("MissingPermission")   // permission vérifiée juste avant
    private void chercherPosition() {
        boolean autorise = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        if (!autorise) { vue.texteGps.setText(R.string.signalement_gps_refuse); return; }
        LocationServices.getFusedLocationProviderClient(this)
                .getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
                .addOnSuccessListener(position -> {
                    if (position == null) { vue.texteGps.setText(R.string.signalement_gps_indisponible); return; }
                    latitude = position.getLatitude();
                    longitude = position.getLongitude();
                    vue.texteGps.setText(String.format(Locale.FRANCE, "%.5f, %.5f", latitude, longitude));
                    vue.btnCarte.setEnabled(true);
                    chercherAdresse();
                })
                .addOnFailureListener(e -> vue.texteGps.setText(R.string.signalement_gps_indisponible));
    }

    /** Géocodage inverse : transforme les coordonnées en adresse lisible (si le réseau le permet). */
    private void chercherAdresse() {
        if (!Geocoder.isPresent()) return;
        new Thread(() -> {
            try {
                @SuppressWarnings("deprecation")
                List<Address> r = new Geocoder(this, Locale.FRANCE).getFromLocation(latitude, longitude, 1);
                if (r != null && !r.isEmpty()) {
                    adresse = r.get(0).getAddressLine(0);
                    runOnUiThread(() -> vue.texteGps.setText(adresse));
                }
            } catch (Exception ignore) {
                // Pas de réseau : on garde les coordonnées
            }
        }).start();
    }

    /** Ouvre Google Maps (ou une autre application de cartes) sur la position. */
    private void ouvrirCarte() {
        if (latitude == null) return;
        Uri geo = Uri.parse("geo:" + latitude + "," + longitude + "?q=" + latitude + "," + longitude);
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, geo));
        } catch (ActivityNotFoundException e) {
            UiUtils.message(this, R.string.signalement_gps_indisponible);
        }
    }

    // =====================================================================================
    // Envoi
    // =====================================================================================

    /** Construit l'incident et l'envoie à Firestore. L'IA ne bloque jamais l'envoi. */
    private void envoyer() {
        String description = UiUtils.texte(vue.saisieDescription.getText());
        vue.champDescription.setError(description.isEmpty() ? getString(R.string.erreur_description) : null);
        if (description.isEmpty()) return;

        Incident incident = new Incident();
        incident.type = Constantes.TYPES[vue.spinnerType.getSelectedItemPosition()];
        incident.gravite = Constantes.GRAVITES[vue.spinnerGravite.getSelectedItemPosition()];
        incident.description = description;
        incident.latitude = latitude;
        incident.longitude = longitude;
        incident.adresse = adresse;
        Zone zone = (Zone) vue.spinnerZone.getSelectedItem();
        incident.zoneId = zone == null ? null : zone.id;
        incident.zoneNom = zone == null ? getString(R.string.sans_zone) : zone.nom;
        incident.labelsIA = etiquettesIA;
        incident.analyseIA = reponseIA;
        incident.valideParUtilisateur = true;   // l'utilisateur a vu et confirmé les champs
        String photoBase64 = null;
        if (photo != null) {
            photoBase64 = ImageUtils.versBase64(photo);
            incident.miniatureBase64 = ImageUtils.miniatureBase64(photo);
        }

        FirebaseConfig.ajouterIncident(incident, photoBase64);
        // Vibration de confirmation : l'ouvrier sent que c'est envoyé, sans avoir à regarder l'écran
        vue.btnEnvoyer.performHapticFeedback(Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
                ? HapticFeedbackConstants.CONFIRM : HapticFeedbackConstants.LONG_PRESS);
        ConnectivityManager reseau = getSystemService(ConnectivityManager.class);
        boolean horsLigne = reseau.getActiveNetwork() == null;
        startActivity(new Intent(this, ListeIncidentsActivity.class)
                .putExtra(Constantes.EXTRA_MES_SIGNALEMENTS, true)
                .putExtra(ListeIncidentsActivity.EXTRA_MESSAGE,
                        getString(horsLigne ? R.string.signalement_attente : R.string.signalement_envoye)));
        finish();
    }
}
