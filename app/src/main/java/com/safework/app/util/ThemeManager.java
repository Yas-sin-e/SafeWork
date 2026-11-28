package com.safework.app.util;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatDelegate;

/** Thème clair / sombre. Le sombre (maquettes) est le thème par défaut. */
public final class ThemeManager {
    private static final String PREFS = "safework_prefs";
    private static final String CLE_SOMBRE = "theme_sombre";

    private ThemeManager() { }

    public static void appliquer(@NonNull Context context) {
        AppCompatDelegate.setDefaultNightMode(estSombre(context)
                ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO);
    }

    public static boolean estSombre(@NonNull Context context) {
        return prefs(context).getBoolean(CLE_SOMBRE, true);
    }

    public static void definirSombre(@NonNull Context context, boolean sombre) {
        prefs(context).edit().putBoolean(CLE_SOMBRE, sombre).apply();
        appliquer(context);
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
