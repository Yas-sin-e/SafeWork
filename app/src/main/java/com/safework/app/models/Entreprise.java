package com.safework.app.models;

import com.google.firebase.firestore.DocumentId;
import com.google.firebase.firestore.ServerTimestamp;

import java.util.Date;

/**
 * Entreprise cliente (document « entreprises/{id} »).
 * Toutes les données d'une entreprise (zones, incidents, photos) sont rangées sous ce document.
 */
public class Entreprise {
    @DocumentId public String id;
    public String nom;
    public String secteur;
    public String plan = "GRATUIT";   // modèle SaaS préparé : toujours gratuit pour l'instant
    public String adminId;
    @ServerTimestamp public Date dateCreation;
    public String resumeIA;           // résumé IA du tableau de bord, gardé 24 h
    public Date dateResumeIA;

    /** Constructeur vide obligatoire pour que Firestore puisse recréer l'objet. */
    public Entreprise() { }
}
