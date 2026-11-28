package com.safework.app.data.model;

import androidx.annotation.Nullable;

import com.google.firebase.firestore.DocumentId;
import com.google.firebase.firestore.ServerTimestamp;
import com.safework.app.data.enums.Statut;

import java.util.Date;

/** Entrée de la timeline d'un incident, écrite dans le même batch que le changement de statut. */
public class HistoriqueStatut {
    @DocumentId public String id;
    /** null pour la création de l'incident. */
    public String ancienStatut;
    public String nouveauStatut;
    public String parId;
    public String parNom;
    @ServerTimestamp public Date date;
    public String commentaire;

    public HistoriqueStatut() { }

    public HistoriqueStatut(@Nullable Statut ancien, Statut nouveau, String parId, String parNom,
                            @Nullable String commentaire) {
        this.ancienStatut = ancien == null ? null : ancien.name();
        this.nouveauStatut = nouveau.name();
        this.parId = parId;
        this.parNom = parNom;
        this.commentaire = commentaire;
    }
}
