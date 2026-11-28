package com.safework.app.data.enums;

import androidx.annotation.ColorRes;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.safework.app.R;

/** Cycle de vie d'un incident : OUVERT → EN_TRAITEMENT → CLOS (l'ordinal = étape du stepper). */
public enum Statut {
    OUVERT(R.string.statut_ouvert, R.color.sw_statut_ouvert),
    EN_TRAITEMENT(R.string.statut_en_traitement, R.color.sw_statut_en_traitement),
    CLOS(R.string.statut_clos, R.color.sw_statut_clos);

    @StringRes public final int libelle;
    @ColorRes public final int couleur;

    Statut(@StringRes int libelle, @ColorRes int couleur) {
        this.libelle = libelle;
        this.couleur = couleur;
    }

    /** Statut suivant dans le cycle, ou null si l'incident est clos. */
    @Nullable
    public Statut suivant() {
        return this == CLOS ? null : values()[ordinal() + 1];
    }

    /** Une transition n'est autorisée que vers l'étape suivante (même règle que firestore.rules). */
    public boolean peutPasserA(@Nullable Statut cible) {
        return cible != null && cible == suivant();
    }

    public static Statut depuis(String code) { return EnumUtils.depuis(Statut.class, code, OUVERT); }
}
