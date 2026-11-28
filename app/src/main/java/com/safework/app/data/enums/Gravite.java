package com.safework.app.data.enums;

import androidx.annotation.ColorRes;
import androidx.annotation.StringRes;

import com.safework.app.R;

/** Gravité d'un incident, de la moins grave à la plus grave (l'ordre sert au tri). */
public enum Gravite {
    FAIBLE(R.string.gravite_faible, R.color.sw_gravite_faible),
    MOYENNE(R.string.gravite_moyenne, R.color.sw_gravite_moyenne),
    ELEVEE(R.string.gravite_elevee, R.color.sw_gravite_elevee),
    CRITIQUE(R.string.gravite_critique, R.color.sw_gravite_critique);

    @StringRes public final int libelle;
    @ColorRes public final int couleur;

    Gravite(@StringRes int libelle, @ColorRes int couleur) {
        this.libelle = libelle;
        this.couleur = couleur;
    }

    public static Gravite depuis(String code) { return EnumUtils.depuis(Gravite.class, code, MOYENNE); }
}
