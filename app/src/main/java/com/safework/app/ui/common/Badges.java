package com.safework.app.ui.common;

import android.content.res.ColorStateList;
import android.widget.TextView;

import androidx.annotation.ColorInt;
import androidx.annotation.ColorRes;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;

import com.safework.app.R;
import com.safework.app.data.enums.Gravite;
import com.safework.app.data.enums.Statut;

/** Applique texte et couleur aux badges de gravité et de statut (style Widget.SafeWork.Badge). */
public final class Badges {
    private Badges() { }

    public static void gravite(@NonNull TextView badge, @NonNull Gravite gravite) {
        badge.setText(gravite.libelle);
        colorer(badge, gravite.couleur);
    }

    public static void statut(@NonNull TextView badge, @NonNull Statut statut) {
        badge.setText(statut.libelle);
        colorer(badge, statut.couleur);
    }

    private static void colorer(TextView badge, @ColorRes int fondRes) {
        int fond = ContextCompat.getColor(badge.getContext(), fondRes);
        badge.setBackgroundTintList(ColorStateList.valueOf(fond));
        badge.setTextColor(texteLisible(badge, fond));
    }

    /** Texte blanc ou navy : celui qui contraste le plus avec le fond (WCAG). */
    @ColorInt
    static int texteLisible(TextView v, @ColorInt int fond) {
        int blanc = ContextCompat.getColor(v.getContext(), R.color.sw_white);
        int navy = ContextCompat.getColor(v.getContext(), R.color.sw_navy_900);
        return ColorUtils.calculateContrast(blanc, fond) >= ColorUtils.calculateContrast(navy, fond) ? blanc : navy;
    }
}
