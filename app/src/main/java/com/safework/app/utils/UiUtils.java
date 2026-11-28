package com.safework.app.utils;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.snackbar.Snackbar;
import com.safework.app.R;
import com.safework.app.activities.AccueilActivity;
import com.safework.app.activities.ListeIncidentsActivity;
import com.safework.app.activities.NotificationsActivity;
import com.safework.app.activities.ProfilActivity;
import com.safework.app.activities.TableauBordActivity;
import com.safework.app.config.FirebaseConfig;
import com.safework.app.models.Utilisateur;

import java.util.List;

/** Petites aides d'affichage partagées par plusieurs écrans (badges, stepper, barre du bas, thème…). */
public final class UiUtils {
    private UiUtils() { }

    private static final String PREFS = "safework";

    // ---------- Badges de gravité et de statut ----------

    /** Badge de gravité : libellé français + couleur de la gravité. */
    public static void badgeGravite(TextView badge, String gravite) {
        String[] libelles = badge.getResources().getStringArray(R.array.gravites);
        badge.setText(libelles[Constantes.position(Constantes.GRAVITES, gravite)]);
        colorerBadge(badge, Constantes.couleurGravite(gravite));
    }

    /** Badge de statut : libellé français + couleur du statut. */
    public static void badgeStatut(TextView badge, String statut) {
        String[] libelles = badge.getResources().getStringArray(R.array.statuts);
        badge.setText(libelles[Constantes.position(Constantes.STATUTS, statut)]);
        colorerBadge(badge, Constantes.couleurStatut(statut));
    }

    /** Fond coloré + texte blanc ou navy, celui qui se lit le mieux sur ce fond. */
    private static void colorerBadge(TextView badge, int couleurRes) {
        Context c = badge.getContext();
        int fond = ContextCompat.getColor(c, couleurRes);
        int blanc = ContextCompat.getColor(c, R.color.sw_white);
        int navy = ContextCompat.getColor(c, R.color.sw_navy_900);
        badge.setBackgroundTintList(ColorStateList.valueOf(fond));
        badge.setTextColor(ColorUtils.calculateContrast(blanc, fond) >= ColorUtils.calculateContrast(navy, fond) ? blanc : navy);
    }

    // ---------- Stepper Ouvert → En traitement → Clos (layout view_stepper.xml) ----------

    /** Colore les 3 étapes du stepper selon le statut de l'incident. */
    public static void afficherStepper(View stepper, String statut) {
        int etape = Constantes.position(Constantes.STATUTS, statut);
        int actif = ContextCompat.getColor(stepper.getContext(), R.color.sw_orange_500);
        int inactif = ContextCompat.getColor(stepper.getContext(), R.color.sw_border);
        int[] points = {R.id.point1, R.id.point2, R.id.point3};
        int[] textes = {R.id.etape1, R.id.etape2, R.id.etape3};
        for (int i = 0; i < 3; i++) {
            stepper.findViewById(points[i]).setBackgroundTintList(ColorStateList.valueOf(i <= etape ? actif : inactif));
            ((TextView) stepper.findViewById(textes[i])).setAlpha(i == etape ? 1f : 0.6f);
        }
        stepper.findViewById(R.id.ligne1).setBackgroundColor(etape >= 1 ? actif : inactif);
        stepper.findViewById(R.id.ligne2).setBackgroundColor(etape >= 2 ? actif : inactif);
    }

    // ---------- Barre de navigation du bas (différente selon le rôle) ----------

