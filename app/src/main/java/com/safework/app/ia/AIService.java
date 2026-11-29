package com.safework.app.ia;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.core.content.ContextCompat;

import com.google.common.util.concurrent.ListenableFuture;
import com.google.firebase.ai.FirebaseAI;
import com.google.firebase.ai.GenerativeModel;
import com.google.firebase.ai.java.GenerativeModelFutures;
import com.google.firebase.ai.type.Content;
import com.google.firebase.ai.type.GenerateContentResponse;
import com.google.firebase.ai.type.GenerationConfig;
import com.google.firebase.ai.type.GenerativeBackend;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.label.ImageLabel;
import com.google.mlkit.vision.label.ImageLabeling;
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions;
import com.safework.app.R;
import com.safework.app.config.FirebaseConfig.Resultat;
import com.safework.app.models.Incident;
import com.safework.app.utils.Constantes;
import com.safework.app.utils.ImageUtils;

import org.json.JSONException;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Partie IA de SafeWork (gratuite). L'IA PROPOSE, l'humain VALIDE :
 *  1. ML Kit Image Labeling, sur le téléphone et hors-ligne, reconnaît des objets sur la photo
 *     (feu, câble, eau, échelle…) et propose un type de danger tout de suite ;
 *  2. Gemini (Firebase AI Logic, niveau gratuit) comprend la scène et propose type, gravité
 *     et description, puis des actions correctives et un résumé du tableau de bord.
 * Aucune clé API n'est dans l'application : Firebase AI Logic s'en charge.
 */
public class AIService {
    private static final String TAG = "AIService";
    /**
     * Modèles Gemini du niveau gratuit, essayés dans l'ordre. Chaque modèle a SON PROPRE quota
     * gratuit : si le 1er est saturé ou a épuisé son quota (erreur 429 / 503), on essaie le 2e.
     * Si les deux échouent, il reste la proposition de ML Kit (sur le téléphone) et la saisie manuelle.
     * Liste à jour : https://firebase.google.com/docs/ai-logic/models
     */
    public static final String[] MODELES = {
            "gemini-3.5-flash-lite",   // rapide (≈ 6 s mesurées), réflexion minimale
            "gemini-3.8-flash"         // secours : plus lent, quota séparé
    };
    /** Nombre maximum de corrections de l'équipe ajoutées à la consigne (garde la requête légère). */
    public static final int MAX_CORRECTIONS = 5;
    /** Cache des analyses déjà faites (même photo choisie deux fois = pas de nouvel appel). */
    private static final Map<String, Suggestion> CACHE = new LinkedHashMap<String, Suggestion>() {
        @Override protected boolean removeEldestEntry(Map.Entry<String, Suggestion> e) { return size() > 20; }
    };
    /** Délai maximum d'une réponse. */
    // 30 s : les modèles Gemini 3 « réfléchissent » avant de répondre (5 à 11 s mesurés en test)
    private static final long DELAI_MS = 30_000;
    /** Limite d'analyses par jour et par téléphone, pour rester dans le quota gratuit. */
    public static final int MAX_APPELS_PAR_JOUR = 20;

    private final Context context;

    public AIService(Context context) { this.context = context.getApplicationContext(); }

    /** Proposition de l'IA pour le formulaire de signalement. */
    public static class Suggestion {
        public String type;          // code de Constantes.TYPES
        public String gravite;       // code de Constantes.GRAVITES
        public String description;
        public double confiance;     // 0 à 1 : sous 0,5, la gravité n'est pas pré-remplie
        public String json;          // réponse brute, enregistrée pour la traçabilité
    }

    // =====================================================================================
    // 1. ML Kit : sur le téléphone, gratuit, hors-ligne
    // =====================================================================================

