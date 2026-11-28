package com.safework.app.util;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;

import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.List;

/**
 * LiveData branché sur un écouteur temps réel Firestore.
 * L'écouteur n'existe que tant qu'un écran observe (onActive / onInactive) :
 * aucune fuite et aucune lecture inutile quand l'écran est en arrière-plan.
 */
public abstract class FirestoreLiveData<T> extends LiveData<Resource<T>> {

    @Nullable private ListenerRegistration ecouteur;

    protected FirestoreLiveData() { setValue(Resource.loading()); }

    protected abstract ListenerRegistration ecouter();

    @Override
    protected void onActive() {
        if (ecouteur == null) ecouteur = ecouter();
    }

    @Override
    protected void onInactive() {
        if (ecouteur != null) {
            ecouteur.remove();
            ecouteur = null;
        }
    }

    /** Liste d'objets à partir d'une requête (pensez à .limit() pour le quota gratuit). */
    public static <M> FirestoreLiveData<List<M>> requete(@NonNull Query requete, @NonNull Class<M> type) {
        return new FirestoreLiveData<List<M>>() {
            @Override
            protected ListenerRegistration ecouter() {
                return requete.addSnapshotListener((QuerySnapshot snap, com.google.firebase.firestore.FirebaseFirestoreException e) -> {
                    if (e != null) setValue(Resource.error(e));
                    else if (snap != null) setValue(Resource.success(snap.toObjects(type)));
                });
            }
        };
    }

    /** Un seul document ; data == null si le document n'existe pas. */
    public static <M> FirestoreLiveData<M> document(@NonNull DocumentReference ref, @NonNull Class<M> type) {
        return new FirestoreLiveData<M>() {
            @Override
            protected ListenerRegistration ecouter() {
                return ref.addSnapshotListener((DocumentSnapshot snap, com.google.firebase.firestore.FirebaseFirestoreException e) -> {
                    if (e != null) setValue(Resource.error(e));
                    else setValue(Resource.success(snap != null && snap.exists() ? snap.toObject(type) : null));
                });
            }
        };
    }
}
