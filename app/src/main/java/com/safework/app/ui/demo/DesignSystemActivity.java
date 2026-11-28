package com.safework.app.ui.demo;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.splashscreen.SplashScreen;

import com.google.android.material.chip.Chip;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.safework.app.R;
import com.safework.app.data.enums.Gravite;
import com.safework.app.data.enums.Statut;
import com.safework.app.data.enums.TypeDanger;
import com.safework.app.data.remote.FirebaseProvider;
import com.safework.app.databinding.ActivityDesignSystemBinding;
import com.safework.app.ui.common.Badges;
import com.safework.app.ui.common.EdgeToEdgeUtils;
import com.safework.app.util.ThemeManager;

import java.util.Arrays;

/**
 * Phase 1 — écran de démonstration du design system (sera remplacé par la Connexion en phase 3,
 * puis gardé accessible en debug).
 */
public class DesignSystemActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        SplashScreen.installSplashScreen(this);
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        ActivityDesignSystemBinding b = ActivityDesignSystemBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());
        EdgeToEdgeUtils.appliquerPadding(b.racine);

        b.etatFirebase.setText(FirebaseProvider.estConfigure(this)
                ? R.string.demo_firebase_ok : R.string.erreur_firebase_non_configure);

        // Liste déroulante
        b.listeZone.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1,
                Arrays.asList("Zone A", "Zone B", "Zone C", "Zone D")));

        // Chips de filtre (types de danger)
        for (TypeDanger type : TypeDanger.values()) {
            Chip chip = new Chip(this);
            chip.setText(type.libelle);
            chip.setCheckable(true);
            b.groupeFiltres.addView(chip);
        }

        // Badges de gravité et de statut
        LayoutInflater inflater = getLayoutInflater();
        for (Gravite g : Gravite.values()) {
            TextView badge = (TextView) inflater.inflate(R.layout.view_badge, b.groupeBadgesGravite, false);
            Badges.gravite(badge, g);
            b.groupeBadgesGravite.addView(badge);
        }
        for (Statut s : Statut.values()) {
            TextView badge = (TextView) inflater.inflate(R.layout.view_badge, b.groupeBadgesStatut, false);
            Badges.statut(badge, s);
            b.groupeBadgesStatut.addView(badge);
        }
        b.stepper.setStatut(Statut.EN_TRAITEMENT);

        // Chaque bouton a une action réelle de démonstration
        b.btnPrincipal.setOnClickListener(v ->
                Snackbar.make(b.getRoot(), R.string.demo_snackbar, Snackbar.LENGTH_LONG).show());
        b.btnDanger.setOnClickListener(v ->
                Snackbar.make(b.getRoot(), R.string.demo_snackbar, Snackbar.LENGTH_LONG).show());
        b.btnDestructif.setOnClickListener(v -> new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.demo_dialogue_titre)
                .setMessage(R.string.demo_dialogue_message)
                .setNegativeButton(R.string.action_annuler, null)
                .setPositiveButton(R.string.action_confirmer, null)
                .show());
        b.btnSecondaire.setOnClickListener(v -> b.stepper.setStatut(Statut.CLOS));
        b.btnLien.setOnClickListener(v -> b.stepper.setStatut(Statut.OUVERT));
        b.btnTheme.setOnClickListener(v ->
                ThemeManager.definirSombre(this, !ThemeManager.estSombre(this)));
    }
}