    /** Étiquettes reconnues sur la photo (confiance ≥ 0,6). */
    public void analyserPhotoLocale(Bitmap photo, Resultat<List<String>> r) {
        ImageLabeling.getClient(new ImageLabelerOptions.Builder().setConfidenceThreshold(0.6f).build())
                .process(InputImage.fromBitmap(photo, 0))
                .addOnSuccessListener(etiquettes -> {
                    List<String> noms = new ArrayList<>();
                    for (ImageLabel e : etiquettes) noms.add(e.getText());
                    r.succes(noms);
                })
                .addOnFailureListener(e -> r.echec(context.getString(R.string.ia_indisponible)));
    }

    /** Correspondance étiquettes ML Kit → type de danger (première proposition rapide). */
    public static String typeDepuisEtiquettes(List<String> etiquettes) {
        for (String e : etiquettes) {
            switch (e.toLowerCase(Locale.ROOT)) {
                case "fire": case "flame": case "smoke":
                    return "INCENDIE";
                case "cable": case "wire": case "electrical": case "electricity": case "machine":
                    return "ELECTRIQUE";
                case "water": case "liquid": case "puddle": case "oil":
                    return "FUITE";
                case "ladder": case "stairs": case "scaffolding": case "roof": case "building":
                    return "CHUTE";
                case "helmet": case "glove":
                    return "EPI_MANQUANT";
                default:
                    break;
            }
        }
        return "AUTRE";
    }

    // =====================================================================================
    // 2. Gemini via Firebase AI Logic (niveau gratuit)
    // =====================================================================================

    /**
     * Gemini analyse la photo et répond en JSON : type, gravité, description, confiance.
     * Pour être plus précis SANS entraînement payant, la consigne contient :
     *  - des exemples de référence fixes (cas difficiles : EPI manquant, EPI bien portés…) ;
     *  - les dernières corrections faites par l'équipe (voir {@link #correctionsDepuis}).
     * @param corrections lignes produites par correctionsDepuis (peut être vide)
     * @param forcer      true = bouton « Analyser à nouveau » : on ignore le cache
     */
    public void analyserPhoto(Bitmap photo, List<String> etiquettes, List<String> corrections,
                              boolean forcer, Resultat<Suggestion> r) {
        Bitmap reduite = ImageUtils.redimensionner(photo, ImageUtils.TAILLE_PHOTO);   // jamais l'original
        String cle = empreinte(reduite);
        Suggestion dejaFaite;
        synchronized (CACHE) { dejaFaite = CACHE.get(cle); }
        if (!forcer && dejaFaite != null) {          // même photo : aucun appel, aucun quota consommé
            Log.d(TAG, "Analyse trouvée dans le cache");
            r.succes(dejaFaite);
            return;
        }
        StringBuilder consigne = new StringBuilder(
                context.getString(R.string.ia_consigne_analyse, String.join(", ", etiquettes)));
        consigne.append("\n\n").append(context.getString(R.string.ia_exemples_reference));
        if (corrections != null && !corrections.isEmpty()) {
            consigne.append("\n\n").append(context.getString(R.string.ia_corrections_equipe,
                    String.join("\n", corrections)));
        }
        Content requete = new Content.Builder().addText(consigne.toString()).addImage(reduite).build();
        appeler(requete, true, new Resultat<String>() {
            @Override public void succes(String texte) {
                Suggestion s = lireSuggestion(texte);
                if (s == null) {
                    Log.w(TAG, "Réponse Gemini illisible : " + texte.substring(0, Math.min(200, texte.length())));
                    r.echec(context.getString(R.string.ia_indisponible));
                    return;
                }
                synchronized (CACHE) { CACHE.put(cle, s); }
                r.succes(s);
            }
            @Override public void echec(String message) { r.echec(message); }
        });
    }

