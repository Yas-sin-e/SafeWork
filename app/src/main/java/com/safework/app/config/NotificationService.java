package com.safework.app.config;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;
import com.safework.app.R;
import com.safework.app.activities.DetailIncidentActivity;
import com.safework.app.utils.Constantes;
import com.safework.app.utils.UiUtils;

import java.util.Map;

/**
 * Réception des notifications push (FCM) et affichage dans la barre de notifications Android.
 * Ce n'est pas une Activity : c'est un service appelé par le système quand un message arrive.
 */
public class NotificationService extends FirebaseMessagingService {
    public static final String CANAL_CRITIQUE = "incidents_critiques";
    public static final String CANAL_MAJ = "mises_a_jour";
    public static final String CANAL_RAPPELS = "rappels";
    private static final String TAG = "NotificationService";

    /** Crée les 3 canaux de notification (obligatoire depuis Android 8). */
    public static void creerCanaux(Context context) {
        NotificationManager nm = context.getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel(CANAL_CRITIQUE,
                context.getString(R.string.canal_critique), NotificationManager.IMPORTANCE_HIGH));
        nm.createNotificationChannel(new NotificationChannel(CANAL_MAJ,
                context.getString(R.string.canal_maj), NotificationManager.IMPORTANCE_DEFAULT));
        nm.createNotificationChannel(new NotificationChannel(CANAL_RAPPELS,
                context.getString(R.string.canal_rappels), NotificationManager.IMPORTANCE_DEFAULT));
    }

    /** Récupère le jeton FCM de l'appareil et l'enregistre (à chaque connexion). */
    public static void enregistrerJetonCourant() {
        FirebaseMessaging.getInstance().getToken()
                .addOnSuccessListener(FirebaseConfig::enregistrerJeton)
                .addOnFailureListener(e -> Log.w(TAG, "Jeton FCM indisponible (projet de démo ?)", e));
    }

    /** Retire le jeton de cet appareil (déconnexion) : plus de push pour ce compte ici. */
    static void supprimerJetonCourant() {
        FirebaseMessaging.getInstance().getToken().addOnSuccessListener(FirebaseConfig::supprimerJeton);
    }

    @Override
    public void onNewToken(@NonNull String jeton) {
        FirebaseConfig.enregistrerJeton(jeton);
    }

    /** Un push est arrivé : on l'affiche (si l'utilisateur n'a pas coupé les notifications). */
    @Override
    public void onMessageReceived(@NonNull RemoteMessage message) {
        if (!UiUtils.notificationsActives(this)) return;
        Map<String, String> data = message.getData();
        String titre = message.getNotification() != null ? message.getNotification().getTitle() : data.get("titre");
        String texte = message.getNotification() != null ? message.getNotification().getBody() : data.get("message");
        afficher(this, "CRITIQUE".equals(data.get("gravite")) ? CANAL_CRITIQUE : CANAL_MAJ,
                titre, texte, data.get(Constantes.EXTRA_INCIDENT_ID));
    }

    /** Affiche une notification Android ; le tap ouvre le détail de l'incident (deep link). */
    public static void afficher(Context context, String canal, String titre, String texte, String incidentId) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) return;
        Intent ouvrir = new Intent(context, DetailIncidentActivity.class)
                .putExtra(Constantes.EXTRA_INCIDENT_ID, incidentId)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pi = PendingIntent.getActivity(context, incidentId == null ? 0 : incidentId.hashCode(),
                ouvrir, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        NotificationCompat.Builder n = new NotificationCompat.Builder(context, canal)
                .setSmallIcon(R.drawable.ic_launcher_monochrome)
                .setColor(ContextCompat.getColor(context, R.color.sw_orange_500))
                .setContentTitle(titre)
                .setContentText(texte)
                .setAutoCancel(true)
                .setContentIntent(incidentId == null ? null : pi);
        NotificationManagerCompat.from(context).notify((int) System.currentTimeMillis(), n.build());
    }
}
