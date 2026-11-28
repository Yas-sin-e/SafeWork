package com.safework.app.data.repository;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;

import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.WriteBatch;
import com.safework.app.data.enums.Statut;
import com.safework.app.data.model.HistoriqueStatut;
import com.safework.app.data.model.Incident;
import com.safework.app.data.model.Photo;
import com.safework.app.data.remote.FirebaseProvider;
import com.safework.app.util.FirestoreLiveData;
import com.safework.app.util.Resource;

import java.util.List;

/** Incidents d'une entreprise : création (avec photo et historique) et lecture temps réel. */
public class IncidentRepository {
    /** Taille d'une page de liste : limite les lectures (quota Spark : 50 000/jour). */
    public static final int TAILLE_PAGE = 20;

    private final FirebaseFirestore db;
    private final FirestoreChemins chemins;

    public IncidentRepository() { this(FirebaseProvider.db()); }

    public IncidentRepository(@NonNull FirebaseFirestore db) {
        this.db = db;
        this.chemins = new FirestoreChemins(db);
    }

    /**
     * Crée l'incident, sa photo (Base64) et la 1re entrée d'historique dans un seul batch.
     * Hors-ligne, le batch est mis en file d'attente par Firestore et envoyé au retour du réseau.
     * @return id du nouvel incident
     */
    @NonNull
    public String creer(@NonNull String eid, @NonNull Incident incident, @Nullable String photoBase64,
                        @NonNull String auteurNom, @NonNull OnEcriture rappel) {
        DocumentReference refIncident = chemins.incidents(eid).document();
        WriteBatch batch = db.batch();

        if (photoBase64 != null) {
            DocumentReference refPhoto = chemins.photos(eid).document();
            batch.set(refPhoto, new Photo(photoBase64, refIncident.getId(), incident.auteurId, Photo.TYPE_INCIDENT));
            incident.photoId = refPhoto.getId();
        }
        incident.entrepriseId = eid;
        incident.statut = Statut.OUVERT.name();
        batch.set(refIncident, incident);
        batch.set(chemins.historique(eid, refIncident.getId()).document(),
                new HistoriqueStatut(null, Statut.OUVERT, incident.auteurId, auteurNom, null));

        Task<Void> tache = batch.commit();
        tache.addOnSuccessListener(v -> rappel.termine(null)).addOnFailureListener(rappel::termine);
        return refIncident.getId();
    }

    /** Derniers incidents de l'entreprise, en temps réel. */
    public LiveData<Resource<List<Incident>>> recents(@NonNull String eid, int limite) {
        Query q = chemins.incidents(eid).orderBy("dateCreation", Query.Direction.DESCENDING).limit(limite);
        return FirestoreLiveData.requete(q, Incident.class);
    }

    /** Incidents signalés par un utilisateur (« Mes signalements »). */
    public LiveData<Resource<List<Incident>>> parAuteur(@NonNull String eid, @NonNull String uid, int limite) {
        Query q = chemins.incidents(eid).whereEqualTo("auteurId", uid)
                .orderBy("dateCreation", Query.Direction.DESCENDING).limit(limite);
        return FirestoreLiveData.requete(q, Incident.class);
    }

    public LiveData<Resource<Incident>> incident(@NonNull String eid, @NonNull String id) {
        return FirestoreLiveData.document(chemins.incident(eid, id), Incident.class);
    }

    /** Fin d'une écriture : erreur == null si succès. */
    public interface OnEcriture {
        void termine(@Nullable Exception erreur);
    }
}
