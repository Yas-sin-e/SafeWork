package com.safework.app.adapters;

import android.graphics.Bitmap;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.safework.app.R;
import com.safework.app.models.Incident;
import com.safework.app.utils.Constantes;
import com.safework.app.utils.DateUtils;
import com.safework.app.utils.ImageUtils;
import com.safework.app.utils.UiUtils;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * Adapter de la liste des incidents (RecyclerView).
 * Le ViewHolder garde les vues d'une carte ; onBindViewHolder la remplit avec un incident.
 */
public class IncidentAdapter extends RecyclerView.Adapter<IncidentAdapter.ViewHolder> {

    /** Ce qui se passe quand on touche une carte (ouvrir le détail). */
    public interface OnClic { void ouvrir(Incident incident); }

    private final List<Incident> incidents = new ArrayList<>();
    private final OnClic onClic;

    public IncidentAdapter(OnClic onClic) { this.onClic = onClic; }

    /** Remplace la liste affichée. */
    public void setIncidents(List<Incident> nouvelle) {
        incidents.clear();
        incidents.addAll(nouvelle);
        notifyDataSetChanged();
    }

    @Override public int getItemCount() { return incidents.size(); }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_incident, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int position) {
        Incident i = incidents.get(position);
        String[] types = h.itemView.getResources().getStringArray(R.array.types);
        h.type.setText(types[Constantes.position(Constantes.TYPES, i.type)]);
        UiUtils.badgeGravite(h.gravite, i.gravite);
        UiUtils.badgeStatut(h.statut, i.statut);
        h.zoneDate.setText(h.itemView.getContext().getString(R.string.liste_zone_date,
                i.zoneNom, DateUtils.relative(i.dateCreation, new Date())));
        Bitmap mini = ImageUtils.depuisBase64(i.miniatureBase64);
        if (mini != null) h.miniature.setImageBitmap(mini);
        else h.miniature.setImageResource(R.drawable.ic_image);
        h.itemView.setOnClickListener(v -> onClic.ouvrir(i));
    }

    /** Garde les vues d'une carte pour ne pas les rechercher à chaque défilement. */
    static class ViewHolder extends RecyclerView.ViewHolder {
        final ImageView miniature;
        final TextView type, gravite, statut, zoneDate;

        ViewHolder(View v) {
            super(v);
            miniature = v.findViewById(R.id.miniature);
            type = v.findViewById(R.id.type);
            gravite = v.findViewById(R.id.badgeGravite);
            statut = v.findViewById(R.id.badgeStatut);
            zoneDate = v.findViewById(R.id.zoneDate);
        }
    }
}
