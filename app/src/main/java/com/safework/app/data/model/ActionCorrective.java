package com.safework.app.data.model;

import androidx.annotation.Nullable;

import com.google.firebase.firestore.DocumentId;
import com.google.firebase.firestore.Exclude;
import com.google.firebase.firestore.ServerTimestamp;
import com.safework.app.data.enums.StatutAction;

import java.util.Date;

/** Action corrective d'un incident (incidents/{id}/actions/{actionId}). */
public class ActionCorrective {
    @DocumentId public String id;
    public String description;
    /** uid de la personne assignée. */
    public String assigneA;
    public String assigneNom;
    public Date echeance;
    public String preuvePhotoId;
    public String statut = StatutAction.A_FAIRE.name();
    @ServerTimestamp public Date dateCreation;
    public Date dateRealisation;

    public ActionCorrective() { }

    @Exclude public StatutAction statutEnum() { return StatutAction.depuis(statut); }

    /** En retard : échéance dépassée et action non terminée. */
    @Exclude
    public boolean estEnRetard(@Nullable Date maintenant) {
        return maintenant != null && echeance != null
                && statutEnum() != StatutAction.TERMINEE && maintenant.after(echeance);
    }

    /** Condition de clôture de l'incident : action terminée avec une preuve photo. */
    @Exclude
    public boolean permetCloture() {
        return statutEnum() == StatutAction.TERMINEE && preuvePhotoId != null && !preuvePhotoId.isEmpty();
    }
}
