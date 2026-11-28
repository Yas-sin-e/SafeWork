package com.safework.app.ui.common;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.safework.app.R;
import com.safework.app.data.enums.Statut;

/** Stepper du détail : exactement 3 étapes Ouvert → En traitement → Clos. */
public class StatutStepperView extends View {
    private final Paint pointActif = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pointInactif = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint texte = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint texteActif = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float rayon;
    @NonNull private Statut statut = Statut.OUVERT;

    public StatutStepperView(Context context) { this(context, null); }

    public StatutStepperView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        float d = getResources().getDisplayMetrics().density;
        rayon = getResources().getDimension(R.dimen.sw_stepper_dot) / 2f;
        pointActif.setColor(ContextCompat.getColor(context, R.color.sw_orange_500));
        pointActif.setStrokeWidth(4 * d);
        pointInactif.setColor(ContextCompat.getColor(context, R.color.sw_border));
        pointInactif.setStrokeWidth(4 * d);
        texte.setColor(ContextCompat.getColor(context, R.color.sw_text_secondary));
        texte.setTextSize(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 12, getResources().getDisplayMetrics()));
        texte.setTextAlign(Paint.Align.CENTER);
        texteActif.set(texte);
        texteActif.setColor(ContextCompat.getColor(context, R.color.sw_text_primary));
        texteActif.setFakeBoldText(true);
    }

    public void setStatut(@NonNull Statut statut) {
        this.statut = statut;
        setContentDescription(getContext().getString(statut.libelle));
        invalidate();
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        Statut[] etapes = Statut.values();
        float marge = getWidth() / (etapes.length * 2f);
        float pas = (getWidth() - 2 * marge) / (etapes.length - 1);
        float y = rayon + getPaddingTop() + 4;
        for (int i = 0; i < etapes.length - 1; i++) {
            Paint p = i < statut.ordinal() ? pointActif : pointInactif;
            canvas.drawLine(marge + i * pas, y, marge + (i + 1) * pas, y, p);
        }
        for (int i = 0; i < etapes.length; i++) {
            float x = marge + i * pas;
            canvas.drawCircle(x, y, rayon, i <= statut.ordinal() ? pointActif : pointInactif);
            canvas.drawText(getContext().getString(etapes[i].libelle), x, y + rayon + texte.getTextSize() * 1.6f,
                    i == statut.ordinal() ? texteActif : texte);
        }
    }
}
