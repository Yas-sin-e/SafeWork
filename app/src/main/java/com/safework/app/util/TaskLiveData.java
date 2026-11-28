package com.safework.app.util;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.google.android.gms.tasks.Task;

/** Transforme une Task Firebase ponctuelle (connexion, écriture…) en LiveData<Resource>. */
public final class TaskLiveData {
    private TaskLiveData() { }

    @NonNull
    public static <T> LiveData<Resource<T>> depuis(@NonNull Task<T> tache) {
        MutableLiveData<Resource<T>> resultat = new MutableLiveData<>(Resource.loading());
        tache.addOnSuccessListener(r -> resultat.setValue(Resource.success(r)))
             .addOnFailureListener(e -> resultat.setValue(Resource.error(e)));
        return resultat;
    }
}
