package com.safework.app.data.model;

import com.google.firebase.firestore.DocumentId;
import com.google.firebase.firestore.ServerTimestamp;

import java.util.Date;

/** Notification in-app (notifications/{uid}/items/{id}). */
public class Notification {
    @DocumentId public String id;
    public String titre;
    public String message;
    public String incidentId;
    public String entrepriseId;
    @ServerTimestamp public Date date;
    public boolean lue;

    public Notification() { }

    public Notification(String titre, String message, String entrepriseId, String incidentId) {
        this.titre = titre;
        this.message = message;
        this.entrepriseId = entrepriseId;
        this.incidentId = incidentId;
    }
}
