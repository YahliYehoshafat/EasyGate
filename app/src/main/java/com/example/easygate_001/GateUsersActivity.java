package com.example.easygate_001;

import static androidx.recyclerview.widget.RecyclerView.SCROLL_STATE_DRAGGING;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.Observer;
import androidx.recyclerview.widget.DefaultItemAnimator;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;

/**
 * Activity to display and manage users associated with a specific gate.
 */
public class GateUsersActivity extends AppCompatActivity {
    public static ArrayList<Users> usersArrayList = new ArrayList<>();
    private RecyclerView recyclerView;
    private TextView gateName;
    private RecyclerAdapterUsers.RecyclerViewClickListener listener;
    private List<Users> usersList;
    private Button backToUpdateActivity;
    private String deviceId;
    private int gateId;
    private FloatingActionButton myFAB;
    private EditText searchUserEt;
    public static RecyclerAdapterUsers adapter;
    public static ArrayList<Users> filteredList;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_gate_users);

        // Initialize UI elements
        searchUserEt = findViewById(R.id.searchUserEt);
        recyclerView = findViewById(R.id.recyclerView);
        gateName = findViewById(R.id.gateName);
        myFAB = findViewById(R.id.myFAB);
        backToUpdateActivity = findViewById(R.id.backToUpdateActivity);

        // Get the gate ID from the intent
        Intent intent = getIntent();
        deviceId = intent.getStringExtra("ID");

        // Initialize the database and DAO
        UserDatabase userDatabase = UserDatabase.getDatabase(this);
        GatesDao gatesDao = userDatabase.gatesDao();

        // Observe the gate data
        LiveData<GateDB> gate = gatesDao.getGate(deviceId);
        gate.observe(this, new Observer<GateDB>() {
            @Override
            public void onChanged(GateDB gateDB) {
                EasyGateAPI easyGate = ServerRequest.Request.retrofit.create(EasyGateAPI.class);
                Call<GateUsersObject> listGateUsers = easyGate.listGateUsers(gateDB.id);
                gateName.setText(gateDB.name);
                gateId = gateDB.id;
                setAdapter();
                getUsersList();
            }
        });

        // Set click listener for back button
        backToUpdateActivity.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        // Set click listener for FAB to add a new user
        myFAB.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent2 = new Intent(GateUsersActivity.this, AddUserActivity.class);
                intent2.putExtra("gateID", deviceId);
                startActivity(intent2);
            }
        });

        // Hide FAB on scroll
        recyclerView.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrollStateChanged(@NonNull RecyclerView recyclerView, int newState) {
                if(newState == SCROLL_STATE_DRAGGING){
                    myFAB.hide();
                } else {
                    myFAB.show();
                }
            }
        });

        // Filter users based on search input
        searchUserEt.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                // No action needed before text is changed
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                // No action needed during text change
            }

            @Override
            public void afterTextChanged(Editable s) {
                filteredList = new ArrayList<>();
                for(Users tmpUser: usersArrayList){
                    if(tmpUser.getName().toLowerCase().contains(s.toString().toLowerCase()) || (tmpUser.getPhone().substring(4)).contains(s.toString().substring(1))){
                        filteredList.add(tmpUser);
                    }
                }
                if(filteredList.size() == 0){
                    Toast.makeText(GateUsersActivity.this, "There is no user that matches the text you entered", Toast.LENGTH_LONG).show();
                    adapter.setUsersList(filteredList);
                } else if (s.toString() == "" || s == null){
                    adapter.setUsersList(usersArrayList);
                } else {
                    adapter.setUsersList(filteredList);
                }
            }
        });
    }

    /**
     * Sets the adapter for the RecyclerView.
     */
    private void setAdapter(){
        setOnClickListner();
        adapter = new RecyclerAdapterUsers(listener);
        RecyclerView.LayoutManager layoutManager = new LinearLayoutManager(getApplicationContext());
        recyclerView.setLayoutManager(layoutManager);
        recyclerView.setItemAnimator(new DefaultItemAnimator());
        recyclerView.setAdapter(adapter);
    }

    /**
     * Sets the click listener for RecyclerView items.
     */
    private void setOnClickListner() {
        listener = new RecyclerAdapterUsers.RecyclerViewClickListener() {
            @Override
            public void onItemClick(int position, ArrayList<Users> users) {
                Users tmpUser = users.get(position);
                Intent intent = new Intent(getApplicationContext(), UpdateGateUserActivity.class);
                intent.putExtra("userID", tmpUser.id);
                intent.putExtra("gateID", deviceId);
                intent.putExtra("userName", tmpUser.name);
                intent.putExtra("userPhone", tmpUser.phone);
                intent.putExtra("userType", String.valueOf(tmpUser.user_type_new));
                startActivity(intent);
            }
        };
    }

    /**
     * Fetches the list of users for the gate.
     */
    public void getUsersList(){
        // PERFORMANCE FIX: Move network call off main thread
        EasyGateAPI easyGate = ServerRequest.Request.retrofit.create(EasyGateAPI.class);
        Call<GateUsersObject> listGateUsers = easyGate.listGateUsers(gateId);
        new Thread(() -> {
            try {
                usersList = new ArrayList<>();
                retrofit2.Response<GateUsersObject> resp = listGateUsers.execute();
                if (resp.body() != null) usersList = resp.body().users;
                setUserInfo(usersList);
                runOnUiThread(() -> {
                    RecyclerAdapterUsers.usersArrayList = usersArrayList;
                    adapter.setUsersList(usersArrayList);
                });
            } catch (IOException e) {
                // ignore
            }
        }).start();
    }

    /**
     * Sets the user information in the usersArrayList.
     *
     * @param users List of Users to be added to usersArrayList.
     */
    private void setUserInfo(List<Users> users){
        usersArrayList = new ArrayList<>();
        for (Users tmpUser : users) {
            usersArrayList.add(tmpUser);
        }
    }
}