package com.safework.app.data.enums;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Locale;

/** Lecture tolérante d'un code (Firestore, réponse de l'IA) vers une énumération. */
final class EnumUtils {
    private EnumUtils() { }

    @NonNull
    static <E extends Enum<E>> E depuis(Class<E> type, @Nullable String code, @NonNull E parDefaut) {
        if (code == null) return parDefaut;
        String normalise = code.trim().toUpperCase(Locale.ROOT).replace(' ', '_').replace('-', '_');
        for (E valeur : type.getEnumConstants()) {
            if (valeur.name().equals(normalise)) return valeur;
        }
        return parDefaut;
    }
}
