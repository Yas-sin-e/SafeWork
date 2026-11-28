package com.safework.app.data.repository;

import androidx.annotation.NonNull;

import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;

/**
 * Tous les chemins Firestore du modèle multi-entreprises (CLAUDE.md §6.1).
 * Toute donnée métier est sous entreprises/{eid} : on ne requête jamais hors de l'entreprise.
 */
public final class FirestoreChemins {
    public static final String ENTREPRISES = "entreprises";
    public static final String ZONES = "zones";
    public static final String INVITATIONS = "invitations";
    public static final String INCIDENTS = "incidents";
    public static final String HISTORIQUE = "historique";
    public static final String ACTIONS = "actions";
    public static final String PHOTOS = "photos";
    public static final String UTILISATEURS = "utilisateurs";
    public static final String TOKENS = "tokens";
    public static final String NOTIFICATIONS = "notifications";
    public static final String ITEMS = "items";

    private final FirebaseFirestore db;

    public FirestoreChemins(@NonNull FirebaseFirestore db) { this.db = db; }

    public DocumentReference entreprise(String eid) { return db.collection(ENTREPRISES).document(eid); }
    public CollectionReference zones(String eid) { return entreprise(eid).collection(ZONES); }
    public CollectionReference invitations(String eid) { return entreprise(eid).collection(INVITATIONS); }
    public CollectionReference incidents(String eid) { return entreprise(eid).collection(INCIDENTS); }
    public DocumentReference incident(String eid, String id) { return incidents(eid).document(id); }
    public CollectionReference historique(String eid, String id) { return incident(eid, id).collection(HISTORIQUE); }
    public CollectionReference actions(String eid, String id) { return incident(eid, id).collection(ACTIONS); }
    public CollectionReference photos(String eid) { return entreprise(eid).collection(PHOTOS); }
    public DocumentReference utilisateur(String uid) { return db.collection(UTILISATEURS).document(uid); }
    public CollectionReference tokens(String uid) { return utilisateur(uid).collection(TOKENS); }
    public CollectionReference notifications(String uid) {
        return db.collection(NOTIFICATIONS).document(uid).collection(ITEMS);
    }
}
