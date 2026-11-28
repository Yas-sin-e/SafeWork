package com.safework.app.config;

import android.util.Log;

import com.google.firebase.auth.FirebaseUser;
import com.safework.app.BuildConfig;

import org.json.JSONObject;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/**
 * Notifications push quand l'application est fermée, SANS Cloud Functions (payant) :
 * l'app appelle un petit Cloudflare Worker gratuit (dossier worker/) qui vérifie le jeton Firebase
 * de l'utilisateur et envoie la notification avec FCM.
 * Si le Worker ne répond pas, rien ne bloque : la notification in-app est déjà dans Firestore.
 */
public final class WorkerConfig {
    private WorkerConfig() { }

    private static final String TAG = "WorkerConfig";

    /** Adresse du Worker, réglée dans gradle.properties (safework.workerUrl). */
    public static final String URL_WORKER = BuildConfig.WORKER_URL;

    /**
     * Demande au Worker d'envoyer la notification push.
     * @param type NOUVEL_INCIDENT, CHANGEMENT_STATUT ou ACTION_ASSIGNEE
     */
    public static void notifier(String type, String entrepriseId, String incidentId) {
        FirebaseUser compte = FirebaseConfig.auth().getCurrentUser();
        if (URL_WORKER.isEmpty() || compte == null) return;   // Worker pas encore déployé
        compte.getIdToken(false).addOnSuccessListener(jeton -> new Thread(() -> {
            try {
                JSONObject corps = new JSONObject()
                        .put("type", type)
                        .put("entrepriseId", entrepriseId)
                        .put("incidentId", incidentId);
                HttpURLConnection c = (HttpURLConnection) new URL(URL_WORKER + "/notifier").openConnection();
                c.setRequestMethod("POST");
                c.setConnectTimeout(10_000);
                c.setReadTimeout(10_000);
                c.setDoOutput(true);
                c.setRequestProperty("Content-Type", "application/json");
                c.setRequestProperty("Authorization", "Bearer " + jeton.getToken());
                try (OutputStream out = c.getOutputStream()) {
                    out.write(corps.toString().getBytes(StandardCharsets.UTF_8));
                }
                Log.i(TAG, "Worker : réponse " + c.getResponseCode());
                c.disconnect();
            } catch (Exception e) {
                Log.w(TAG, "Worker injoignable (la notification in-app reste disponible)", e);
            }
        }).start());
    }
}
