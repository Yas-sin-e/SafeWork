package com.safework.app.adapters;

import android.text.TextPaint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.safework.app.R;

/**
 * Adapter du GridView des raccourcis de l'accueil.
 * Chaque case = une icône + un titre ; le clic est géré par l'Activity (setOnItemClickListener).
 */
public class RaccourciAdapter extends BaseAdapter {

    private final int[] icones;
    private final int[] titres;
    /** Hauteur commune à toutes les cases, en pixels (0 = hauteur naturelle). */
    private int hauteurCase = 0;
    /** Vrai quand la grille n'a qu'une colonne : icône à gauche du titre (ligne compacte). */
    private boolean enLigne = false;

    public RaccourciAdapter(int[] icones, int[] titres) {
        this.icones = icones;
        this.titres = titres;
    }

    @Override public int getCount() { return titres.length; }

    @Override public Object getItem(int position) { return titres[position]; }

    @Override public long getItemId(int position) { return position; }

    /** Crée (ou réutilise) la vue d'une case et la remplit. */
    @Override
    public View getView(int position, View vue, ViewGroup parent) {
        if (vue == null) {
            vue = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_raccourci, parent, false);
        }
        ((ImageView) vue.findViewById(R.id.icone)).setImageResource(icones[position]);
        TextView titre = vue.findViewById(R.id.titre);
        titre.setText(titres[position]);
        mettreEnForme(vue, titre);
        // Toutes les cases ont la même hauteur : sinon le GridView chevauche les lignes
        if (vue.getLayoutParams() != null) {
            vue.getLayoutParams().height = hauteurCase > 0 ? hauteurCase : ViewGroup.LayoutParams.WRAP_CONTENT;
        }
        return vue;
    }

    /**
     * Adapte la grille au téléphone (petit écran, S25 Ultra, tablette, très grande police) :
     * 1. nombre de colonnes : celui de res/values (2, ou 4 en paysage / tablette), réduit si un mot
     *    du titre ne tient pas dans une colonne → jamais de mot coupé ;
     * 2. hauteur : le GridView est dans un ScrollView et ne peut pas prendre seul la bonne hauteur.
     *    On mesure chaque case avec la vraie largeur d'une colonne, on garde la plus haute pour
     *    toutes les cases, puis on donne au GridView la hauteur de toutes ses lignes.
     */
    public void ajusterHauteur(GridView grille) {
        grille.post(() -> {
            if (grille.getWidth() <= 0 || getCount() == 0) return;

            int voulu = grille.getResources().getInteger(R.integer.sw_colonnes_raccourcis);
            int colonnes = voulu;
            if (!motsTiennent(grille, largeurColonne(grille, colonnes))) {
                colonnes = (voulu > 2 && motsTiennent(grille, largeurColonne(grille, 2))) ? 2 : 1;
            }
            int largeur = largeurColonne(grille, colonnes);
            grille.setNumColumns(colonnes);
            enLigne = colonnes == 1;

            hauteurCase = 0; // mesure à hauteur naturelle
            int plusHaute = 0;
            for (int i = 0; i < getCount(); i++) {
                View caseVue = getView(i, null, grille);
                caseVue.measure(View.MeasureSpec.makeMeasureSpec(largeur, View.MeasureSpec.EXACTLY),
                        View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
                plusHaute = Math.max(plusHaute, caseVue.getMeasuredHeight());
            }
            hauteurCase = plusHaute;

            int lignes = (getCount() + colonnes - 1) / colonnes;
            ViewGroup.LayoutParams params = grille.getLayoutParams();
            params.height = lignes * plusHaute + (lignes - 1) * grille.getVerticalSpacing()
                    + grille.getPaddingTop() + grille.getPaddingBottom();
            grille.setLayoutParams(params);
            notifyDataSetChanged();
        });
    }

    /** Case verticale (icône au-dessus) dans une grille, ou ligne compacte (icône à gauche) sur 1 colonne. */
    private void mettreEnForme(View vue, TextView titre) {
        LinearLayout contenu = vue.findViewById(R.id.contenu);
        int espace = vue.getResources().getDimensionPixelSize(R.dimen.sw_space_s);
        LinearLayout.LayoutParams p = (LinearLayout.LayoutParams) titre.getLayoutParams();
        if (enLigne) {
            contenu.setOrientation(LinearLayout.HORIZONTAL);
            vue.setMinimumHeight(vue.getResources().getDimensionPixelSize(R.dimen.sw_raccourci_ligne));
            p.width = 0;
            p.weight = 1;
            p.topMargin = 0;
            p.setMarginStart(espace * 2);
        } else {
            contenu.setOrientation(LinearLayout.VERTICAL);
            vue.setMinimumHeight(vue.getResources().getDimensionPixelSize(R.dimen.sw_raccourci_case));
            p.width = ViewGroup.LayoutParams.MATCH_PARENT;
            p.weight = 0;
            p.topMargin = espace;
            p.setMarginStart(0);
        }
        titre.setLayoutParams(p);
    }

    /** Largeur d'une colonne en pixels (même calcul que le GridView avec stretchMode="columnWidth"). */
    private static int largeurColonne(GridView grille, int colonnes) {
        int utile = grille.getWidth() - grille.getPaddingLeft() - grille.getPaddingRight()
                - (colonnes - 1) * grille.getHorizontalSpacing();
        return utile / colonnes;
    }

    /** Vrai si chaque mot de chaque titre tient sur une ligne dans une case de cette largeur. */
    private boolean motsTiennent(GridView grille, int largeurCase) {
        View caseVue = LayoutInflater.from(grille.getContext()).inflate(R.layout.item_raccourci, grille, false);
        TextView titre = caseVue.findViewById(R.id.titre);
        TextPaint pinceau = titre.getPaint(); // police réelle : taille × réglage « taille du texte » du téléphone
        int place = largeurCase - caseVue.getPaddingLeft() - caseVue.getPaddingRight()
                - titre.getPaddingLeft() - titre.getPaddingRight();
        for (int t : titres) {
            for (String mot : grille.getResources().getString(t).split("\\s+")) {
                if (pinceau.measureText(mot) > place) return false;
            }
        }
        return true;
    }
}
