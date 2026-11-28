package com.safework.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.splashscreen.SplashScreen;

import com.safework.app.R;
import com.safework.app.config.FirebaseConfig;
import com.safework.app.databinding.ActivityConnexionBinding;
import com.safework.app.models.Utilisateur;
import com.safework.app.utils.Constantes;
import com.safework.app.utils.UiUtils;

/**
 * Écran 1 — Connexion.
 * Affiche l'écran de démarrage (SplashScreen du thème), la présentation au premier lancement,
 * puis le formulaire de connexion. Si l'utilisateur est déjà connecté, on passe directement à l'accueil.
 */
public class ConnexionActivity extends AppCompatActivity {

    private ActivityConnexionBinding vue;
    /** Le splash reste affiché tant qu'on vérifie la session. */
    private boolean verificationEnCours = true;
    private int etapeIntro = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        SplashScreen.installSplashScreen(this).setKeepOnScreenCondition(() -> verificationEnCours);
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        vue = ActivityConnexionBinding.inflate(getLayoutInflater());
        setContentView(vue.getRoot());
        UiUtils.appliquerMarges(vue.racine);

        vue.btnConnexion.setOnClickListener(v -> seConnecter());
        vue.btnOublie.setOnClickListener(v -> motDePasseOublie());
        vue.btnCreerCompte.setOnClickListener(v -> startActivity(new Intent(this, InscriptionActivity.class)));
        vue.btnIntroSuivant.setOnClickListener(v -> etapeSuivanteIntro());

        // Connexion automatique : la session Firebase est gardée sur le téléphone
        if (FirebaseConfig.uid() != null) {
            ouvrirApplication();
        } else {
            verificationEnCours = false;
            if (UiUtils.premierLancement(this)) afficherIntro();
        }
    }

    /** Vérifie les champs puis se connecte avec Firebase Authentication. */
    private void seConnecter() {
        String email = UiUtils.texte(vue.saisieEmail.getText());
        String motDePasse = UiUtils.texte(vue.saisieMotDePasse.getText());
        vue.champEmail.setError(Patterns.EMAIL_ADDRESS.matcher(email).matches() ? null : getString(R.string.erreur_email_invalide));
        vue.champMotDePasse.setError(motDePasse.isEmpty() ? getString(R.string.erreur_champ_requis) : null);
        if (vue.champEmail.getError() != null || vue.champMotDePasse.getError() != null) return;

        chargement(true);
        FirebaseConfig.connexion(email, motDePasse, new FirebaseConfig.Resultat<Void>() {
            @Override public void succes(Void v) { ouvrirApplication(); }
            @Override public void echec(String message) {
                chargement(false);
                UiUtils.message(ConnexionActivity.this, message);
            }
        });
    }

    /** Lit le profil : accueil s'il a une entreprise, sinon étape « entreprise » de l'inscription. */
    private void ouvrirApplication() {
        FirebaseConfig.chargerProfil(new FirebaseConfig.Resultat<Utilisateur>() {
            @Override public void succes(Utilisateur u) {
                if (u == null) {
                    startActivity(new Intent(ConnexionActivity.this, InscriptionActivity.class)
                            .putExtra(Constantes.EXTRA_ETAPE, Constantes.ETAPE_ENTREPRISE));
                } else {
                    Intent accueil = new Intent(ConnexionActivity.this, AccueilActivity.class);
                    String incidentId = getIntent().getStringExtra(Constantes.EXTRA_INCIDENT_ID);
                    if (incidentId == null) {
                        startActivity(accueil);
                    } else {
                        // Ouvert depuis une notification : accueil puis détail de l'incident
                        startActivities(new Intent[]{accueil, new Intent(ConnexionActivity.this, DetailIncidentActivity.class)
                                .putExtra(Constantes.EXTRA_INCIDENT_ID, incidentId)});
                    }
                }
                finish();
            }
            @Override public void echec(String message) {
                verificationEnCours = false;
                chargement(false);
                FirebaseConfig.deconnexion();
                UiUtils.message(ConnexionActivity.this, message);
            }
        });
    }

    /** Envoie l'e-mail de réinitialisation à l'adresse saisie. */
    private void motDePasseOublie() {
        String email = UiUtils.texte(vue.saisieEmail.getText());
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            vue.champEmail.setError(getString(R.string.connexion_saisir_email));
            return;
        }
        FirebaseConfig.motDePasseOublie(email, new FirebaseConfig.Resultat<Void>() {
            @Override public void succes(Void v) {
                UiUtils.message(ConnexionActivity.this, getString(R.string.connexion_email_reinit, email));
            }
            @Override public void echec(String message) { UiUtils.message(ConnexionActivity.this, message); }
        });
    }

    // ---------- Présentation du premier lancement (3 messages) ----------

    private static final int[] INTRO_TITRES = {R.string.intro_1_titre, R.string.intro_2_titre, R.string.intro_3_titre};
    private static final int[] INTRO_TEXTES = {R.string.intro_1_texte, R.string.intro_2_texte, R.string.intro_3_texte};

    private void afficherIntro() {
        vue.panneauIntro.setVisibility(View.VISIBLE);
        vue.introEtape.setText(getString(R.string.intro_etape, etapeIntro + 1));
        vue.introTitre.setText(INTRO_TITRES[etapeIntro]);
        vue.introTexte.setText(INTRO_TEXTES[etapeIntro]);
        vue.btnIntroSuivant.setText(etapeIntro == 2 ? R.string.action_commencer : R.string.action_suivant);
    }

    private void etapeSuivanteIntro() {
        if (etapeIntro < 2) {
            etapeIntro++;
            afficherIntro();
        } else {
            vue.panneauIntro.setVisibility(View.GONE);
            UiUtils.presentationVue(this);
        }
    }

    private void chargement(boolean actif) {
        vue.chargement.setVisibility(actif ? View.VISIBLE : View.INVISIBLE);
        vue.btnConnexion.setEnabled(!actif);
    }

}
