package com.safework.app.data.model;

import com.google.firebase.firestore.DocumentId;
import com.google.firebase.firestore.ServerTimestamp;

import java.util.Date;

/** Entreprise cliente (locataire SaaS) : toutes ses données sont isolées sous entreprises/{id}. */
public class Entreprise {
    public static final String PLAN_GRATUIT = "GRATUIT";
    public static final String PLAN_PRO = "PRO";

    @DocumentId public String id;
    public String nom;
    public String secteur;
    public String logoUrl;
    public String plan = PLAN_GRATUIT;
    @ServerTimestamp public Date dateCreation;
    public String adminId;
    /** Résumé IA du tableau de bord mis en cache 24 h (économie du quota Gemini). */
    public String resumeIA;
    public Date dateResumeIA;

    public Entreprise() { }

    public Entreprise(String nom, String secteur, String adminId) {
        this.nom = nom;
        this.secteur = secteur;
        this.adminId = adminId;
    }
}
