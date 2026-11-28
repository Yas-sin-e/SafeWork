package com.safework.app.data.enums;

import androidx.annotation.StringRes;

import com.safework.app.R;

/** Statut d'une action corrective (distinct du statut de l'incident). */
public enum StatutAction {
    A_FAIRE(R.string.statut_action_a_faire),
    EN_COURS(R.string.statut_action_en_cours),
    TERMINEE(R.string.statut_action_terminee);

    @StringRes public final int libelle;

    StatutAction(@StringRes int libelle) { this.libelle = libelle; }

    public static StatutAction depuis(String code) { return EnumUtils.depuis(StatutAction.class, code, A_FAIRE); }
}
