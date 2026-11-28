package com.safework.app.adapters;

import android.graphics.Typeface;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.safework.app.R;
import com.safework.app.models.Notification;
import com.safework.app.utils.DateUtils;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/** Adapter de la liste des notifications (RecyclerView) : les non lues sont en gras avec un point orange. */
public class NotificationAdapter extends RecyclerView.Adapter<NotificationAdapter.ViewHolder> {

    public interface OnClic { void ouvrir(Notification notification); }

    private final List<Notification> notifications = new ArrayList<>();
    private final OnClic onClic;

    public NotificationAdapter(OnClic onClic) { this.onClic = onClic; }

    public void setNotifications(List<Notification> nouvelle) {
        notifications.clear();
        notifications.addAll(nouvelle);
        notifyDataSetChanged();
    }

    @Override public int getItemCount() { return notifications.size(); }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new ViewHolder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_notification, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int position) {
        Notification n = notifications.get(position);
        h.titre.setText(n.titre);
        h.titre.setTypeface(null, n.lue ? Typeface.NORMAL : Typeface.BOLD);
        h.message.setText(n.message);
        h.date.setText(DateUtils.relative(n.date, new Date()));
        h.point.setVisibility(n.lue ? View.INVISIBLE : View.VISIBLE);
        h.itemView.setOnClickListener(v -> onClic.ouvrir(n));
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView titre, message, date;
        final View point;

        ViewHolder(View v) {
            super(v);
            titre = v.findViewById(R.id.titre);
            message = v.findViewById(R.id.message);
            date = v.findViewById(R.id.date);
            point = v.findViewById(R.id.pointNonLue);
        }
    }
}
