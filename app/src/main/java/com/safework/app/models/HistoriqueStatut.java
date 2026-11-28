package com.safework.app.models;

import com.google.firebase.firestore.DocumentId;
import com.google.firebase.firestore.ServerTimestamp;

import java.util.Date;

/**
 * Une ligne de l'historique d'un incident (« incidents/{id}/historique/{statut} »).
 * L'identifiant du document est le nouveau statut : chaque statut n'est atteint qu'une fois,
 * ce qui permet aux règles Firestore de vérifier que l'historique est bien écrit.
 */
public class HistoriqueStatut {
    @DocumentId public String id;
    public String ancienStatut;     // null à la création
    public String nouveauStatut;
    public String parId;
    public String parNom;
    @ServerTimestamp public Date date;
    public String commentaire;

    public HistoriqueStatut() { }

    public HistoriqueStatut(String ancienStatut, String nouveauStatut, String parId, String parNom, String commentaire) {
        this.ancienStatut = ancienStatut;
        this.nouveauStatut = nouveauStatut;
        this.parId = parId;
        this.parNom = parNom;
        this.commentaire = commentaire;
    }
}
