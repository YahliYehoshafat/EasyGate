package com.example.easygate_001;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.Collections;

/**
 * RecyclerView adapter for displaying a list of gates with drag-and-drop support.
 */
public class RecyclerAdapterGates extends ListAdapter<GateDB, RecyclerAdapterGates.MyViewHolder> {

    /**
     * List of gate objects to display.
     */
    public static ArrayList<GateDB> gateDBList = new ArrayList<>();

    /**
     * Listener interface to handle button click and item click events.
     */
    private RecyclerViewClickListener listener;
    private RecyclerAdapterGates.MyViewHolder myHolder;
    private int[] icons = {R.drawable.gate_clased_green, R.drawable.gate_clased_gray, R.drawable.gate_clased_idle};
    private RecyclerView recyclerView;

    // Drag and drop support
    private ItemTouchHelper itemTouchHelper;
    private OnItemMoveListener onItemMoveListener;

    /**
     * Interface for handling item position changes
     */
    public interface OnItemMoveListener {
        void onItemMove(int fromPosition, int toPosition);
        void onItemMoved(int fromPosition, int toPosition);
    }

    /**
     * ViewHolder class for holding the views associated with each item in the RecyclerView.
     */
    public class MyViewHolder extends RecyclerView.ViewHolder implements View.OnClickListener {
        private TextView gateName;
        private TextView rssiTxt;
        private ImageView gateImg;
        private ImageButton settingbutton;
        private ImageView remoteImg;
        private RecyclerViewClickListener recyclerViewClickListener;


