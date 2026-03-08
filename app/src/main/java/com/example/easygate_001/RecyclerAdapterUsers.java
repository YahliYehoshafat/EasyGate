package com.example.easygate_001;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;

/**
 * RecyclerView adapter for displaying a list of users.
 */
public class RecyclerAdapterUsers extends ListAdapter<Users, RecyclerAdapterUsers.MyViewHolder> {

    /**
     * List of user objects to display.
     */
    public static ArrayList<Users> usersArrayList = new ArrayList<>();

    /**
     * Listener interface to handle item click events.
     */
    private RecyclerViewClickListener listener;

    /**
     * ViewHolder class for holding the views associated with each item in the RecyclerView.
     */
    public class MyViewHolder extends RecyclerView.ViewHolder implements View.OnClickListener {

        private TextView userName;
        private ImageButton settingButton;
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
            userName = view.findViewById(R.id.userName);
            settingButton = view.findViewById(R.id.settingButton);
            settingButton.setOnClickListener(this);
        }

        @Override
        public void onClick(View v) {
            listener.onItemClick(getAdapterPosition(), usersArrayList);
        }
    }

    /**
     * Constructor for RecyclerAdapterUsers.
     *
     * @param listener Listener to handle item click events.
     */
    public RecyclerAdapterUsers(RecyclerViewClickListener listener) {
        super(new DiffUtil.ItemCallback<Users>() {
            @Override
            public boolean areItemsTheSame(@NonNull Users oldItem, @NonNull Users newItem) {
                return oldItem.id == newItem.id;
            }

            @Override
            public boolean areContentsTheSame(@NonNull Users oldItem, @NonNull Users newItem) {
                return newItem.id.equals(oldItem.id) && newItem.name.equals(oldItem.name) && newItem.alias.equals(oldItem.alias)
                        && newItem.phone.equals(oldItem.phone) && newItem.phone_verified == oldItem.phone_verified && oldItem.sent_sms == newItem.sent_sms
                        && oldItem.opened_gate.equals(newItem.opened_gate) && newItem.last_access.equals(oldItem.last_access) &&
                        oldItem.user_type_new == newItem.user_type_new;
            }
        });
        this.listener = listener;
    }

    @NonNull
    @Override
    public RecyclerAdapterUsers.MyViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View itemView = LayoutInflater.from(parent.getContext()).inflate(R.layout.list_users, parent, false);
        return new MyViewHolder(itemView, listener);
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerAdapterUsers.MyViewHolder holder, int position) {
        String name = usersArrayList.get(position).getName();
        holder.userName.setText(name);
        setAnimation(holder.itemView, position);
    }

    @Override
    public int getItemCount() {
        return usersArrayList.size();
    }

    /**
     * Sets a new list of users to be displayed.
     *
     * @param usersList The new list of users.
     */
    public void setUsersList(ArrayList<Users> usersList) {
        this.usersArrayList = usersList;
        submitList(usersList);
    }

    /**
     * Applies animation to the given view.
     *
     * @param view The view to animate.
     * @param position The position of the view in the RecyclerView.
     */
    public void setAnimation(View view, int position) {
        Animation slideIN = AnimationUtils.loadAnimation(view.getContext(), android.R.anim.slide_in_left);
        view.startAnimation(slideIN);
    }

    /**
     * Interface to handle item click events.
     */
    public interface RecyclerViewClickListener {
        void onItemClick(int position, ArrayList<Users> users);
    }
}
