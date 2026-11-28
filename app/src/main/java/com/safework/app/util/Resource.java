package com.safework.app.util;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

/**
 * État d'un appel (Firebase, IA…) exposé par les ViewModels : LOADING, SUCCESS ou ERROR.
 * Le message d'erreur est une ressource texte française, prête à afficher.
 */
public final class Resource<T> {

    public enum Status { LOADING, SUCCESS, ERROR }

    @NonNull public final Status status;
    @Nullable public final T data;
    @StringRes public final int messageErreur;

    private Resource(@NonNull Status status, @Nullable T data, @StringRes int messageErreur) {
        this.status = status;
        this.data = data;
        this.messageErreur = messageErreur;
    }

    public static <T> Resource<T> loading() { return new Resource<>(Status.LOADING, null, 0); }

    /** Chargement en conservant les données déjà affichées (ex. rafraîchissement). */
    public static <T> Resource<T> loading(@Nullable T dataActuelle) {
        return new Resource<>(Status.LOADING, dataActuelle, 0);
    }

    public static <T> Resource<T> success(@Nullable T data) { return new Resource<>(Status.SUCCESS, data, 0); }

    public static <T> Resource<T> error(@StringRes int messageErreur) {
        return new Resource<>(Status.ERROR, null, messageErreur);
    }

    public static <T> Resource<T> error(@NonNull Throwable erreur) {
        return error(FirebaseErreurs.message(erreur));
    }

    public boolean isLoading() { return status == Status.LOADING; }
    public boolean isSuccess() { return status == Status.SUCCESS; }
    public boolean isError() { return status == Status.ERROR; }
}
