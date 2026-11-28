package com.safework.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.DividerItemDecoration;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.firebase.firestore.ListenerRegistration;
import com.safework.app.R;
import com.safework.app.adapters.NotificationAdapter;
import com.safework.app.config.FirebaseConfig;
import com.safework.app.databinding.ActivityNotificationsBinding;
import com.safework.app.models.Notification;
import com.safework.app.utils.Constantes;
import com.safework.app.utils.UiUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * Écran 8 — Notifications in-app, en temps réel.
 * Les non lues sont en gras ; un tap marque comme lue et ouvre le détail de l'incident.
 */
public class NotificationsActivity extends AppCompatActivity {

    private ActivityNotificationsBinding vue;
    private NotificationAdapter adapter;
    private ListenerRegistration ecoute;
    private final List<Notification> notifications = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!UiUtils.verifierSession(this)) return;
        EdgeToEdge.enable(this);
        vue = ActivityNotificationsBinding.inflate(getLayoutInflater());
        setContentView(vue.getRoot());
        UiUtils.appliquerMarges(vue.racine);

        // Le responsable arrive par la cloche : bouton retour ; l'ouvrier a l'onglet Notifications
        if (FirebaseConfig.utilisateur.estGestionnaire()) {
            vue.entete.btnRetour.setVisibility(View.VISIBLE);
            vue.entete.btnRetour.setOnClickListener(v -> finish());
            vue.barreDuBas.setVisibility(View.GONE);
        }
        vue.etatVide.texteVide.setText(R.string.notifications_vide);
        vue.etatVide.iconeVide.setImageResource(R.drawable.ic_notifications);

        adapter = new NotificationAdapter(n -> {
            if (!n.lue) FirebaseConfig.marquerLue(n.id);
            if (n.incidentId != null) {
                startActivity(new Intent(this, DetailIncidentActivity.class).putExtra(Constantes.EXTRA_INCIDENT_ID, n.incidentId));
            }
        });
        vue.listeNotifications.setLayoutManager(new LinearLayoutManager(this));
        vue.listeNotifications.addItemDecoration(new DividerItemDecoration(this, DividerItemDecoration.VERTICAL));
        vue.listeNotifications.setAdapter(adapter);
        vue.btnToutLu.setOnClickListener(v -> FirebaseConfig.toutMarquerLu(notifications));
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (vue == null) return;
        if (!FirebaseConfig.utilisateur.estGestionnaire()) {
            UiUtils.configurerBarreDuBas(this, vue.barreDuBas, R.id.nav_notifications);
        }
        ecoute = FirebaseConfig.ecouterNotifications(new FirebaseConfig.Resultat<List<Notification>>() {
            @Override public void succes(List<Notification> liste) {
                notifications.clear();
                notifications.addAll(liste);
                adapter.setNotifications(liste);
                vue.etatVide.getRoot().setVisibility(liste.isEmpty() ? View.VISIBLE : View.GONE);
            }
            @Override public void echec(String message) { UiUtils.message(NotificationsActivity.this, message); }
        });
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (ecoute != null) ecoute.remove();
    }
}
