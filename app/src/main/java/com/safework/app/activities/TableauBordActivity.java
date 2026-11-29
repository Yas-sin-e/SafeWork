package com.safework.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.github.mikephil.charting.formatter.ValueFormatter;
import com.google.firebase.firestore.ListenerRegistration;
import com.safework.app.R;
import com.safework.app.config.FirebaseConfig;
import com.safework.app.databinding.ActivityTableauBordBinding;
import com.safework.app.ia.AIService;
import com.safework.app.models.Incident;
import com.safework.app.models.Zone;
import com.safework.app.utils.Constantes;
import com.safework.app.utils.DateUtils;
import com.safework.app.utils.UiUtils;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Écran 7 — Tableau de bord (Responsable / Admin).
 * Lit les incidents de la période (une seule lecture, gardée 5 minutes en cache pour le quota gratuit),
 * calcule les indicateurs en Java et dessine les graphiques avec MPAndroidChart.
 */
public class TableauBordActivity extends AppCompatActivity {

    private static final long JOUR = 24L * 3600 * 1000;
    private static final long CACHE_MS = 5 * 60 * 1000;
    /** Cache partagé : période → incidents, et l'heure de lecture. */
    private static List<Incident> cacheIncidents;
    private static int cachePeriode = -1;
    private static long cacheHeure;

    /** Affiche « 3 » au lieu de « 3.00 » sur les graphiques. */
    private static final ValueFormatter ENTIER = new ValueFormatter() {
        @Override public String getFormattedValue(float valeur) { return String.valueOf(Math.round(valeur)); }
    };

