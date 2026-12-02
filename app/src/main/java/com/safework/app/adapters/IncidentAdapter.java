package com.safework.app.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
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
import java.util.Objects;

/**
 * Adapter de la liste des incidents (RecyclerView).
 * Le ViewHolder garde les vues d'une carte ; onBindViewHolder la remplit avec un incident.
 * Fluidité : DiffUtil ne redessine que les cartes qui ont changé, et les miniatures sont décodées
 * en arrière-plan puis gardées en cache (ImageUtils.afficher).
 */
public class IncidentAdapter extends RecyclerView.Adapter<IncidentAdapter.ViewHolder> {

    /** Ce qui se passe quand on touche une carte (ouvrir le détail). */
    public interface OnClic { void ouvrir(Incident incident); }

    private final List<Incident> incidents = new ArrayList<>();
    private final OnClic onClic;
    private String[] types; // libellés des types, lus une seule fois

    public IncidentAdapter(OnClic onClic) {
        this.onClic = onClic;
        setHasStableIds(true); // chaque carte garde son identité : animations propres, pas de clignotement
    }

    @Override public long getItemId(int position) {
        String id = incidents.get(position).id;
        return id == null ? position : id.hashCode();
    }

    /**
     * Remplace la liste affichée. DiffUtil compare l'ancienne et la nouvelle liste :
     * à chaque mise à jour en temps réel, seules les cartes ajoutées, retirées ou modifiées sont redessinées.
     */
    public void setIncidents(List<Incident> nouvelle) {
        List<Incident> ancienne = new ArrayList<>(incidents);
        DiffUtil.DiffResult difference = DiffUtil.calculateDiff(new DiffUtil.Callback() {
            @Override public int getOldListSize() { return ancienne.size(); }
            @Override public int getNewListSize() { return nouvelle.size(); }
            @Override public boolean areItemsTheSame(int a, int n) {
                return Objects.equals(ancienne.get(a).id, nouvelle.get(n).id);
            }
            @Override public boolean areContentsTheSame(int a, int n) {
                Incident x = ancienne.get(a), y = nouvelle.get(n);
                return Objects.equals(x.type, y.type) && Objects.equals(x.gravite, y.gravite)
                        && Objects.equals(x.statut, y.statut) && Objects.equals(x.zoneNom, y.zoneNom)
                        && Objects.equals(x.dateCreation, y.dateCreation)
                        && Objects.equals(x.miniatureBase64, y.miniatureBase64);
            }
        });
        incidents.clear();
        incidents.addAll(nouvelle);
        difference.dispatchUpdatesTo(this);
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
        if (types == null) types = h.itemView.getResources().getStringArray(R.array.types);
        h.type.setText(types[Constantes.position(Constantes.TYPES, i.type)]);
        UiUtils.badgeGravite(h.gravite, i.gravite);
        UiUtils.badgeStatut(h.statut, i.statut);
        h.zoneDate.setText(h.itemView.getContext().getString(R.string.liste_zone_date,
                i.zoneNom, DateUtils.relative(i.dateCreation, new Date())));
        ImageUtils.afficher(h.miniature, "mini_" + i.id, i.miniatureBase64, R.drawable.ic_image);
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