    /**
     * « Apprentissage » gratuit : on compare, pour les derniers incidents, ce que Gemini avait proposé
     * (champ analyseIA) avec ce que l'humain a finalement envoyé (type, gravité). Chaque désaccord
     * devient un exemple ajouté à la consigne : Gemini s'aligne ainsi sur les choix de l'équipe.
     * Aucun nom n'est envoyé : seulement la description, le type et la gravité.
     */
    public static List<String> correctionsDepuis(List<Incident> incidents) {
        List<String> lignes = new ArrayList<>();
        if (incidents == null) return lignes;
        for (Incident i : incidents) {
            if (lignes.size() >= MAX_CORRECTIONS) break;
            Suggestion ia = lireSuggestion(i.analyseIA);
            if (ia == null || ia.type == null || ia.gravite == null) continue;
            if (ia.type.equals(i.type) && ia.gravite.equals(i.gravite)) continue;   // l'IA avait raison
            String d = i.description == null ? "" : i.description.replace('"', '\'').trim();
            if (d.length() > 120) d = d.substring(0, 120);
            lignes.add("- \"" + d + "\" : proposé " + ia.type + "/" + ia.gravite
                    + ", corrigé par l'équipe en " + i.type + "/" + i.gravite);
        }
        return lignes;
    }

    /** Empreinte simple d'une image (miniature 16×16) pour reconnaître une photo déjà analysée. */
    private static String empreinte(Bitmap b) {
        Bitmap mini = Bitmap.createScaledBitmap(b, 16, 16, true);
        int[] pixels = new int[256];
        mini.getPixels(pixels, 0, 16, 0, 0, 16, 16);
        return b.getWidth() + "x" + b.getHeight() + ":" + Arrays.hashCode(pixels);
    }

    /** Gemini propose 1 à 3 actions correctives courtes pour un incident. */
    public void suggererAction(Incident incident, Bitmap photo, Resultat<String> r) {
        String[] types = context.getResources().getStringArray(R.array.types);
        String[] gravites = context.getResources().getStringArray(R.array.gravites);
        String consigne = context.getString(R.string.ia_consigne_action,
                types[Constantes.position(Constantes.TYPES, incident.type)],
                gravites[Constantes.position(Constantes.GRAVITES, incident.gravite)],
                incident.zoneNom, incident.description);
        Content.Builder requete = new Content.Builder().addText(consigne);
        if (photo != null) requete.addImage(ImageUtils.redimensionner(photo, ImageUtils.TAILLE_PHOTO));
        appeler(requete.build(), false, r);
    }

    /** Gemini résume les statistiques en 2 phrases. On n'envoie QUE des chiffres (aucun nom, aucune photo). */
    public void resumerStatistiques(String chiffres, Resultat<String> r) {
        Log.d(TAG, "Chiffres envoyés pour le résumé : " + chiffres);
        appeler(new Content.Builder().addText(context.getString(R.string.ia_consigne_resume, chiffres)).build(), false, r);
    }

    /** Appel commun : limite quotidienne, délai total de 30 s, modèle de secours, réponse sur le fil principal. */
    private void appeler(Content requete, boolean json, Resultat<String> r) {
        if (!compterAppel()) { r.echec(context.getString(R.string.ia_limite_jour)); return; }
        AtomicBoolean termine = new AtomicBoolean(false);
        Handler principal = new Handler(Looper.getMainLooper());
        long debut = System.currentTimeMillis();
        principal.postDelayed(() -> {
            if (termine.compareAndSet(false, true)) {
                Log.w(TAG, "Gemini : délai de " + DELAI_MS / 1000 + " s dépassé");
                r.echec(context.getString(R.string.ia_indisponible));
            }
        }, DELAI_MS);
        essayerModele(0, requete, json, termine, debut, r);
    }

