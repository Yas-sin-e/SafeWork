package com.safework.app.data.enums;

import androidx.annotation.StringRes;

import com.safework.app.R;

/** Type de danger signalé. */
public enum TypeDanger {
    CHUTE(R.string.type_chute),
    ELECTRIQUE(R.string.type_electrique),
    INCENDIE(R.string.type_incendie),
    FUITE(R.string.type_fuite),
    EPI_MANQUANT(R.string.type_epi_manquant),
    AUTRE(R.string.type_autre);

    @StringRes public final int libelle;

    TypeDanger(@StringRes int libelle) { this.libelle = libelle; }

    public static TypeDanger depuis(String code) { return EnumUtils.depuis(TypeDanger.class, code, AUTRE); }
}
