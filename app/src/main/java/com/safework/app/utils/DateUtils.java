package com.safework.app.utils;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Mise en forme des dates en français. */
public final class DateUtils {
    private DateUtils() { }

    private static final long MINUTE = 60_000L;
    private static final long HEURE = 60 * MINUTE;
    private static final long JOUR = 24 * HEURE;

    /** Exemple : « 28/11/2026 ». */
    public static String date(Date d) {
        if (d == null) return "—";
        return new SimpleDateFormat("dd/MM/yyyy", Locale.FRANCE).format(d);
    }

    /** Exemple : « 28/11/2026 à 14:05 ». */
    public static String dateHeure(Date d) {
        if (d == null) return "—";
        return new SimpleDateFormat("dd/MM/yyyy 'à' HH:mm", Locale.FRANCE).format(d);
    }

    /** Date relative pour les listes : « à l'instant », « il y a 5 min », « il y a 2 h », « il y a 3 j ». */
    public static String relative(Date d, Date maintenant) {
        if (d == null) return "en attente d'envoi";   // date serveur pas encore reçue (hors-ligne)
        long ecart = maintenant.getTime() - d.getTime();
        if (ecart < MINUTE) return "à l'instant";
        if (ecart < HEURE) return "il y a " + (ecart / MINUTE) + " min";
        if (ecart < JOUR) return "il y a " + (ecart / HEURE) + " h";
        if (ecart < 30 * JOUR) return "il y a " + (ecart / JOUR) + " j";
        return date(d);
    }

    /** Durée lisible pour le tableau de bord : « 45 min », « 13,5 h ». */
    public static String duree(double minutes) {
        if (minutes < 60) return Math.round(minutes) + " min";
        return String.format(Locale.FRANCE, "%.1f h", minutes / 60.0);
    }
}