    private ActivityTableauBordBinding vue;
    private ListenerRegistration ecouteZones;
    private final List<Zone> zones = new ArrayList<>();
    private String chiffresPourIA = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!UiUtils.verifierSession(this)) return;
        if (!FirebaseConfig.utilisateur.estGestionnaire()) { finish(); return; }   // réservé aux responsables
        EdgeToEdge.enable(this);
        vue = ActivityTableauBordBinding.inflate(getLayoutInflater());
        setContentView(vue.getRoot());
        UiUtils.appliquerMarges(vue.racine);

        vue.kpiTemps.libelle.setText(R.string.tdb_temps_moyen);
        vue.kpiResolus.libelle.setText(R.string.tdb_resolus);
        vue.kpiOuverts.libelle.setText(R.string.tdb_ouverts);
        vue.kpiCritiques.libelle.setText(R.string.tdb_critiques);
        UiUtils.remplirSpinner(vue.spinnerPeriode, R.array.filtre_periodes);
        vue.spinnerPeriode.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> p, View v, int pos, long id) { charger(pos); }
            @Override public void onNothingSelected(AdapterView<?> p) { }
        });
        vue.btnVoirZone.setOnClickListener(v -> voirZone());
        vue.btnResume.setOnClickListener(v -> genererResume());
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (vue == null) return;
        UiUtils.configurerBarreDuBas(this, vue.barreDuBas, R.id.nav_tableau_bord);
        ecouteZones = FirebaseConfig.ecouterZones(new FirebaseConfig.Resultat<List<Zone>>() {
            @Override public void succes(List<Zone> liste) {
                zones.clear();
                zones.addAll(liste);
                UiUtils.remplirSpinner(vue.spinnerZone, zones);
            }
            @Override public void echec(String message) { }
        });
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (ecouteZones != null) ecouteZones.remove();
    }

    /** Lit les incidents de la période choisie (0 = tout, 1 = 7 jours, 2 = 30 jours), avec cache de 5 min. */
    private void charger(int periode) {
        if (cacheIncidents != null && cachePeriode == periode && System.currentTimeMillis() - cacheHeure < CACHE_MS) {
            calculer(cacheIncidents, periode);
            return;
        }
        Date debut = periode == 1 ? new Date(System.currentTimeMillis() - 7 * JOUR)
                : periode == 2 ? new Date(System.currentTimeMillis() - 30 * JOUR) : null;
        FirebaseConfig.chargerIncidentsDepuis(debut, new FirebaseConfig.Resultat<List<Incident>>() {
            @Override public void succes(List<Incident> liste) {
                cacheIncidents = liste;
                cachePeriode = periode;
                cacheHeure = System.currentTimeMillis();
                calculer(liste, periode);
            }
            @Override public void echec(String message) { UiUtils.message(TableauBordActivity.this, message); }
        });
    }

    /** Calcule les indicateurs et remplit les graphiques. */
    private void calculer(List<Incident> incidents, int periode) {
        int clos = 0, ouverts = 0, critiques = 0;
        long totalMinutes = 0;
        Map<String, Integer> parZone = new LinkedHashMap<>();
        int[] parGravite = new int[Constantes.GRAVITES.length];
        for (Incident i : incidents) {
            if (i.estClos()) {
                clos++;
                if (i.dureeResolutionMinutes != null) totalMinutes += i.dureeResolutionMinutes;
            } else {
                if (Constantes.STATUT_OUVERT.equals(i.statut)) ouverts++;
                if ("CRITIQUE".equals(i.gravite)) critiques++;
            }
            String zone = i.zoneNom == null ? getString(R.string.sans_zone) : i.zoneNom;
            Integer n = parZone.get(zone);
            parZone.put(zone, n == null ? 1 : n + 1);
            parGravite[Constantes.position(Constantes.GRAVITES, i.gravite)]++;
        }
        int total = incidents.size();
        double moyenne = clos == 0 ? 0 : (double) totalMinutes / clos;
        int pourcentage = total == 0 ? 0 : clos * 100 / total;

        vue.kpiTemps.valeur.setText(clos == 0 ? getString(R.string.tiret) : DateUtils.duree(moyenne));
        vue.kpiResolus.valeur.setText(getString(R.string.tdb_pourcentage, pourcentage));
        vue.kpiOuverts.valeur.setText(String.valueOf(ouverts));
        vue.kpiCritiques.valeur.setText(String.valueOf(critiques));

        dessinerZones(parZone);
        dessinerGravites(parGravite);
        dessinerEvolution(incidents, periode == 1 ? 7 : 30);

        // Seuls des chiffres sont envoyés à l'IA (aucun nom, aucune photo)
        chiffresPourIA = total + " incidents, " + ouverts + " ouverts, " + critiques + " critiques non résolus, "
                + pourcentage + " % résolus, temps moyen de résolution " + DateUtils.duree(moyenne)
                + ", incidents par zone " + parZone;
        afficherResumeEnCache(incidents, periode);
    }

    private void dessinerZones(Map<String, Integer> parZone) {
        List<BarEntry> barres = new ArrayList<>();
        List<String> noms = new ArrayList<>(parZone.keySet());
        for (int i = 0; i < noms.size(); i++) barres.add(new BarEntry(i, parZone.get(noms.get(i))));
        BarDataSet donnees = new BarDataSet(barres, "");
        donnees.setColor(ContextCompat.getColor(this, R.color.sw_orange_500));
        styliserBarres(vue.graphiqueZones, new BarData(donnees), noms);
    }

    /** Donut avec les couleurs officielles des gravités. */
    private void dessinerGravites(int[] parGravite) {
        String[] libelles = getResources().getStringArray(R.array.gravites);
        List<PieEntry> parts = new ArrayList<>();
        List<Integer> couleurs = new ArrayList<>();
        for (int i = 0; i < parGravite.length; i++) {
            if (parGravite[i] == 0) continue;
            parts.add(new PieEntry(parGravite[i], libelles[i]));
            couleurs.add(ContextCompat.getColor(this, Constantes.couleurGravite(Constantes.GRAVITES[i])));
        }
        PieDataSet donnees = new PieDataSet(parts, "");
        donnees.setColors(couleurs);
        donnees.setValueTextSize(14f);
        donnees.setValueFormatter(ENTIER);
        donnees.setValueTextColor(ContextCompat.getColor(this, R.color.sw_navy_900));
        int texte = ContextCompat.getColor(this, R.color.sw_text_primary);
        vue.graphiqueGravites.setData(new PieData(donnees));
        vue.graphiqueGravites.setHoleRadius(55f);
        vue.graphiqueGravites.setTransparentCircleRadius(0f);
        vue.graphiqueGravites.setHoleColor(ContextCompat.getColor(this, R.color.sw_surface));
        vue.graphiqueGravites.setEntryLabelColor(ContextCompat.getColor(this, R.color.sw_navy_900));
        vue.graphiqueGravites.getLegend().setTextColor(texte);
        vue.graphiqueGravites.getLegend().setTextSize(13f);
        vue.graphiqueGravites.getDescription().setEnabled(false);
        vue.graphiqueGravites.setNoDataText(getString(R.string.tdb_aucune_donnee));
        vue.graphiqueGravites.setNoDataTextColor(texte);
        if (parts.isEmpty()) vue.graphiqueGravites.clear();
        vue.graphiqueGravites.invalidate();
    }

    /** Nombre de signalements par jour sur les N derniers jours. */
    private void dessinerEvolution(List<Incident> incidents, int jours) {
        SimpleDateFormat format = new SimpleDateFormat("dd/MM", Locale.FRANCE);
        Map<String, Integer> parJour = new LinkedHashMap<>();
        for (int i = jours - 1; i >= 0; i--) parJour.put(format.format(new Date(System.currentTimeMillis() - i * JOUR)), 0);
        for (Incident i : incidents) {
            if (i.dateCreation == null) continue;
            String jour = format.format(i.dateCreation);
            if (parJour.containsKey(jour)) parJour.put(jour, parJour.get(jour) + 1);
        }
        List<String> noms = new ArrayList<>(parJour.keySet());
        List<BarEntry> barres = new ArrayList<>();
        for (int i = 0; i < noms.size(); i++) barres.add(new BarEntry(i, parJour.get(noms.get(i))));
        BarDataSet donnees = new BarDataSet(barres, "");
        donnees.setColor(ContextCompat.getColor(this, R.color.sw_statut_ouvert));
        donnees.setDrawValues(false);
        styliserBarres(vue.graphiqueEvolution, new BarData(donnees), noms);
    }

    /** Réglages communs des graphiques en barres (couleurs du thème, pas de légende). */
    private void styliserBarres(BarChart graphique, BarData donnees, List<String> noms) {
        int texte = ContextCompat.getColor(this, R.color.sw_text_primary);
        donnees.setValueTextColor(texte);
        donnees.setValueTextSize(12f);
        donnees.setValueFormatter(ENTIER);
        donnees.setBarWidth(0.6f);
        graphique.setData(donnees);
        graphique.getDescription().setEnabled(false);
        graphique.getLegend().setEnabled(false);
        graphique.getAxisRight().setEnabled(false);
        graphique.getAxisLeft().setAxisMinimum(0f);
        graphique.getAxisLeft().setGranularity(1f);
        graphique.getAxisLeft().setTextColor(texte);
        XAxis x = graphique.getXAxis();
        x.setPosition(XAxis.XAxisPosition.BOTTOM);
        x.setGranularity(1f);
        x.setDrawGridLines(false);
        x.setTextColor(texte);
        x.setValueFormatter(new IndexAxisValueFormatter(noms));
        graphique.setNoDataText(getString(R.string.tdb_aucune_donnee));
        graphique.setNoDataTextColor(texte);
        graphique.setFitBars(true);
        graphique.invalidate();
    }

    /** Parcours D : ouvre la liste filtrée sur la zone choisie. */
    private void voirZone() {
        Zone zone = (Zone) vue.spinnerZone.getSelectedItem();
        if (zone == null) return;
        startActivity(new Intent(this, ListeIncidentsActivity.class).putExtra(Constantes.EXTRA_ZONE_ID, zone.id));
    }

    /**
     * Affiche le résumé IA enregistré seulement s'il est encore vrai : moins de 24 h, période
     * « Toutes les dates », et AUCUN incident créé ou modifié depuis. Sinon on le cache : un résumé
     * qui parle d'« un seul incident » alors qu'il y en a quatre induirait le responsable en erreur.
     */
    private void afficherResumeEnCache(List<Incident> incidents, int periode) {
        Date date = FirebaseConfig.entreprise == null ? null : FirebaseConfig.entreprise.dateResumeIA;
        String resume = FirebaseConfig.entreprise == null ? null : FirebaseConfig.entreprise.resumeIA;
        if (resumeEncoreValable(resume, date, derniereModification(incidents), periode, System.currentTimeMillis())) {
            afficherResume(resume);
        } else {
            vue.texteResume.setVisibility(View.GONE);
            vue.mentionResume.setVisibility(View.GONE);
        }
    }

    /** Date du dernier incident créé ou modifié (null s'il n'y en a aucun). */
    public static Date derniereModification(List<Incident> incidents) {
        Date max = null;
        for (Incident i : incidents) {
            for (Date d : new Date[]{i.dateCreation, i.dateMiseAJour}) {
                if (d != null && (max == null || d.after(max))) max = d;
            }
        }
        return max;
    }

    /** Règle testée unitairement : le résumé en cache décrit-il encore les chiffres affichés ? */
    public static boolean resumeEncoreValable(String resume, Date dateResume, Date derniereModif, int periode, long maintenant) {
        if (resume == null || dateResume == null || periode != 0) return false;
        if (maintenant - dateResume.getTime() >= JOUR) return false;
        return derniereModif == null || !derniereModif.after(dateResume);
    }

    private void genererResume() {
        vue.btnResume.setEnabled(false);
        vue.texteResume.setVisibility(View.VISIBLE);
        vue.texteResume.setText(R.string.signalement_analyse_en_cours);
        new AIService(this).resumerStatistiques(chiffresPourIA, new FirebaseConfig.Resultat<String>() {
            @Override public void succes(String texte) {
                vue.btnResume.setEnabled(true);
                afficherResume(texte);
                FirebaseConfig.enregistrerResumeIA(texte);
            }
            @Override public void echec(String message) {
                vue.btnResume.setEnabled(true);
                vue.texteResume.setText(message);
            }
        });
    }

    private void afficherResume(String texte) {
        vue.texteResume.setText(texte);
        vue.texteResume.setVisibility(View.VISIBLE);
        vue.mentionResume.setVisibility(View.VISIBLE);
    }
}
