package com.safework.app.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.materialswitch.MaterialSwitch;
import com.safework.app.R;
import com.safework.app.models.Utilisateur;
import com.safework.app.utils.Constantes;

import java.util.ArrayList;
import java.util.List;

/**
 * Adapter de la liste des membres (écran Admin) : l'admin change le rôle (Spinner)
 * ou désactive un membre (interrupteur). Il ne peut pas se modifier lui-même.
 */
public class MembreAdapter extends RecyclerView.Adapter<MembreAdapter.ViewHolder> {

    /** Appelé quand l'admin change le rôle ou l'état actif d'un membre. */
    public interface OnModification { void modifier(Utilisateur membre, String role, boolean actif); }

    private final List<Utilisateur> membres = new ArrayList<>();
    private final String monUid;
    private final OnModification onModification;

    public MembreAdapter(String monUid, OnModification onModification) {
        this.monUid = monUid;
        this.onModification = onModification;
    }

    public void setMembres(List<Utilisateur> nouvelle) {
        membres.clear();
        membres.addAll(nouvelle);
        notifyDataSetChanged();
    }

    @Override public int getItemCount() { return membres.size(); }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_membre, parent, false);
        ViewHolder h = new ViewHolder(v);
        ArrayAdapter<CharSequence> roles = ArrayAdapter.createFromResource(parent.getContext(), R.array.roles, R.layout.item_spinner);
        roles.setDropDownViewResource(R.layout.item_spinner);
        h.role.setAdapter(roles);
        return h;
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int position) {
        Utilisateur m = membres.get(position);
        boolean moi = m.uid.equals(monUid);
        h.nom.setText(moi ? h.itemView.getContext().getString(R.string.admin_nom_vous, m.nom) : m.nom);
        h.email.setText(m.email);

        // On retire les écouteurs avant de remplir, pour ne pas déclencher de modification
        h.role.setOnItemSelectedListener(null);
        h.actif.setOnCheckedChangeListener(null);
        h.role.setSelection(Constantes.position(Constantes.ROLES, m.role), false);
        h.actif.setChecked(m.actif);
        h.role.setEnabled(!moi);
        h.actif.setEnabled(!moi);

        h.role.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
                String nouveau = Constantes.ROLES[pos];
                if (!nouveau.equals(m.role)) onModification.modifier(m, nouveau, m.actif);
            }
            @Override public void onNothingSelected(AdapterView<?> p) { }
        });
        h.actif.setOnCheckedChangeListener((b, coche) -> {
            if (coche != m.actif) onModification.modifier(m, m.role, coche);
        });
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView nom, email;
        final Spinner role;
        final MaterialSwitch actif;

        ViewHolder(View v) {
            super(v);
            nom = v.findViewById(R.id.nom);
            email = v.findViewById(R.id.email);
            role = v.findViewById(R.id.role);
            actif = v.findViewById(R.id.actif);
        }
    }
}
