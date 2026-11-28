package com.safework.app.utils;

import com.safework.app.R;

/**
 * Codes utilisés dans Firestore (rôles, types, gravités, statuts) et clés des Intent.
 * Les libellés français correspondants sont dans res/values/arrays.xml, dans le MÊME ordre :
 * la position dans un Spinner = la position dans le tableau de codes.
 */
public final class Constantes {
    private Constantes() { }

    // Rôles
    public static final String ROLE_OUVRIER = "OUVRIER";
    public static final String ROLE_RESPONSABLE = "RESPONSABLE";
    public static final String ROLE_ADMIN = "ADMIN";
    public static final String[] ROLES = {ROLE_OUVRIER, ROLE_RESPONSABLE, ROLE_ADMIN};

    // Types de danger (R.array.types)
    public static final String[] TYPES = {"CHUTE", "ELECTRIQUE", "INCENDIE", "FUITE", "EPI_MANQUANT", "AUTRE"};

    // Gravités, de la moins grave à la plus grave (R.array.gravites)
    public static final String[] GRAVITES = {"FAIBLE", "MOYENNE", "ELEVEE", "CRITIQUE"};

    // Statuts d'un incident, dans l'ordre du cycle (R.array.statuts)
    public static final String STATUT_OUVERT = "OUVERT";
    public static final String STATUT_EN_TRAITEMENT = "EN_TRAITEMENT";
    public static final String STATUT_CLOS = "CLOS";
    public static final String[] STATUTS = {STATUT_OUVERT, STATUT_EN_TRAITEMENT, STATUT_CLOS};

    // Statuts d'une action corrective (R.array.statuts_action)
    public static final String ACTION_A_FAIRE = "A_FAIRE";
    public static final String ACTION_EN_COURS = "EN_COURS";
    public static final String ACTION_TERMINEE = "TERMINEE";
    public static final String[] STATUTS_ACTION = {ACTION_A_FAIRE, ACTION_EN_COURS, ACTION_TERMINEE};

    // Clés des données passées entre Activities (Intent.putExtra)
    public static final String EXTRA_INCIDENT_ID = "incidentId";
    public static final String EXTRA_MES_SIGNALEMENTS = "mesSignalements";
    public static final String EXTRA_ZONE_ID = "zoneId";
    public static final String EXTRA_ETAPE = "etape";
    public static final String ETAPE_ENTREPRISE = "entreprise";

    /** Position d'un code dans un tableau (0 si inconnu), pour sélectionner la bonne ligne d'un Spinner. */
    public static int position(String[] codes, String code) {
        for (int i = 0; i < codes.length; i++) {
            if (codes[i].equals(code)) return i;
        }
        return 0;
    }

    /** Lit un code venant de l'IA (« epi manquant », « Critique »…) ; renvoie null s'il est inconnu. */
    public static String normaliser(String[] codes, String texte) {
        if (texte == null) return null;
        String code = texte.trim().toUpperCase(java.util.Locale.ROOT).replace(' ', '_').replace('-', '_');
        for (String c : codes) {
            if (c.equals(code)) return c;
        }
        return null;
    }

    /** Statut suivant dans le cycle OUVERT → EN_TRAITEMENT → CLOS (null si déjà clos). */
    public static String statutSuivant(String statut) {
        if (STATUT_OUVERT.equals(statut)) return STATUT_EN_TRAITEMENT;
        if (STATUT_EN_TRAITEMENT.equals(statut)) return STATUT_CLOS;
        return null;
    }

    /** Responsable et Admin gèrent les incidents (assigner, changer le statut, clôturer). */
    public static boolean peutGerer(String role) {
        return ROLE_RESPONSABLE.equals(role) || ROLE_ADMIN.equals(role);
    }

    /** Couleur d'une gravité (badge, donut). */
    public static int couleurGravite(String gravite) {
        switch (gravite == null ? "" : gravite) {
            case "FAIBLE": return R.color.sw_gravite_faible;
            case "ELEVEE": return R.color.sw_gravite_elevee;
            case "CRITIQUE": return R.color.sw_gravite_critique;
            default: return R.color.sw_gravite_moyenne;
        }
    }

    /** Couleur d'un statut (badge, stepper). */
    public static int couleurStatut(String statut) {
        if (STATUT_EN_TRAITEMENT.equals(statut)) return R.color.sw_statut_en_traitement;
        if (STATUT_CLOS.equals(statut)) return R.color.sw_statut_clos;
        return R.color.sw_statut_ouvert;
    }
}
