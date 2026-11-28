package com.safework.app.utils;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.safework.app.R;
import com.safework.app.config.FirebaseConfig;
import com.safework.app.config.NotificationService;
import com.safework.app.models.Incident;
import com.safework.app.models.Utilisateur;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * Tâche quotidienne (WorkManager) : prévient le responsable de ses actions correctives en retard
 * par une notification locale. Remplace une tâche planifiée côté serveur (payante).
 */
public class RappelWorker extends Worker {

    public RappelWorker(@NonNull Context context, @NonNull WorkerParameters params) { super(context, params); }

    /** Exécuté en arrière-plan : on attend les réponses de Firebase (au plus 30 s). */
    @NonNull
    @Override
    public Result doWork() {
        CountDownLatch fini = new CountDownLatch(1);
        FirebaseConfig.chargerProfil(new FirebaseConfig.Resultat<Utilisateur>() {
            @Override public void succes(Utilisateur u) {
                if (u == null || !u.estGestionnaire()) { fini.countDown(); return; }
                FirebaseConfig.chargerEcheancesDepassees(new FirebaseConfig.Resultat<List<Incident>>() {
                    @Override public void succes(List<Incident> enRetard) {
                        prevenir(enRetard);
                        fini.countDown();
                    }
                    @Override public void echec(String message) { fini.countDown(); }
                });
            }
            @Override public void echec(String message) { fini.countDown(); }
        });
        try {
            fini.await(30, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return Result.success();
    }

    /** Affiche la notification « N actions en retard ». */
    private void prevenir(List<Incident> enRetard) {
        Context c = getApplicationContext();
        if (enRetard.isEmpty() || !UiUtils.notificationsActives(c)) return;
        NotificationService.afficher(c, NotificationService.CANAL_RAPPELS,
                c.getString(R.string.rappel_titre),
                c.getResources().getQuantityString(R.plurals.rappel_message, enRetard.size(), enRetard.size()),
                enRetard.size() == 1 ? enRetard.get(0).id : null);
    }
}
