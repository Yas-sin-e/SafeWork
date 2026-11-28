package com.safework.app.models;

import com.google.firebase.firestore.Exclude;
import com.google.firebase.firestore.ServerTimestamp;
import com.safework.app.utils.Constantes;

import java.util.Date;

/**
 * Action corrective d'un incident (« incidents/{id}/actions/principale »).
 * Un incident a une action corrective, comme sur les maquettes.
 */
public class ActionCorrective {
    public String description;
    public String assigneA;        // uid de la personne assignée
    public String assigneNom;
    public Date echeance;
    public String preuvePhotoId;   // photo de preuve (obligatoire pour clôturer)
    public String statut = Constantes.ACTION_A_FAIRE;
    @ServerTimestamp public Date dateCreation;
    public Date dateRealisation;

    public ActionCorrective() { }

    /** On peut clôturer l'incident quand l'action est terminée avec une preuve. */
    @Exclude
    public boolean permetCloture() {
        return Constantes.ACTION_TERMINEE.equals(statut) && preuvePhotoId != null;
    }
}
