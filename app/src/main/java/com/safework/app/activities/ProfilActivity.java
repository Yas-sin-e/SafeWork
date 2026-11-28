package com.safework.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.safework.app.BuildConfig;
import com.safework.app.R;
import com.safework.app.config.FirebaseConfig;
import com.safework.app.databinding.ActivityProfilBinding;
import com.safework.app.models.Utilisateur;
import com.safework.app.utils.Constantes;
import com.safework.app.utils.UiUtils;

/**
 * Écran 9 — Profil : informations, thème clair/sombre, notifications on/off,
 * confidentialité, CGU, version, accès à l'administration (Admin), déconnexion et suppression du compte.
 */
public class ProfilActivity extends AppCompatActivity {

    private ActivityProfilBinding vue;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!UiUtils.verifierSession(this)) return;
        EdgeToEdge.enable(this);
        vue = ActivityProfilBinding.inflate(getLayoutInflater());
        setContentView(vue.getRoot());
        UiUtils.appliquerMarges(vue.racine);

        Utilisateur moi = FirebaseConfig.utilisateur;
        String[] roles = getResources().getStringArray(R.array.roles);
        vue.avatar.setText(moi.initiale());
        vue.nom.setText(moi.nom);
        vue.email.setText(moi.email);
        vue.badgeRole.setText(roles[Constantes.position(Constantes.ROLES, moi.role)]);
        vue.infoEntreprise.libelle.setText(R.string.profil_entreprise);
        vue.infoEntreprise.valeur.setText(FirebaseConfig.entreprise != null ? FirebaseConfig.entreprise.nom : "");
        vue.version.setText(getString(R.string.profil_version, BuildConfig.VERSION_NAME));

        vue.interrupteurTheme.setChecked(UiUtils.themeSombre(this));
        vue.interrupteurTheme.setOnCheckedChangeListener((b, sombre) -> UiUtils.choisirThemeSombre(this, sombre));
        vue.interrupteurNotifications.setChecked(UiUtils.notificationsActives(this));
        vue.interrupteurNotifications.setOnCheckedChangeListener((b, actif) -> UiUtils.activerNotifications(this, actif));

        vue.btnAdmin.setVisibility(moi.estAdmin() ? View.VISIBLE : View.GONE);
        vue.btnAdmin.setOnClickListener(v -> startActivity(new Intent(this, AdminActivity.class)));
        vue.btnConfidentialite.setOnClickListener(v -> afficherTexte(R.string.profil_confidentialite, R.string.texte_confidentialite));
        vue.btnCgu.setOnClickListener(v -> afficherTexte(R.string.profil_cgu, R.string.texte_cgu));
        vue.btnDeconnexion.setOnClickListener(v -> {
            FirebaseConfig.deconnexion();
            retourConnexion();
        });
        vue.btnSupprimer.setOnClickListener(v -> confirmerSuppression());
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (vue != null) UiUtils.configurerBarreDuBas(this, vue.barreDuBas, R.id.nav_profil);
    }

    private void afficherTexte(int titre, int texte) {
        new MaterialAlertDialogBuilder(this).setTitle(titre).setMessage(texte)
                .setPositiveButton(R.string.action_fermer, null).show();
    }

    /** Suppression du compte (RGPD) après confirmation. */
    private void confirmerSuppression() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.profil_supprimer_titre)
                .setMessage(R.string.profil_supprimer_message)
                .setNegativeButton(R.string.action_annuler, null)
                .setPositiveButton(R.string.profil_supprimer, (d, w) ->
                        FirebaseConfig.supprimerCompte(new FirebaseConfig.Resultat<Void>() {
                            @Override public void succes(Void v) { retourConnexion(); }
                            @Override public void echec(String message) { UiUtils.message(ProfilActivity.this, message); }
                        }))
                .show();
    }

    /** Revient à la connexion en vidant la pile des écrans. */
    private void retourConnexion() {
        startActivity(new Intent(this, ConnexionActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
        finish();
    }
}
