package com.safework.app.ui.common;

import android.view.View;

import androidx.annotation.NonNull;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

/** Edge-to-edge (obligatoire en API 35+) : décale le contenu sous les barres système et le clavier. */
public final class EdgeToEdgeUtils {
    private EdgeToEdgeUtils() { }

    public static void appliquerPadding(@NonNull View racine) {
        final int gauche = racine.getPaddingLeft();
        final int haut = racine.getPaddingTop();
        final int droite = racine.getPaddingRight();
        final int bas = racine.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(racine, (v, insets) -> {
            Insets b = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout() | WindowInsetsCompat.Type.ime());
            v.setPadding(gauche + b.left, haut + b.top, droite + b.right, bas + b.bottom);
            return WindowInsetsCompat.CONSUMED;
        });
    }
}