        /**
         * Constructor for MyViewHolder.
         *
         * @param view The root view of the item layout.
         * @param recyclerViewClickListener Listener to handle item click events.
         */
        public MyViewHolder(final View view, RecyclerViewClickListener recyclerViewClickListener) {
            super(view);
            this.recyclerViewClickListener = recyclerViewClickListener;
            gateName = view.findViewById(R.id.gateName);
            gateImg = view.findViewById(R.id.gateImg);
            remoteImg = view.findViewById(R.id.remoteImg);
            settingbutton = view.findViewById(R.id.settingButton);
            rssiTxt = view.findViewById(R.id.rssiTxt);

            settingbutton.setOnClickListener(this);

            itemView.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (listener != null) {
                        int position = getAdapterPosition();
                        if (position != RecyclerView.NO_POSITION) {
                            recyclerViewClickListener.onItemClick(position, view);
                        }
                    }
                }
            });
        }

        @Override
        public void onClick(View v) {
            int position = getAdapterPosition();

            if (position == RecyclerView.NO_POSITION) {
                return;
            }

            // FIX: Use recyclerViewClickListener (ViewHolder field) instead of listener (Adapter field)
            if (recyclerViewClickListener != null) {
                recyclerViewClickListener.onButtonClick(position);
            } else {
            }
        }
    }

    /**
     * Constructor for RecyclerAdapterGates.
     *
     * @param listener Listener to handle button click and item click events.
     */
    public RecyclerAdapterGates(RecyclerViewClickListener listener) {
        super(new DiffUtil.ItemCallback<GateDB>() {
            @Override
            public boolean areItemsTheSame(@NonNull GateDB oldItem, @NonNull GateDB newItem) {
                return oldItem.id == newItem.id;
            }

            @Override
            public boolean areContentsTheSame(@NonNull GateDB oldItem, @NonNull GateDB newItem) {
                return oldItem.id == newItem.id && oldItem.name.equals(newItem.name) && oldItem.deviceId.equals(newItem.deviceId)
                        && oldItem.deviceHw.equals(newItem.deviceHw) && oldItem.userTypeNew == newItem.userTypeNew &&
                        oldItem.deviceTypeNew.equals(newItem.deviceTypeNew) && oldItem.userType == newItem.userType &&
                        oldItem.deviceType.equals(newItem.deviceType) && oldItem.isListening == newItem.isListening &&
                        oldItem.hasLimits.equals(newItem.hasLimits) && oldItem.switchOn.equals(newItem.switchOn) &&
                        oldItem.childrenId == newItem.childrenId && oldItem.isBlocked == newItem.isBlocked;
            }
        });
        this.listener = listener;
    }

    /**
     * Set the ItemTouchHelper for drag and drop functionality
     */
    public void setItemTouchHelper(ItemTouchHelper itemTouchHelper) {
        this.itemTouchHelper = itemTouchHelper;
    }

    /**
     * Set the listener for item move events
     */
    public void setOnItemMoveListener(OnItemMoveListener listener) {
        this.onItemMoveListener = listener;
    }

    /**
     * Move item from one position to another
     */
    public void onItemMove(int fromPosition, int toPosition) {
        Collections.swap(gateDBList, fromPosition, toPosition);
        notifyItemMoved(fromPosition, toPosition);

        if (onItemMoveListener != null) {
            onItemMoveListener.onItemMove(fromPosition, toPosition);
        }
    }

    /**
     * Called when item has finished moving
     */
    public void onItemMoved(int fromPosition, int toPosition) {
        // FIX: Clear cache after drag & drop completes
        // The cache positions no longer match the actual positions after reordering
        // updateAllGateIcons() will rebuild the cache with correct values
        GateActivity.gateRssiCache.clear();
        GateActivity.gateNameCache.clear();
        GateActivity.gateListeningCache.clear();

        // Re-initialize listening cache for non-BLE gates
        for (int i = 0; i < gateDBList.size(); i++) {
            GateActivity.gateListeningCache.put(i, gateDBList.get(i).isListening);
        }

        if (onItemMoveListener != null) {
            onItemMoveListener.onItemMoved(fromPosition, toPosition);
        }
    }

    @NonNull
    @Override
    public RecyclerAdapterGates.MyViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View itemView = LayoutInflater.from(parent.getContext()).inflate(R.layout.list_gates, parent, false);
        return new MyViewHolder(itemView, listener);
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerAdapterGates.MyViewHolder holder, int position) {
        myHolder = holder;
        int userTypeNew = gateDBList.get(position).userTypeNew;
        int deviceHw = Integer.parseInt(gateDBList.get(position).deviceHw);
        int[] binaryUserTypeNew = convertDecimal(userTypeNew);
        int[] binaryDeviceHw = convertDecimal(deviceHw);
        String name = gateDBList.get(position).name;

        // Check if this is a BLE gate (GROUP or single BLE with deviceId)
        String deviceType = gateDBList.get(position).deviceType;
        String deviceTypeNew = gateDBList.get(position).deviceTypeNew;
        String deviceId = gateDBList.get(position).deviceId;
        // Check if this is a Remote Control gate
        boolean isRCGate = (deviceType != null && deviceType.equalsIgnoreCase("rc"))
                || (deviceTypeNew != null && deviceTypeNew.equalsIgnoreCase("rc"));

        // FIX: RC gates ARE BLE gates! Include them in BLE category
        boolean isBLEGate = ((deviceType != null && deviceType.equalsIgnoreCase("GROUP"))
                || (deviceId != null && !deviceId.isEmpty()));

        holder.gateName.setText(name);

        // NEW: Show GROUP indicator (G5) for GROUP gates
        TextView bleGroupTxt = holder.itemView.findViewById(R.id.BLEGroup);
        if (bleGroupTxt != null) {
            if (position < GateActivity.gateList.size()) {
                // Check if this is a GROUP gate (has children)
                boolean hasChildren = GateActivity.gateList.get(position).children != null
                        && !GateActivity.gateList.get(position).children.isEmpty();

                if (hasChildren) {
                    // This is a GROUP - show "G" + number of children
                    int childCount = GateActivity.gateList.get(position).children.size();
                    bleGroupTxt.setText("G" + childCount);
                    bleGroupTxt.setVisibility(View.VISIBLE);
                } else {
                    // Not a GROUP - hide the indicator
                    bleGroupTxt.setVisibility(View.GONE);
                }
            } else {
                // Position out of range - hide
                bleGroupTxt.setVisibility(View.GONE);
            }
        }

        // If gate is blocked, show blocked icon and skip all other icon logic
        boolean isBlocked = gateDBList.get(position).isBlocked;
        if (isBlocked) {
            holder.gateImg.setImageResource(R.drawable.blocked_gate);
            holder.rssiTxt.setVisibility(View.GONE);
            // Set setting button image based on user type
            if (binaryUserTypeNew[4] == 1) {
                holder.settingbutton.setBackgroundResource(R.drawable.baseline_manage_accounts_24);
                holder.settingbutton.getLayoutParams().height = 70;
                holder.settingbutton.getLayoutParams().width = 70;
                holder.settingbutton.requestLayout();
            } else {
                holder.settingbutton.setBackgroundResource(R.drawable.setting_ic);
                holder.settingbutton.getLayoutParams().height = 70;
                holder.settingbutton.getLayoutParams().width = 70;
                holder.settingbutton.requestLayout();
            }
            setAnimation(holder.itemView);
            return;
        }

        // FIX: Use cached values for ALL gates (BLE and non-BLE) to prevent icons from changing during scroll

        // Try to get cached RSSI value for BLE gates
        Integer cachedRssi = GateActivity.gateRssiCache.get(position);
        String cachedName = GateActivity.gateNameCache.get(position);

        // Try to get cached listening status for non-BLE gates
        Boolean cachedListening = GateActivity.gateListeningCache.get(position);

        // IMPORTANT: Remote gates (binaryUserTypeNew[1] == 1) ALWAYS use isListening, even if BLE!
        if (binaryUserTypeNew[1] == 1 && binaryDeviceHw[0] == 1) {
            // Remote gate - use listening status (green/gray), NOT RSSI
            boolean isListening;
            if (cachedListening != null) {
                // Use cached value to maintain consistent state during scroll
                isListening = cachedListening;
            } else {
                // No cached value yet - use current value and cache it
                isListening = gateDBList.get(position).isListening;
                GateActivity.gateListeningCache.put(position, isListening);
            }

            if (isListening) {
                holder.gateImg.setImageResource(icons[0]);  // green
            } else {
                holder.gateImg.setImageResource(icons[1]);  // gray
            }
            holder.rssiTxt.setVisibility(View.GONE);
        } else if (isBLEGate) {

            // Check if this is an RC gate - show arrows instead of gate icon
            if (isRCGate) {
                // RC gate - show arrows based on RSSI
                if (cachedRssi != null) {
                    holder.gateImg.setImageResource(R.drawable.up_and_down_arrows_green);
                    holder.rssiTxt.setText(cachedRssi + " dBm");
                    holder.rssiTxt.setVisibility(View.VISIBLE);
                } else {
                    holder.gateImg.setImageResource(R.drawable.up_and_down_arrows_grey);
                    holder.rssiTxt.setVisibility(View.GONE);
                }
            } else {
                // Regular BLE gate - TIME-BASED colors (no cache deletion here!)
                int iconResource;
                if (cachedRssi != null) {
                    Long lastUpdateTime = GateActivity.rssiLastUpdateTime.get(position);

                    if (lastUpdateTime != null) {
                        long timeSinceLastUpdate = System.currentTimeMillis() - lastUpdateTime;

                        if (timeSinceLastUpdate <= 3000) {
                            // 🟢 Fresh RSSI (0-3 seconds) = in range now
                            iconResource = icons[0];
                        } else {
                            // 🟡 Stale RSSI (3-10 seconds) = waiting for timeout
                            iconResource = icons[2];
                        }
                    } else {
                        // No timestamp - default green
                        iconResource = icons[0];
                    }

                    holder.rssiTxt.setText(cachedRssi + " dBm");
                    holder.rssiTxt.setVisibility(View.VISIBLE);
                } else {
                    // ⚪ No RSSI at all - gray
                    iconResource = icons[1];
                    holder.rssiTxt.setVisibility(View.GONE);
                }
                holder.gateImg.setImageResource(iconResource);
            }
        } else {
            // Non-BLE gates: Use cached listening status if available, otherwise use current status
            boolean isListening;
            if (cachedListening != null) {
                // Use cached value to maintain consistent state during scroll
                isListening = cachedListening;
            } else {
                // No cached value yet - use current value and cache it
                isListening = gateDBList.get(position).isListening;
                GateActivity.gateListeningCache.put(position, isListening);
            }

            if (isListening) {
                holder.gateImg.setImageResource(icons[0]);  // green
            } else {
                holder.gateImg.setImageResource(icons[1]);  // gray
            }
            holder.rssiTxt.setVisibility(View.GONE);
        }

        // Set setting button image based on user type
        if (binaryUserTypeNew[4] == 1) {
            holder.settingbutton.setBackgroundResource(R.drawable.baseline_manage_accounts_24);
            holder.settingbutton.getLayoutParams().height = 70; // Set appropriate sizes
            holder.settingbutton.getLayoutParams().width = 70;
            holder.settingbutton.requestLayout();
        } else {
            holder.settingbutton.setBackgroundResource(R.drawable.setting_ic);
            holder.settingbutton.getLayoutParams().height = 70; // Set appropriate sizes
            holder.settingbutton.getLayoutParams().width = 70;
            holder.settingbutton.requestLayout();
        }

        // Set remote image based on gate type
        // Priority: Remote > Bluetooth > None
        if (binaryUserTypeNew[1] == 1 && binaryDeviceHw[0] == 1) {
            // Has remote capability - ALWAYS show remote icon (even if also BLE)
            holder.remoteImg.setImageBitmap(null);  // Clear bitmap
            holder.remoteImg.setBackgroundResource(R.drawable.baseline_online_prediction_24);
            holder.remoteImg.setVisibility(View.VISIBLE);
        } else if (isBLEGate) {
            // BLE gate (without remote) - check if GROUP or single
            if (position < GateActivity.gateList.size()) {
                Gate gate = GateActivity.gateList.get(position);
                boolean isGroup = gate.children != null && !gate.children.isEmpty();

                if (isGroup) {
                    // GROUP gate - hide remote icon (we show G5 in BLEGroup instead)
                    holder.remoteImg.setVisibility(View.GONE);
                } else {
                    // Single BLE gate (no remote) - show Bluetooth icon
                    holder.remoteImg.setImageBitmap(null);  // Clear bitmap
                    holder.remoteImg.setBackgroundResource(R.drawable.ble_dark_blue);
                    holder.remoteImg.setVisibility(View.VISIBLE);
                }
            } else {
                holder.remoteImg.setVisibility(View.GONE);
            }
        } else {
            // No icon needed
            holder.remoteImg.setVisibility(View.GONE);
        }

        // Apply animation to the item view
        setAnimation(holder.itemView);
    }

    public RecyclerAdapterGates.MyViewHolder getViewHolderAtPosition(int position) {
        recyclerView = GateActivity.recyclerView;
        return (RecyclerAdapterGates.MyViewHolder) recyclerView.findViewHolderForLayoutPosition(position);
    }

    @Override
    public int getItemCount() {
        return gateDBList.size();
    }

    /**
     * Interface to handle button click and item click events.
     */
    public interface RecyclerViewClickListener {
        void onButtonClick(int position);
        void onItemClick(int position, View view);
    }

    /**
     * Applies animation to the given view.
     *
     * @param view The view to animate.
     */
    public void setAnimation(View view) {
        Animation slideIN = AnimationUtils.loadAnimation(view.getContext(), android.R.anim.slide_in_left);
        view.startAnimation(slideIN);
    }

    /**
     * Converts a decimal number to a binary array representation.
     *
     * @param decimal The decimal number to convert.
     * @return An array of binary digits representing the decimal number.
     */
    private int[] convertDecimal(int decimal) {
        int binary[] = new int[5];
        int index = 0;
        while (decimal > 0 && index < 5) {
            binary[index++] = decimal % 2;
            decimal = decimal / 2;
        }
        return binary;
    }
}