    /**
     * Affiche le bon menu (ouvrier ou responsable) et ouvre l'Activity choisie avec un Intent.
     * @param itemActif identifiant de l'onglet de l'écran courant
     */
    public static void configurerBarreDuBas(Activity activity, BottomNavigationView barre, int itemActif) {
        Utilisateur moi = FirebaseConfig.utilisateur;
        boolean gestionnaire = moi != null && moi.estGestionnaire();
        barre.getMenu().clear();
        barre.inflateMenu(gestionnaire ? R.menu.barre_responsable : R.menu.barre_ouvrier);
        barre.setSelectedItemId(itemActif);
        barre.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == itemActif) return true;
            Intent intent;
            if (id == R.id.nav_accueil) {
                intent = new Intent(activity, AccueilActivity.class);
            } else if (id == R.id.nav_incidents) {
                intent = new Intent(activity, ListeIncidentsActivity.class)
                        .putExtra(Constantes.EXTRA_MES_SIGNALEMENTS, !gestionnaire);
            } else if (id == R.id.nav_tableau_bord) {
                intent = new Intent(activity, TableauBordActivity.class);
            } else if (id == R.id.nav_notifications) {
                intent = new Intent(activity, NotificationsActivity.class);
            } else {
                intent = new Intent(activity, ProfilActivity.class);
            }
            // On revient toujours sur l'accueil existant, sans empiler les écrans
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP
                    | Intent.FLAG_ACTIVITY_NO_ANIMATION);
            activity.startActivity(intent);
            if (!(activity instanceof AccueilActivity)) activity.finish();
            return true;
        });
    }

    // ---------- Edge-to-edge (obligatoire à partir d'Android 15) ----------

    /** Décale le contenu pour qu'il ne passe pas sous la barre d'état, la barre de navigation ou le clavier. */
    public static void appliquerMarges(View racine) {
        int g = racine.getPaddingLeft(), h = racine.getPaddingTop(), d = racine.getPaddingRight(), b = racine.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(racine, (v, insets) -> {
            Insets i = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout() | WindowInsetsCompat.Type.ime());
            v.setPadding(g + i.left, h + i.top, d + i.right, b + i.bottom);
            return WindowInsetsCompat.CONSUMED;
        });
    }

    // ---------- Spinner et champs ----------

    /** Remplit un Spinner avec un tableau de libellés de res/values/arrays.xml. */
    public static void remplirSpinner(Spinner spinner, int tableauRes) {
        ArrayAdapter<CharSequence> a = ArrayAdapter.createFromResource(spinner.getContext(), tableauRes, R.layout.item_spinner);
        a.setDropDownViewResource(R.layout.item_spinner);
        spinner.setAdapter(a);
    }

    /** Remplit un Spinner avec une liste d'objets (zones, membres) : le texte affiché vient de toString(). */
    public static <T> void remplirSpinner(Spinner spinner, List<T> elements) {
        ArrayAdapter<T> a = new ArrayAdapter<>(spinner.getContext(), R.layout.item_spinner, elements);
        a.setDropDownViewResource(R.layout.item_spinner);
        spinner.setAdapter(a);
    }

    /** Texte d'un champ, sans espaces au début et à la fin. */
    public static String texte(CharSequence s) { return s == null ? "" : s.toString().trim(); }

    // ---------- Session ----------

    /**
     * Si Android a fermé l'application en arrière-plan, le profil en mémoire est perdu :
     * on repasse par l'écran de connexion (qui reconnecte automatiquement).
     * @return true si l'écran peut continuer
     */
    public static boolean verifierSession(Activity activity) {
        if (FirebaseConfig.utilisateur != null && FirebaseConfig.uid() != null) return true;
        activity.startActivity(new Intent(activity, com.safework.app.activities.ConnexionActivity.class)
                .putExtra(Constantes.EXTRA_INCIDENT_ID, activity.getIntent().getStringExtra(Constantes.EXTRA_INCIDENT_ID))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
        activity.finish();
        return false;
    }

    // ---------- Messages ----------

    public static void message(Activity activity, String texte) {
        Snackbar.make(activity.findViewById(android.R.id.content), texte, Snackbar.LENGTH_LONG).show();
    }

    public static void message(Activity activity, int texteRes) {
        message(activity, activity.getString(texteRes));
    }

    // ---------- Préférences : thème et notifications ----------

    /** Applique le thème choisi (sombre par défaut, comme les maquettes). */
    public static void appliquerTheme(Context context) {
        AppCompatDelegate.setDefaultNightMode(themeSombre(context)
                ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO);
    }

    public static boolean themeSombre(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean("theme_sombre", true);
    }

    public static void choisirThemeSombre(Context context, boolean sombre) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("theme_sombre", sombre).apply();
        appliquerTheme(context);
    }

    public static boolean notificationsActives(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean("notifications", true);
    }

    public static void activerNotifications(Context context, boolean actives) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("notifications", actives).apply();
    }

    /** true la toute première fois que l'app est ouverte (présentation en 3 messages). */
    public static boolean premierLancement(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean("premier_lancement", true);
    }

    public static void presentationVue(Context context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("premier_lancement", false).apply();
    }
}
