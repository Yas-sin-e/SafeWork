package com.safework.app.models;

import com.google.firebase.firestore.DocumentId;
import com.google.firebase.firestore.Exclude;
import com.google.firebase.firestore.ServerTimestamp;
import com.safework.app.utils.Constantes;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * Incident de sécurité (document « entreprises/{eid}/incidents/{id} »).
 * La photo n'est pas dans ce document (seulement son identifiant et une miniature),
 * pour que la liste reste légère.
 */
public class Incident {
    @DocumentId public String id;
    public String entrepriseId;
    public String type = "AUTRE";          // voir Constantes.TYPES
    public String gravite = "MOYENNE";     // voir Constantes.GRAVITES
    public String description;
    public String photoId;                 // document « photos/{photoId} »
    public String miniatureBase64;         // petite image (≤ 20 Ko) pour la liste
    public Double latitude;
    public Double longitude;
    public String adresse;
    public String zoneId;
    public String zoneNom;
    public String statut = "OUVERT";       // OUVERT → EN_TRAITEMENT → CLOS
    public String auteurId;
    public String auteurNom;
    public String responsableId;           // responsable qui « traite » l'incident
    public Date echeanceAction;            // copie de l'échéance de l'action (incidents en retard)
    @ServerTimestamp public Date dateCreation;
    @ServerTimestamp public Date dateMiseAJour;
    public Date dateCloture;
    public Long dureeResolutionMinutes;    // rempli à la clôture, pour le tableau de bord
    public List<String> labelsIA = new ArrayList<>();
    public String analyseIA;               // réponse brute de Gemini au signalement (traçabilité)
    public String suggestionIA;            // actions correctives proposées par Gemini (écran Détail)
    public boolean valideParUtilisateur;   // l'utilisateur a vérifié les propositions de l'IA

    public Incident() { }

    @Exclude
    public boolean estClos() { return Constantes.STATUT_CLOS.equals(statut); }

    /** En retard : échéance de l'action dépassée et incident pas encore clos. */
    @Exclude
    public boolean estEnRetard(Date maintenant) {
        return !estClos() && echeanceAction != null && maintenant.after(echeanceAction);
    }

    /** Durée entre la création et la clôture, en minutes (jamais négative). */
    public static long dureeMinutes(Date debut, Date fin) {
        if (debut == null || fin == null) return 0;
        return Math.max(0, (fin.getTime() - debut.getTime()) / 60_000);
    }
}
