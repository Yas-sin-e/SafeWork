package com.safework.app.data.remote;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;

import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreSettings;
import com.google.firebase.firestore.PersistentCacheSettings;
import com.safework.app.BuildConfig;

/**
 * Point d'accès unique à Firebase (plan Spark gratuit).
 * Configure le cache hors-ligne persistant et, en debug, la Firebase Local Emulator Suite.
 */
public final class FirebaseProvider {
    private static final String TAG = "FirebaseProvider";
    /** Adresse de la machine hôte vue depuis l'émulateur Android. */
    private static final String HOTE_EMULATEUR = "10.0.2.2";
    private static final long CACHE_MAX_OCTETS = 100L * 1024 * 1024;

    private static volatile boolean initialise;

    private FirebaseProvider() { }

    /** À appeler une fois dans Application.onCreate(). Sans google-services.json, ne fait rien. */
    public static synchronized void initialiser(@NonNull Context context) {
        if (initialise || !estConfigure(context)) return;
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        if (BuildConfig.USE_EMULATORS) {
            db.useEmulator(HOTE_EMULATEUR, 8080);
            FirebaseAuth.getInstance().useEmulator(HOTE_EMULATEUR, 9099);
            Log.i(TAG, "Firebase Local Emulator Suite utilisée");
        }
        db.setFirestoreSettings(new FirebaseFirestoreSettings.Builder()
                .setLocalCacheSettings(PersistentCacheSettings.newBuilder().setSizeBytes(CACHE_MAX_OCTETS).build())
                .build());
        initialise = true;
    }

    /** true si google-services.json a été ajouté (FirebaseApp créé automatiquement). */
    public static boolean estConfigure(@NonNull Context context) {
        return BuildConfig.FIREBASE_CONFIGURED && !FirebaseApp.getApps(context).isEmpty();
    }

    @NonNull public static FirebaseAuth auth() { return FirebaseAuth.getInstance(); }

    @NonNull public static FirebaseFirestore db() { return FirebaseFirestore.getInstance(); }
}
