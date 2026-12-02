package com.safework.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.AdapterView;
import android.widget.Spinner;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.firebase.firestore.ListenerRegistration;
import com.safework.app.R;
import com.safework.app.adapters.IncidentAdapter;
import com.safework.app.config.FirebaseConfig;
import com.safework.app.databinding.ActivityListeIncidentsBinding;
import com.safework.app.models.Incident;
import com.safework.app.models.Zone;
import com.safework.app.utils.Constantes;
import com.safework.app.utils.UiUtils;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Écran 5 — Liste des incidents, mise à jour en temps réel.
 * Recherche, filtres (Spinner : statut, gravité, zone, type, période), tri, « mes signalements »
 * et pagination par 20. Un clic sur une carte ouvre le détail (incidentId passé dans l'Intent).
 */
public class ListeIncidentsActivity extends AppCompatActivity {

    /** Message à afficher en arrivant (ex. « Signalement envoyé »). */
    public static final String EXTRA_MESSAGE = "message";
    private static final int PAGE = 20;
    private static final long JOUR = 24L * 3600 * 1000;

    private ActivityListeIncidentsBinding vue;
    private IncidentAdapter adapter;
    private ListenerRegistration ecouteIncidents, ecouteZones;
    private final List<Incident> tous = new ArrayList<>();
    private final List<Zone> zones = new ArrayList<>();
    private int limite = PAGE;
    private String zoneDemandee;   // zone reçue du tableau de bord

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!UiUtils.verifierSession(this)) return;
        EdgeToEdge.enable(this);
        vue = ActivityListeIncidentsBinding.inflate(getLayoutInflater());
        setContentView(vue.getRoot());
        UiUtils.appliquerMarges(vue.racine);

        boolean mes = getIntent().getBooleanExtra(Constantes.EXTRA_MES_SIGNALEMENTS, false);
        zoneDemandee = getIntent().getStringExtra(Constantes.EXTRA_ZONE_ID);
        vue.interrupteurMes.setChecked(mes);
        vue.titre.setText(mes ? R.string.liste_titre_mes : R.string.liste_titre_tous);
        vue.etatVide.texteVide.setText(R.string.liste_vide);

        // RecyclerView = LayoutManager (liste verticale) + Adapter
        adapter = new IncidentAdapter(incident -> startActivity(new Intent(this, DetailIncidentActivity.class)
                .putExtra(Constantes.EXTRA_INCIDENT_ID, incident.id)));
        vue.listeIncidents.setLayoutManager(new LinearLayoutManager(this));
        vue.listeIncidents.setHasFixedSize(true); // la taille de la liste ne dépend pas de son contenu : moins de calculs
        vue.listeIncidents.setAdapter(adapter);

        UiUtils.remplirSpinner(vue.filtreStatut, R.array.filtre_statuts);
        UiUtils.remplirSpinner(vue.filtreGravite, R.array.filtre_gravites);
        UiUtils.remplirSpinner(vue.filtreType, R.array.filtre_types);
        UiUtils.remplirSpinner(vue.filtrePeriode, R.array.filtre_periodes);
        UiUtils.remplirSpinner(vue.tri, R.array.tris);
        for (Spinner s : new Spinner[]{vue.filtreStatut, vue.filtreGravite, vue.filtreZone, vue.filtreType, vue.filtrePeriode, vue.tri}) {
            s.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                @Override public void onItemSelected(AdapterView<?> p, View v, int pos, long id) { afficher(); }
                @Override public void onNothingSelected(AdapterView<?> p) { }
            });
        }
        vue.interrupteurMes.setOnCheckedChangeListener((b, coche) -> {
            vue.titre.setText(coche ? R.string.liste_titre_mes : R.string.liste_titre_tous);
            afficher();
        });
        vue.saisieRecherche.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { afficher(); }
            @Override public void afterTextChanged(Editable s) { }
        });
        vue.btnPlus.setOnClickListener(v -> {
            limite += PAGE;
            ecouterIncidents();
        });

        String message = getIntent().getStringExtra(EXTRA_MESSAGE);
        if (message != null) UiUtils.message(this, message);
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (vue == null) return;
        UiUtils.configurerBarreDuBas(this, vue.barreDuBas, R.id.nav_incidents);
        ecouterIncidents();
        ecouteZones = FirebaseConfig.ecouterZones(new FirebaseConfig.Resultat<List<Zone>>() {
            @Override public void succes(List<Zone> liste) { remplirFiltreZones(liste); }
            @Override public void echec(String message) { }
        });
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (ecouteIncidents != null) ecouteIncidents.remove();
        if (ecouteZones != null) ecouteZones.remove();
    }

    /** (Ré)ouvre l'écoute temps réel avec la limite actuelle. */
    private void ecouterIncidents() {
        if (ecouteIncidents != null) ecouteIncidents.remove();
        ecouteIncidents = FirebaseConfig.ecouterIncidents(limite, new FirebaseConfig.Resultat<List<Incident>>() {
            @Override public void succes(List<Incident> liste) {
                vue.chargement.setVisibility(View.GONE);
                tous.clear();
                tous.addAll(liste);
                vue.btnPlus.setVisibility(liste.size() >= limite ? View.VISIBLE : View.GONE);
                afficher();
            }
            @Override public void echec(String message) {
                vue.chargement.setVisibility(View.GONE);
                UiUtils.message(ListeIncidentsActivity.this, message);
            }
        });
    }

    /** Spinner des zones : « Toutes les zones » puis les zones de l'entreprise. */
    private void remplirFiltreZones(List<Zone> liste) {
        zones.clear();
        Zone toutes = new Zone(getString(R.string.filtre_toutes_zones));
        zones.add(toutes);
        zones.addAll(liste);
        UiUtils.remplirSpinner(vue.filtreZone, zones);
        for (int i = 1; i < zones.size(); i++) {
            if (zones.get(i).id.equals(zoneDemandee)) vue.filtreZone.setSelection(i);
        }
        zoneDemandee = null;
    }

    /** Applique la recherche, les filtres et le tri sur les incidents reçus, puis met à jour la liste. */
    private void afficher() {
        String recherche = UiUtils.texte(vue.saisieRecherche.getText()).toLowerCase(Locale.FRENCH);
        int statut = vue.filtreStatut.getSelectedItemPosition();
        int gravite = vue.filtreGravite.getSelectedItemPosition();
        int type = vue.filtreType.getSelectedItemPosition();
        int periode = vue.filtrePeriode.getSelectedItemPosition();
        int zone = vue.filtreZone.getSelectedItemPosition();
        boolean mes = vue.interrupteurMes.isChecked();
        long depuis = periode == 1 ? System.currentTimeMillis() - 7 * JOUR
                : periode == 2 ? System.currentTimeMillis() - 30 * JOUR : 0;

        List<Incident> resultat = new ArrayList<>();
        for (Incident i : tous) {
            if (mes && !FirebaseConfig.uid().equals(i.auteurId)) continue;
            if (statut > 0 && !Constantes.STATUTS[statut - 1].equals(i.statut)) continue;
            if (gravite > 0 && !Constantes.GRAVITES[gravite - 1].equals(i.gravite)) continue;
            if (type > 0 && !Constantes.TYPES[type - 1].equals(i.type)) continue;
            if (zone > 0 && zone < zones.size() && !zones.get(zone).id.equals(i.zoneId)) continue;
            if (depuis > 0 && i.dateCreation != null && i.dateCreation.before(new Date(depuis))) continue;
            if (!recherche.isEmpty() && !contient(i, recherche)) continue;
            resultat.add(i);
        }
        if (vue.tri.getSelectedItemPosition() == 1) {
            // Plus graves d'abord (l'ordre des gravités dans Constantes va de la moins à la plus grave)
            resultat.sort((a, b) -> Constantes.position(Constantes.GRAVITES, b.gravite)
                    - Constantes.position(Constantes.GRAVITES, a.gravite));
        }
        adapter.setIncidents(resultat);
        boolean vide = resultat.isEmpty() && vue.chargement.getVisibility() != View.VISIBLE;
        vue.etatVide.getRoot().setVisibility(vide ? View.VISIBLE : View.GONE);
    }

    private static boolean contient(Incident i, String recherche) {
        String texte = (i.description + " " + i.zoneNom + " " + i.auteurNom + " " + i.adresse).toLowerCase(Locale.FRENCH);
        return texte.contains(recherche);
    }
}
