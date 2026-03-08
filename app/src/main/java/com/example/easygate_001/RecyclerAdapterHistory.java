package com.example.easygate_001;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.List;

/**
 * RecyclerView adapter for displaying gate history logs
 * With combined date and time field
 * ✅ UPDATED: Added open_type image support
 */
public class RecyclerAdapterHistory extends RecyclerView.Adapter<RecyclerAdapterHistory.HistoryViewHolder> {

    private List<GateHistoryLog> historyLogs;

    public RecyclerAdapterHistory() {
        this.historyLogs = new ArrayList<>();
    }

    @NonNull
    @Override
    public HistoryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_history_log, parent, false);
        return new HistoryViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull HistoryViewHolder holder, int position) {
        GateHistoryLog log = historyLogs.get(position);

        // Set user name
        holder.nameText.setText(log.getName());

        // Set phone number
        holder.phoneText.setText(log.getPhone());

        // Set date and time together in one TextView
        String fullDateTime = log.getDate();
        holder.dateTimeText.setText(fullDateTime != null ? fullDateTime : "");

        // ✅ Set open type image based on action number
        setOpenTypeImage(holder.openTypeImage, log.getAction());
    }

    /**
     * ✅ Set the appropriate image based on action number
     * @param imageView The ImageView to set
     * @param action The action number from the server
     */
    private void setOpenTypeImage(ImageView imageView, int action) {
        switch (action) {
            case 1:
            case 2:
                imageView.setImageResource(R.drawable.touch_open);
                break;
            case 3:
                imageView.setImageResource(R.drawable.touch_ble);
                break;
            case 4:
                imageView.setImageResource(R.drawable.telephone_open);
                break;
            case 10:
                imageView.setImageResource(R.drawable.up_arrow_button);
                break;
            case 11:
                imageView.setImageResource(R.drawable.down_arrow_button);
                break;
            case 20:
                imageView.setImageResource(R.drawable.schedule_open);
                break;
            case 21:
                imageView.setImageResource(R.drawable.schedule_close);
                break;
            default:
                imageView.setImageResource(R.drawable.touch_open);
                break;
        }
    }

    @Override
    public int getItemCount() {
        return historyLogs.size();
    }

    /**
     * Update the history logs list
     */
    public void updateLogs(List<GateHistoryLog> newLogs) {
        this.historyLogs = newLogs;
        notifyDataSetChanged();
    }

    /**
     * Add more logs to the existing list (for pagination)
     */
    public void addLogs(List<GateHistoryLog> newLogs) {
        int oldSize = historyLogs.size();
        historyLogs.addAll(newLogs);
        notifyItemRangeInserted(oldSize, newLogs.size());
    }

    /**
     * Clear all logs
     */
    public void clearLogs() {
        historyLogs.clear();
        notifyDataSetChanged();
    }

    /**
     * ViewHolder for history log items
     */
    public static class HistoryViewHolder extends RecyclerView.ViewHolder {
        TextView nameText;
        TextView phoneText;
        TextView dateTimeText;
        ImageView openTypeImage;  // ✅ NEW: Image for open type

        public HistoryViewHolder(@NonNull View itemView) {
            super(itemView);
            nameText = itemView.findViewById(R.id.historyNameText);
            phoneText = itemView.findViewById(R.id.historyPhoneText);
            dateTimeText = itemView.findViewById(R.id.historyDateTimeText);
            openTypeImage = itemView.findViewById(R.id.open_type);  // ✅ NEW
        }
    }
}