package com.safework.app.models;

import com.google.firebase.firestore.DocumentId;
import com.google.firebase.firestore.Exclude;
import com.google.firebase.firestore.ServerTimestamp;
import com.safework.app.utils.Constantes;

import java.util.Date;
import java.util.Locale;

/** Profil d'un utilisateur (document « utilisateurs/{uid} »). */
public class Utilisateur {
    @DocumentId public String uid;
    public String nom;
    public String email;
    public String role;            // OUVRIER, RESPONSABLE ou ADMIN
    public String entrepriseId;
    public boolean actif = true;
    @ServerTimestamp public Date dateInscription;
    public String codeInvitationUtilise;

    public Utilisateur() { }

    /** Prénom affiché sur l'accueil (« Bonjour, Marc »). */
    @Exclude
    public String prenom() {
        if (nom == null || nom.trim().isEmpty()) return "";
        return nom.trim().split("\\s+")[0];
    }

    /** Première lettre du prénom, pour l'avatar rond. */
    @Exclude
    public String initiale() {
        String p = prenom();
        return p.isEmpty() ? "?" : p.substring(0, 1).toUpperCase(Locale.FRENCH);
    }

    /** Responsable et Admin peuvent gérer les incidents. */
    @Exclude
    public boolean estGestionnaire() { return Constantes.peutGerer(role); }

    @Exclude
    public boolean estAdmin() { return Constantes.ROLE_ADMIN.equals(role); }

    /** Texte affiché par le Spinner « Assigné à ». */
    @Override
    public String toString() { return nom; }
}
