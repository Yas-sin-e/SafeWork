package com.safework.app.models;

import com.google.firebase.firestore.DocumentId;
import com.google.firebase.firestore.Exclude;

import java.util.Date;

/**
 * Code d'invitation créé par l'admin (document « invitations/{code} »).
 * C'est lui qui fixe le rôle du nouveau membre : l'utilisateur ne choisit jamais son rôle.
 */
public class Invitation {
    @DocumentId public String code;
    public String entrepriseId;
    public String role;
    public String creePar;
    public Date dateExpiration;
    public int utilisationsMax = 5;
    public int utilisations;

    public Invitation() { }

    /** Même condition que dans firestore.rules : pas expirée et quota pas atteint. */
    @Exclude
    public boolean estUtilisable(Date maintenant) {
        return dateExpiration != null && maintenant.before(dateExpiration) && utilisations < utilisationsMax;
    }
}
