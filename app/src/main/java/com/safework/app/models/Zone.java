package com.safework.app.models;

import com.google.firebase.firestore.DocumentId;

/** Zone d'une entreprise : atelier, quai, bâtiment… (document « entreprises/{eid}/zones/{id} »). */
public class Zone {
    @DocumentId public String id;
    public String nom;
    public boolean actif = true;

    public Zone() { }

    public Zone(String nom) { this.nom = nom; }

    /** Texte affiché par les Spinner et les listes. */
    @Override
    public String toString() { return nom; }
}
