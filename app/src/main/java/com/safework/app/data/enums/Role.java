package com.safework.app.data.enums;

import androidx.annotation.StringRes;

import com.safework.app.R;

/** Rôle d'un utilisateur. Il n'est jamais choisi par l'utilisateur : il vient du code d'invitation. */
public enum Role {
    OUVRIER(R.string.role_ouvrier),
    RESPONSABLE(R.string.role_responsable),
    ADMIN(R.string.role_admin);

    @StringRes public final int libelle;

    Role(@StringRes int libelle) { this.libelle = libelle; }

    /** Responsable et Admin gèrent les incidents (assigner, changer le statut, clôturer). */
    public boolean peutGererIncidents() { return this == RESPONSABLE || this == ADMIN; }

    /** Seul l'Admin gère l'équipe, les zones et les invitations. */
    public boolean peutAdministrer() { return this == ADMIN; }

    public static Role depuis(String code) { return EnumUtils.depuis(Role.class, code, OUVRIER); }
}
