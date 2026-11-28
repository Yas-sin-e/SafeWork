package com.safework.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.firestore.ListenerRegistration;
import com.safework.app.R;
import com.safework.app.adapters.MembreAdapter;
import com.safework.app.config.FirebaseConfig;
import com.safework.app.databinding.ActivityAdminBinding;
import com.safework.app.models.Utilisateur;
import com.safework.app.models.Zone;
import com.safework.app.utils.Constantes;
import com.safework.app.utils.UiUtils;

import java.util.List;

/**
 * Écran 10 — Administration (Admin uniquement) :
 * générer et partager un code d'invitation, gérer les membres (rôle, actif) et les zones.
 */
public class AdminActivity extends AppCompatActivity {

    private ActivityAdminBinding vue;
    private MembreAdapter adapter;
    private ListenerRegistration ecouteMembres, ecouteZones;
    private String dernierCode;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!UiUtils.verifierSession(this)) return;
        if (!FirebaseConfig.utilisateur.estAdmin()) { finish(); return; }
        EdgeToEdge.enable(this);
        vue = ActivityAdminBinding.inflate(getLayoutInflater());
        setContentView(vue.getRoot());
        UiUtils.appliquerMarges(vue.racine);

        vue.entete.btnRetour.setVisibility(View.VISIBLE);
        vue.entete.btnRetour.setOnClickListener(v -> finish());
        UiUtils.remplirSpinner(vue.spinnerRole, R.array.roles);

        adapter = new MembreAdapter(FirebaseConfig.uid(), (membre, role, actif) ->
                FirebaseConfig.modifierMembre(membre.uid, role, actif, new FirebaseConfig.Resultat<Void>() {
                    @Override public void succes(Void v) { UiUtils.message(AdminActivity.this, R.string.admin_modifie); }
                    @Override public void echec(String message) { UiUtils.message(AdminActivity.this, message); }
                }));
        vue.listeMembres.setLayoutManager(new LinearLayoutManager(this));
        vue.listeMembres.setAdapter(adapter);

        vue.btnGenerer.setOnClickListener(v -> genererCode());
        vue.btnPartager.setOnClickListener(v -> partagerCode());
        vue.btnAjouterZone.setOnClickListener(v -> ajouterZone());
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (vue == null) return;
        ecouteMembres = FirebaseConfig.ecouterMembres(new FirebaseConfig.Resultat<List<Utilisateur>>() {
            @Override public void succes(List<Utilisateur> liste) { adapter.setMembres(liste); }
            @Override public void echec(String message) { UiUtils.message(AdminActivity.this, message); }
        });
        ecouteZones = FirebaseConfig.ecouterZones(new FirebaseConfig.Resultat<List<Zone>>() {
            @Override public void succes(List<Zone> liste) { afficherZones(liste); }
            @Override public void echec(String message) { }
        });
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (ecouteMembres != null) ecouteMembres.remove();
        if (ecouteZones != null) ecouteZones.remove();
    }

    /** Crée un code de 8 caractères pour le rôle choisi (7 jours, 5 utilisations). */
    private void genererCode() {
        String role = Constantes.ROLES[vue.spinnerRole.getSelectedItemPosition()];
        vue.btnGenerer.setEnabled(false);
        FirebaseConfig.creerInvitation(role, new FirebaseConfig.Resultat<String>() {
            @Override public void succes(String code) {
                vue.btnGenerer.setEnabled(true);
                dernierCode = code;
                vue.code.setText(code);
                vue.carteCode.setVisibility(View.VISIBLE);
            }
            @Override public void echec(String message) {
                vue.btnGenerer.setEnabled(true);
                UiUtils.message(AdminActivity.this, message);
            }
        });
    }

    /** Partage le code par SMS, e-mail, WhatsApp… (Intent de partage Android). */
    private void partagerCode() {
        if (dernierCode == null) return;
        String role = vue.spinnerRole.getSelectedItem().toString();
        Intent partage = new Intent(Intent.ACTION_SEND).setType("text/plain")
                .putExtra(Intent.EXTRA_TEXT, getString(R.string.admin_partage_texte, dernierCode, role));
        startActivity(Intent.createChooser(partage, getString(R.string.admin_partager)));
    }

    private void ajouterZone() {
        String nom = UiUtils.texte(vue.saisieZone.getText());
        if (nom.isEmpty()) return;
        FirebaseConfig.ajouterZone(nom, new FirebaseConfig.Resultat<Void>() {
            @Override public void succes(Void v) { vue.saisieZone.setText(""); }
            @Override public void echec(String message) { UiUtils.message(AdminActivity.this, message); }
        });
    }

    /** Une ligne par zone ; appui long pour la désactiver. */
    private void afficherZones(List<Zone> zones) {
        vue.listeZones.removeAllViews();
        for (Zone z : zones) {
            TextView ligne = (TextView) getLayoutInflater().inflate(R.layout.item_spinner, vue.listeZones, false);
            ligne.setText(z.nom);
            ligne.setOnLongClickListener(v -> {
                new MaterialAlertDialogBuilder(this)
                        .setMessage(getString(R.string.admin_zone_desactiver, z.nom))
                        .setNegativeButton(R.string.action_annuler, null)
                        .setPositiveButton(R.string.action_confirmer, (d, w) ->
                                FirebaseConfig.desactiverZone(z.id, new FirebaseConfig.Resultat<Void>() {
                                    @Override public void succes(Void x) { }
                                    @Override public void echec(String message) { UiUtils.message(AdminActivity.this, message); }
                                }))
                        .show();
                return true;
            });
            vue.listeZones.addView(ligne);
        }
    }
}
