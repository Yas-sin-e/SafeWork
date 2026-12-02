package com.safework.app;

import android.app.Application;

import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;

import com.safework.app.config.FirebaseConfig;
import com.safework.app.config.NotificationService;
import com.safework.app.utils.RappelWorker;
import com.safework.app.utils.UiUtils;

import java.util.concurrent.TimeUnit;

/** Point d'entrée de l'application : thème, Firebase, canaux de notification et rappel quotidien. */
public class SafeWorkApp extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        UiUtils.appliquerTheme(this);
        FirebaseConfig.initialiser(this);
        NotificationService.creerCanaux(this);
        // Une fois par jour : rappel des actions correctives en retard (responsables).
        // Programmé sur un fil d'arrière-plan : l'initialisation de WorkManager (une petite base de données)
        // ne retarde plus l'affichage du premier écran.
        new Thread(() -> WorkManager.getInstance(this).enqueueUniquePeriodicWork("rappel_echeances",
                ExistingPeriodicWorkPolicy.KEEP,
                new PeriodicWorkRequest.Builder(RappelWorker.class, 1, TimeUnit.DAYS).build()),
                "safework-demarrage").start();
    }
}
