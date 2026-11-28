package com.safework.app.data.model;

import com.google.firebase.firestore.DocumentId;

/** Zone d'une entreprise (atelier, quai, bâtiment…). */
public class Zone {
    @DocumentId public String id;
    public String nom;
    public String description;
    public boolean actif = true;

    public Zone() { }

    public Zone(String nom, String description) {
        this.nom = nom;
        this.description = description;
    }
}
