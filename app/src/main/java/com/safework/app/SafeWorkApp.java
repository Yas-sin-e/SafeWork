package com.safework.app;

import android.app.Application;

import com.safework.app.data.remote.FirebaseProvider;
import com.safework.app.util.ThemeManager;

/** Point d'entrée de l'application : thème et Firebase. */
public class SafeWorkApp extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        ThemeManager.appliquer(this);
        FirebaseProvider.initialiser(this);
    }
}
