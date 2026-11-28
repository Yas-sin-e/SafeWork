package com.safework.app.data.model;

import androidx.annotation.NonNull;

import com.google.firebase.firestore.DocumentId;
import com.google.firebase.firestore.Exclude;
import com.google.firebase.firestore.ServerTimestamp;
import com.safework.app.data.enums.Role;

import java.util.Date;
import java.util.Locale;

/** Profil d'un utilisateur (document utilisateurs/{uid}). */
public class Utilisateur {
    @DocumentId public String uid;
    public String nom;
    public String email;
    public String role;
    public String entrepriseId;
    public boolean actif = true;
    public String avatarBase64;
    @ServerTimestamp public Date dateInscription;
    public String codeInvitationUtilise;

    public Utilisateur() { }

    @Exclude public Role roleEnum() { return Role.depuis(role); }

    /** Prénom affiché sur l'accueil (« Bonjour, Marc »). */
    @Exclude
    @NonNull
    public String prenom() {
        if (nom == null || nom.trim().isEmpty()) return "";
        return nom.trim().split("\\s+")[0];
    }

    /** Initiale pour l'avatar par défaut. */
    @Exclude
    @NonNull
    public String initiale() {
        String p = prenom();
        return p.isEmpty() ? "?" : p.substring(0, 1).toUpperCase(Locale.FRENCH);
    }
}
