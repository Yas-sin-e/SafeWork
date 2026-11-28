package com.safework.app.util;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.FirebaseTooManyRequestsException;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.safework.app.R;

/** Traduit les erreurs Firebase en messages français compréhensibles. */
public final class FirebaseErreurs {
    private FirebaseErreurs() { }

    @StringRes
    public static int message(@Nullable Throwable erreur) {
        if (erreur == null) return R.string.erreur_inconnue;
        if (erreur instanceof FirebaseNetworkException) return R.string.erreur_reseau;
        if (erreur instanceof FirebaseTooManyRequestsException) return R.string.erreur_trop_de_tentatives;
        if (erreur instanceof FirebaseAuthException) {
            return messageAuth(((FirebaseAuthException) erreur).getErrorCode());
        }
        if (erreur instanceof FirebaseFirestoreException) {
            return messageFirestore(((FirebaseFirestoreException) erreur).getCode());
        }
        // Les exceptions Firebase sont parfois enveloppées (Task, ExecutionException…)
        if (erreur.getCause() != null && erreur.getCause() != erreur) return message(erreur.getCause());
        return R.string.erreur_inconnue;
    }

    /** Codes de FirebaseAuthException.getErrorCode(). */
    @StringRes
    public static int messageAuth(@Nullable String code) {
        if (code == null) return R.string.erreur_inconnue;
        switch (code) {
            case "ERROR_INVALID_EMAIL":
                return R.string.erreur_email_invalide;
            case "ERROR_WRONG_PASSWORD":
            case "ERROR_INVALID_CREDENTIAL":
            case "ERROR_USER_NOT_FOUND":
                return R.string.erreur_identifiants;
            case "ERROR_EMAIL_ALREADY_IN_USE":
                return R.string.erreur_email_utilise;
            case "ERROR_WEAK_PASSWORD":
                return R.string.erreur_mdp_faible;
            case "ERROR_USER_DISABLED":
                return R.string.erreur_compte_desactive;
            case "ERROR_TOO_MANY_REQUESTS":
                return R.string.erreur_trop_de_tentatives;
            case "ERROR_NETWORK_REQUEST_FAILED":
                return R.string.erreur_reseau;
            default:
                return R.string.erreur_inconnue;
        }
    }

    @StringRes
    public static int messageFirestore(@NonNull FirebaseFirestoreException.Code code) {
        switch (code) {
            case PERMISSION_DENIED:
            case UNAUTHENTICATED:
                return R.string.erreur_permission;
            case NOT_FOUND:
                return R.string.erreur_introuvable;
            case UNAVAILABLE:
            case DEADLINE_EXCEEDED:
                return R.string.erreur_reseau;
            case RESOURCE_EXHAUSTED:
                return R.string.erreur_quota;
            default:
                return R.string.erreur_inconnue;
        }
    }
}
