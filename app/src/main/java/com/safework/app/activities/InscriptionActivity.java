package com.safework.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.safework.app.R;
import com.safework.app.config.FirebaseConfig;
import com.safework.app.databinding.ActivityInscriptionBinding;
import com.safework.app.models.Utilisateur;
import com.safework.app.utils.Constantes;
import com.safework.app.utils.UiUtils;

/**
 * Écran 2 — Inscription, en deux sections dans le même écran :
 *  1. créer le compte (nom, e-mail, mot de passe) ;
 *  2. rejoindre une entreprise avec un code d'invitation (le code fixe le rôle)
 *     OU créer son entreprise (on en devient l'administrateur).
 */
public class InscriptionActivity extends AppCompatActivity {

    private ActivityInscriptionBinding vue;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        vue = ActivityInscriptionBinding.inflate(getLayoutInflater());
        setContentView(vue.getRoot());
        UiUtils.appliquerMarges(vue.racine);

        vue.entete.btnRetour.setVisibility(View.VISIBLE);
        vue.entete.btnRetour.setOnClickListener(v -> retour());
        vue.btnCreerCompte.setOnClickListener(v -> creerCompte());
        vue.btnRejoindre.setOnClickListener(v -> rejoindre());
        vue.btnCreerEntreprise.setOnClickListener(v -> creerEntreprise());

        // Compte déjà créé mais sans entreprise : on va directement à la section 2
        if (Constantes.ETAPE_ENTREPRISE.equals(getIntent().getStringExtra(Constantes.EXTRA_ETAPE))) {
            afficherSectionEntreprise();
        }
    }

    /** Section 1 : vérifie les champs puis crée le compte Firebase. */
    private void creerCompte() {
        String nom = UiUtils.texte(vue.saisieNom.getText());
        String email = UiUtils.texte(vue.saisieEmail.getText());
        String mdp = UiUtils.texte(vue.saisieMotDePasse.getText());
        String confirmation = UiUtils.texte(vue.saisieConfirmation.getText());

        vue.champNom.setError(nom.isEmpty() ? getString(R.string.erreur_nom_requis) : null);
        vue.champEmail.setError(Patterns.EMAIL_ADDRESS.matcher(email).matches() ? null : getString(R.string.erreur_email_invalide));
        vue.champMotDePasse.setError(mdp.length() < 6 ? getString(R.string.erreur_mdp_court) : null);
        vue.champConfirmation.setError(mdp.equals(confirmation) ? null : getString(R.string.erreur_mdp_different));
        if (vue.champNom.getError() != null || vue.champEmail.getError() != null
                || vue.champMotDePasse.getError() != null || vue.champConfirmation.getError() != null) return;

        chargement(true);
        FirebaseConfig.inscription(nom, email, mdp, new FirebaseConfig.Resultat<Void>() {
            @Override public void succes(Void v) {
                chargement(false);
                afficherSectionEntreprise();
            }
            @Override public void echec(String message) {
                chargement(false);
                UiUtils.message(InscriptionActivity.this, message);
            }
        });
    }

    private void afficherSectionEntreprise() {
        vue.sectionCompte.setVisibility(View.GONE);
        vue.sectionEntreprise.setVisibility(View.VISIBLE);
    }

    /** Section 2a : rejoindre avec un code d'invitation. */
    private void rejoindre() {
        String code = UiUtils.texte(vue.saisieCode.getText());
        vue.champCode.setError(code.length() < 8 ? getString(R.string.erreur_code_invalide) : null);
        if (vue.champCode.getError() != null) return;
        chargement(true);
        FirebaseConfig.rejoindreEntreprise(code, finEtape());
    }

    /** Section 2b : créer son entreprise (l'utilisateur devient ADMIN). */
    private void creerEntreprise() {
        String nom = UiUtils.texte(vue.saisieNomEntreprise.getText());
        vue.champNomEntreprise.setError(nom.isEmpty() ? getString(R.string.erreur_champ_requis) : null);
        if (nom.isEmpty()) return;
        chargement(true);
        FirebaseConfig.creerEntreprise(nom, UiUtils.texte(vue.saisieSecteur.getText()), finEtape());
    }

    /** Après rejoindre / créer : on relit le profil puis on ouvre l'accueil. */
    private FirebaseConfig.Resultat<Void> finEtape() {
        return new FirebaseConfig.Resultat<Void>() {
            @Override public void succes(Void v) {
                FirebaseConfig.chargerProfil(new FirebaseConfig.Resultat<Utilisateur>() {
                    @Override public void succes(Utilisateur u) {
                        startActivity(new Intent(InscriptionActivity.this, AccueilActivity.class)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
                    }
                    @Override public void echec(String message) { erreur(message); }
                });
            }
            @Override public void echec(String message) { erreur(message); }
        };
    }

    /** Retour : si le compte est créé sans entreprise, on se déconnecte et on revient à la connexion. */
    private void retour() {
        if (vue.sectionEntreprise.getVisibility() == View.VISIBLE) {
            FirebaseConfig.deconnexion();
            startActivity(new Intent(this, ConnexionActivity.class)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
        }
        finish();
    }

    private void erreur(String message) {
        chargement(false);
        UiUtils.message(this, message);
    }

    private void chargement(boolean actif) {
        vue.chargement.setVisibility(actif ? View.VISIBLE : View.INVISIBLE);
        vue.btnCreerCompte.setEnabled(!actif);
        vue.btnRejoindre.setEnabled(!actif);
        vue.btnCreerEntreprise.setEnabled(!actif);
    }

}
