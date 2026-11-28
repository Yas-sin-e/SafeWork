package com.safework.app.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.TextView;

import com.safework.app.R;

/**
 * Adapter du GridView des raccourcis de l'accueil.
 * Chaque case = une icône + un titre ; le clic est géré par l'Activity (setOnItemClickListener).
 */
public class RaccourciAdapter extends BaseAdapter {

    private final int[] icones;
    private final int[] titres;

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
        ((TextView) vue.findViewById(R.id.titre)).setText(titres[position]);
        return vue;
    }
}
