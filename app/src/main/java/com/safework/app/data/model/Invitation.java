package com.safework.app.data.model;

import androidx.annotation.Nullable;

import com.google.firebase.firestore.DocumentId;
import com.google.firebase.firestore.Exclude;
import com.safework.app.data.enums.Role;

import java.util.Date;

/** Code d'invitation : c'est lui qui fixe le rôle du nouveau membre (jamais l'utilisateur). */
public class Invitation {
    @DocumentId public String code;
    public String role;
    public String creePar;
    public Date dateExpiration;
    public int utilisationsMax = 1;
    public int utilisations;

    public Invitation() { }

    public Invitation(Role role, String creePar, Date dateExpiration, int utilisationsMax) {
        this.role = role.name();
        this.creePar = creePar;
        this.dateExpiration = dateExpiration;
        this.utilisationsMax = utilisationsMax;
    }

    @Exclude public Role roleEnum() { return Role.depuis(role); }

    /** Mêmes conditions que firestore.rules : non expirée et quota non atteint. */
    @Exclude
    public boolean estUtilisable(@Nullable Date maintenant) {
        if (maintenant == null || dateExpiration == null) return false;
        return maintenant.before(dateExpiration) && utilisations < utilisationsMax;
    }
}
