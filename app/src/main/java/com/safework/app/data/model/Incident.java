package com.safework.app.data.model;

import androidx.annotation.Nullable;

import com.google.firebase.firestore.DocumentId;
import com.google.firebase.firestore.Exclude;
import com.google.firebase.firestore.ServerTimestamp;
import com.safework.app.data.enums.Gravite;
import com.safework.app.data.enums.Statut;
import com.safework.app.data.enums.TypeDanger;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * Incident de sécurité (entreprises/{eid}/incidents/{id}).
 * Les énumérations sont stockées en texte (comparables dans firestore.rules) ;
 * les méthodes *Enum() donnent la version typée.
 */
public class Incident {
    @DocumentId public String id;
    public String entrepriseId;
    public String type = TypeDanger.AUTRE.name();
    public String gravite = Gravite.MOYENNE.name();
    public String description;
    /** Référence vers entreprises/{eid}/photos/{photoId} (pas de Cloud Storage). */
    public String photoId;
    /** Miniature ≤ 20 Ko pour les listes (évite de charger la photo complète). */
    public String miniatureBase64;
    public Double latitude;
    public Double longitude;
    public String adresse;
    public String zoneId;
    public String zoneNom;
    public String statut = Statut.OUVERT.name();
    public String auteurId;
    public String auteurNom;
    /** Responsable qui « traite » l'incident. */
    public String responsableId;
    @ServerTimestamp public Date dateCreation;
    @ServerTimestamp public Date dateMiseAJour;
    public Date dateCloture;
    /** Rempli à la clôture : sert au temps moyen de résolution du tableau de bord. */
    public Long dureeResolutionMinutes;
    public List<String> labelsIA = new ArrayList<>();
    public String suggestionIA;
    public boolean valideParUtilisateur;

    public Incident() { }

    @Exclude public TypeDanger typeEnum() { return TypeDanger.depuis(type); }
    @Exclude public Gravite graviteEnum() { return Gravite.depuis(gravite); }
    @Exclude public Statut statutEnum() { return Statut.depuis(statut); }
    @Exclude public boolean estClos() { return statutEnum() == Statut.CLOS; }

    /** Durée entre la création et la clôture, en minutes (jamais négative). */
    @Nullable
    public static Long calculerDureeMinutes(@Nullable Date creation, @Nullable Date cloture) {
        if (creation == null || cloture == null) return null;
        long ms = cloture.getTime() - creation.getTime();
        return Math.max(0L, ms / 60_000L);
    }
}