    /** Essaie MODELES[index] ; en cas de saturation ou de quota épuisé, passe au modèle suivant. */
    private void essayerModele(int index, Content requete, boolean json, AtomicBoolean termine,
                               long debut, Resultat<String> r) {
        String nom = MODELES[index];
        try {
            GenerationConfig.Builder config = new GenerationConfig.Builder();
            if (json) config.setResponseMimeType("application/json");
            GenerativeModel modele = FirebaseAI.getInstance(GenerativeBackend.googleAI())
                    .generativeModel(nom, config.build());
            ListenableFuture<GenerateContentResponse> reponse =
                    GenerativeModelFutures.from(modele).generateContent(requete);
            reponse.addListener(() -> {
                if (termine.get()) {          // délai déjà dépassé
                    Log.w(TAG, "Gemini a répondu trop tard : " + (System.currentTimeMillis() - debut) + " ms");
                    return;
                }
                try {
                    String texte = reponse.get().getText();
                    if (!termine.compareAndSet(false, true)) return;
                    Log.d(TAG, "Gemini (" + nom + ") a répondu en " + (System.currentTimeMillis() - debut) + " ms");
                    Log.d(TAG, "Réponse Gemini : " + texte);   // pour vérifier les réponses (aucune donnée perso)
                    if (texte == null || texte.trim().isEmpty()) r.echec(context.getString(R.string.ia_indisponible));
                    else r.succes(texte.trim());
                } catch (Exception e) {
                    String message = messageComplet(e);
                    if (estErreurTemporaire(message) && index + 1 < MODELES.length) {
                        Log.w(TAG, nom + " indisponible (" + message + "), essai avec " + MODELES[index + 1]);
                        essayerModele(index + 1, requete, json, termine, debut, r);
                        return;
                    }
                    Log.w(TAG, "Gemini indisponible", e);
                    if (termine.compareAndSet(false, true)) {
                        r.echec(context.getString(estQuota(message) ? R.string.erreur_quota : R.string.ia_indisponible));
                    }
                }
            }, ContextCompat.getMainExecutor(context));
        } catch (Exception e) {
            Log.w(TAG, "Firebase AI Logic non configuré", e);
            if (termine.compareAndSet(false, true)) r.echec(context.getString(R.string.ia_indisponible));
        }
    }

    /** Message de l'erreur et de ses causes (le code HTTP est souvent dans la cause). */
    private static String messageComplet(Throwable e) {
        StringBuilder m = new StringBuilder();
        for (Throwable t = e; t != null && m.length() < 1000; t = t.getCause()) m.append(t.getMessage()).append(' ');
        return m.toString();
    }

    /** Erreur passagère liée au modèle (quota, saturation, modèle retiré) : un autre modèle peut répondre. */
    public static boolean estErreurTemporaire(String message) {
        String m = String.valueOf(message).toLowerCase(Locale.ROOT);
        return estQuota(m) || m.contains("503") || m.contains("unavailable") || m.contains("overloaded")
                || m.contains("high demand") || m.contains("no longer available") || m.contains("not found");
    }

    /** Lit la réponse JSON de Gemini ; valeurs inconnues → null (on garde alors la proposition ML Kit). */
    public static Suggestion lireSuggestion(String texte) {
        if (texte == null) return null;
        int debut = texte.indexOf('{');
        int fin = texte.lastIndexOf('}');
        if (debut < 0 || fin <= debut) return null;
        try {
            JSONObject o = new JSONObject(texte.substring(debut, fin + 1));
            Suggestion s = new Suggestion();
            s.type = Constantes.normaliser(Constantes.TYPES, o.optString("type", null));
            s.gravite = Constantes.normaliser(Constantes.GRAVITES, o.optString("gravite", null));
            String d = o.optString("description", "").trim();
            s.description = d.length() > 200 ? d.substring(0, 200) : d;
            s.confiance = Math.max(0, Math.min(1, o.optDouble("confiance", 0)));
            s.json = texte;
            return s;
        } catch (JSONException e) {
            return null;
        }
    }

    private static boolean estQuota(String message) {
        String m = String.valueOf(message).toLowerCase(Locale.ROOT);
        return m.contains("429") || m.contains("quota") || m.contains("resource_exhausted");
    }

    /** Compteur local d'appels du jour ; false si la limite est atteinte. */
    private boolean compterAppel() {
        SharedPreferences p = context.getSharedPreferences("ia", Context.MODE_PRIVATE);
        String jour = new SimpleDateFormat("yyyyMMdd", Locale.ROOT).format(new Date());
        int n = jour.equals(p.getString("jour", "")) ? p.getInt("appels", 0) : 0;
        if (n >= MAX_APPELS_PAR_JOUR) return false;
        p.edit().putString("jour", jour).putInt("appels", n + 1).apply();
        return true;
    }
}
