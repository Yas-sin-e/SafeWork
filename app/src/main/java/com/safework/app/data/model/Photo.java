package com.safework.app.data.model;

import com.google.firebase.firestore.DocumentId;
import com.google.firebase.firestore.ServerTimestamp;

import java.util.Date;

/**
 * Photo stockée en Base64 dans Firestore (entreprises/{eid}/photos/{id}) : remplace Cloud Storage,
 * indisponible sur le plan Spark. Jamais modifiée après création.
 */
public class Photo {
    public static final String TYPE_INCIDENT = "INCIDENT";
    public static final String TYPE_PREUVE = "PREUVE";
    /** Limite vérifiée aussi par firestore.rules (≈ 200 Ko d'image). */
    public static final int TAILLE_MAX_BASE64 = 280_000;

    @DocumentId public String id;
    public String base64;
    public String incidentId;
    public String auteurId;
    public String type = TYPE_INCIDENT;
    @ServerTimestamp public Date dateCreation;

    public Photo() { }

    public Photo(String base64, String incidentId, String auteurId, String type) {
        this.base64 = base64;
        this.incidentId = incidentId;
        this.auteurId = auteurId;
        this.type = type;
    }
}
