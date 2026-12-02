package com.safework.app.activities;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.HapticFeedbackConstants;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.firestore.ListenerRegistration;
import com.safework.app.R;
import com.safework.app.adapters.RaccourciAdapter;
import com.safework.app.config.FirebaseConfig;
import com.safework.app.config.NotificationService;
import com.safework.app.databinding.ActivityAccueilBinding;
import com.safework.app.models.Incident;
import com.safework.app.models.Utilisateur;
import com.safework.app.utils.Constantes;
import com.safework.app.utils.UiUtils;

import java.util.Date;
import java.util.List;

/**
 * Écran 3 — Accueil.
 * « Bonjour, prénom », gros bouton « SIGNALER UN DANGER », raccourcis (GridView),
 * carte « Vue Responsable » mise à jour en temps réel, cloche avec le nombre de notifications non lues.
 */
public class AccueilActivity extends AppCompatActivity {

    private ActivityAccueilBinding vue;
    private Utilisateur moi;
    private ListenerRegistration ecouteCloche, ecouteIncidents;

    /** Demande de la permission « notifications » (Android 13 et plus). */
    private final ActivityResultLauncher<String> permissionNotifications =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), accepte -> { });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!UiUtils.verifierSession(this)) return;
        EdgeToEdge.enable(this);
        vue = ActivityAccueilBinding.inflate(getLayoutInflater());
        setContentView(vue.getRoot());
        UiUtils.appliquerMarges(vue.racine);
        moi = FirebaseConfig.utilisateur;

        afficherEnTete();
        configurerRaccourcis();
        vue.btnSignaler.setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY); // petite vibration : l'appui est bien pris en compte
            startActivity(new Intent(this, NouveauSignalementActivity.class));
        });
        vue.entete.boiteCloche.setVisibility(View.VISIBLE);
        vue.entete.btnCloche.setOnClickListener(v -> startActivity(new Intent(this, NotificationsActivity.class)));
        vue.carteResponsable.setVisibility(moi.estGestionnaire() ? View.VISIBLE : View.GONE);
        vue.carteResponsable.setOnClickListener(v -> startActivity(new Intent(this, TableauBordActivity.class)));
        vue.kpiOuverts.libelle.setText(R.string.accueil_ouverts);
        vue.kpiCritiques.libelle.setText(R.string.accueil_critiques);
        vue.kpiRetard.libelle.setText(R.string.accueil_en_retard);

        NotificationService.enregistrerJetonCourant();
        demanderPermissionNotifications();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (vue != null) vue.barreDuBas.setSelectedItemId(R.id.nav_accueil);
    }

    /** Les écouteurs temps réel ne tournent que quand l'écran est visible (économie de lectures). */
    @Override
    protected void onStart() {
        super.onStart();
        if (moi == null) return;
        UiUtils.configurerBarreDuBas(this, vue.barreDuBas, R.id.nav_accueil);
        ecouteCloche = FirebaseConfig.ecouterNonLues(new FirebaseConfig.Resultat<Integer>() {
            @Override public void succes(Integer n) { afficherBadge(n); }
            @Override public void echec(String message) { }
        });
        if (moi.estGestionnaire()) {
            ecouteIncidents = FirebaseConfig.ecouterIncidentsNonClos(new FirebaseConfig.Resultat<List<Incident>>() {
                @Override public void succes(List<Incident> liste) { afficherVueResponsable(liste); }
                @Override public void echec(String message) { UiUtils.message(AccueilActivity.this, message); }
            });
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (ecouteCloche != null) ecouteCloche.remove();
        if (ecouteIncidents != null) ecouteIncidents.remove();
    }

    private void afficherEnTete() {
        String[] roles = getResources().getStringArray(R.array.roles);
        vue.avatar.setText(moi.initiale());
        vue.bonjour.setText(getString(R.string.accueil_bonjour, moi.prenom()));
        String entreprise = FirebaseConfig.entreprise != null ? FirebaseConfig.entreprise.nom : "";
        vue.roleEntreprise.setText(getString(R.string.accueil_role_entreprise,
                roles[Constantes.position(Constantes.ROLES, moi.role)], entreprise));
    }

    /** Raccourcis : différents selon le rôle (Notifications pour l'ouvrier, Tableau de bord pour le responsable). */
    private void configurerRaccourcis() {
        boolean gestionnaire = moi.estGestionnaire();
        int[] icones = {R.drawable.ic_list, R.drawable.ic_warning,
                gestionnaire ? R.drawable.ic_dashboard : R.drawable.ic_notifications, R.drawable.ic_person};
        int[] titres = {R.string.raccourci_mes_signalements, R.string.raccourci_incidents_recents,
                gestionnaire ? R.string.raccourci_tableau_bord : R.string.raccourci_notifications, R.string.nav_profil};
        RaccourciAdapter adapter = new RaccourciAdapter(icones, titres);
        vue.grilleRaccourcis.setAdapter(adapter);
        adapter.ajusterHauteur(vue.grilleRaccourcis); // hauteur selon la police du téléphone
        vue.grilleRaccourcis.setOnItemClickListener((parent, v, position, id) -> {
            Intent intent;
            if (position == 0) {
                intent = new Intent(this, ListeIncidentsActivity.class).putExtra(Constantes.EXTRA_MES_SIGNALEMENTS, true);
            } else if (position == 1) {
                intent = new Intent(this, ListeIncidentsActivity.class).putExtra(Constantes.EXTRA_MES_SIGNALEMENTS, false);
            } else if (position == 2) {
                intent = new Intent(this, gestionnaire ? TableauBordActivity.class : NotificationsActivity.class);
            } else {
                intent = new Intent(this, ProfilActivity.class);
            }
            startActivity(intent);
        });
    }

    /** Compte les incidents ouverts, critiques et en retard (calcul sur la liste reçue en temps réel). */
    private void afficherVueResponsable(List<Incident> nonClos) {
        int ouverts = 0, critiques = 0, enRetard = 0;
        Date maintenant = new Date();
        for (Incident i : nonClos) {
            if (Constantes.STATUT_OUVERT.equals(i.statut)) ouverts++;
            if ("CRITIQUE".equals(i.gravite)) critiques++;
            if (i.estEnRetard(maintenant)) enRetard++;
        }
        vue.kpiOuverts.valeur.setText(String.valueOf(ouverts));
        vue.kpiCritiques.valeur.setText(String.valueOf(critiques));
        vue.kpiRetard.valeur.setText(String.valueOf(enRetard));
    }

    private void afficherBadge(int nonLues) {
        vue.entete.badgeCloche.setVisibility(nonLues > 0 ? View.VISIBLE : View.GONE);
        vue.entete.badgeCloche.setText(nonLues > 9 ? "9+" : String.valueOf(nonLues));
        vue.entete.btnCloche.setContentDescription(getString(R.string.cd_cloche, nonLues));
    }

    /** Après la connexion, on explique pourquoi on demande la permission « notifications ». */
    private void demanderPermissionNotifications() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return;
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED) return;
        if (!getSharedPreferences("safework", MODE_PRIVATE).getBoolean("permission_notif_demandee", false)) {
            getSharedPreferences("safework", MODE_PRIVATE).edit().putBoolean("permission_notif_demandee", true).apply();
            new MaterialAlertDialogBuilder(this)
                    .setTitle(R.string.permission_notif_titre)
                    .setMessage(R.string.permission_notif_texte)
                    .setPositiveButton(R.string.permission_continuer,
                            (d, w) -> permissionNotifications.launch(Manifest.permission.POST_NOTIFICATIONS))
                    .setNegativeButton(R.string.action_annuler, null)
                    .show();
        }
    }
}
