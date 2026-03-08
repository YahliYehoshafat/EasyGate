package com.example.easygate_001;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.Observer;

import android.content.DialogInterface;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.TextView;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;

/**
 * UpdateGateUserActivity allows users to update the properties of a gate user,
 * including their name, user type settings, and provides options to update or remove the user.
 * It interacts with a server via Retrofit for updates and retrieves user data from intents.
 */
public class UpdateGateUserActivity extends AppCompatActivity {
    private EditText nameEt;
    private TextView userTypeTxt;
    private CheckBox adminBtn;
    private CheckBox BLEbtn;
    private CheckBox twentyFourBtn;
    private CheckBox alertsBtn;
    private CheckBox remoteBtn;
    private Button updateGateUserBtn;
    private Button removeBtn;
    private Button gateUserBtn;
    private String gateId;
    private ArrayList<Users> usersArrayList = new ArrayList<>();
    private List<Users> usersList;

    /**
     * Called when the activity is starting. This is where most initialization should go:
     * setting up the UI, binding data to lists, etc.
     *
     * @param savedInstanceState If the activity is being re-initialized after previously
     *                           being shut down then this Bundle contains the data it most
     *                           recently supplied in onSaveInstanceState(Bundle).
     *                           Note: Otherwise, it is null.
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_update_gate_user); // Set the content view to the layout defined in activity_update_gate_user.xml

        // Initialize UI components
        nameEt = findViewById(R.id.nameEt);
        userTypeTxt = findViewById(R.id.userTypeTxt);
        adminBtn = findViewById(R.id.adminBtn);
        BLEbtn = findViewById(R.id.BLEbtn);
        twentyFourBtn = findViewById(R.id.twentyFourBtn);
        alertsBtn = findViewById(R.id.alertsBtn);
        remoteBtn = findViewById(R.id.remoteBtn);
        updateGateUserBtn = findViewById(R.id.updateGateUserBtn);
        removeBtn = findViewById(R.id.removeBtn);
        gateUserBtn = findViewById(R.id.gateUserBtn);

        // Retrieve data from Intent
        Intent intent = getIntent();
        gateId = intent.getStringExtra("gateID");
        nameEt.setText(intent.getStringExtra("userName"));
        userTypeTxt.setText("Phone: " + intent.getStringExtra("userPhone") + " \nUser Type:");

        // Convert user type from decimal to binary representation and set corresponding checkboxes
        int decimalType = Integer.parseInt(intent.getStringExtra("userType"));
        int[] binaryType = convertDecimal(decimalType);
        int blue = Color.parseColor("#A9A9A9");
        if(binaryType[0] == 1){
            BLEbtn.setChecked(true);
            BLEbtn.setBackgroundTintList(ColorStateList.valueOf(getResources().getColor(R.color.blue)));
        }if(binaryType[1] == 1){
            remoteBtn.setChecked(true);
            remoteBtn.setBackgroundTintList(ColorStateList.valueOf(getResources().getColor(R.color.blue)));
        }if(binaryType[2] == 1){
            twentyFourBtn.setChecked(true);
            twentyFourBtn.setBackgroundTintList(ColorStateList.valueOf(getResources().getColor(R.color.blue)));
        }if(binaryType[3] == 1){
            alertsBtn.setChecked(true);
            alertsBtn.setBackgroundTintList(ColorStateList.valueOf(getResources().getColor(R.color.blue)));
        }if(binaryType[4] == 1){
            adminBtn.setChecked(true);
            adminBtn.setBackgroundTintList(ColorStateList.valueOf(getResources().getColor(R.color.blue)));
        }

        // Set OnClickListener for gateUserBtn to finish the activity
        gateUserBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        // Set OnClickListener for updateGateUserBtn to update user details
        updateGateUserBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // Update binaryType array based on checkbox states
                if(adminBtn.isChecked()){
                    binaryType[4] = 1;
                }if(alertsBtn.isChecked()){
                    binaryType[3] = 1;
                }if(twentyFourBtn.isChecked()){
                    binaryType[2] = 1;
                }if(remoteBtn.isChecked()){
                    binaryType[1] = 1;
                }if(BLEbtn.isChecked()){
                    binaryType[0] = 1;
                }if(!adminBtn.isChecked()){
                    binaryType[4] = 0;
                }if(!alertsBtn.isChecked()){
                    binaryType[3] = 0;
                }if(!twentyFourBtn.isChecked()){
                    binaryType[2] = 0;
                }if(!remoteBtn.isChecked()){
                    binaryType[1] = 0;
                }if(!BLEbtn.isChecked()){
                    binaryType[0] = 0;
                }

                // Convert binaryType array back to integer representation
                String sBinary = "";
                for(int i = 4; i>=0;i--){
                    sBinary += binaryType[i];
                }
                int intBinary = Integer.parseInt(sBinary);

                // Create Retrofit instance for network operations
                EasyGateAPI easyGate = ServerRequest.Request.retrofit.create(EasyGateAPI.class);
                NewUser newUser = new NewUser(intent.getStringExtra("userPhone"), intent.getStringExtra("userName"), convertBinary(intBinary));

                // Retrieve gate from Room database and update user details on the server
                gateId = intent.getStringExtra("gateID");
                UserDatabase userDatabase = UserDatabase.getDatabase(UpdateGateUserActivity.this);
                GatesDao gatesDao = userDatabase.gatesDao();
                LiveData<GateDB> gate = gatesDao.getGate(gateId);
                gate.observe(UpdateGateUserActivity.this, new Observer<GateDB>() {
                    @Override
                    public void onChanged(GateDB gateDB) {
                        // PERFORMANCE FIX: Run network calls in background thread
                        new Thread(() -> {
                            try {
                                Call<Void> updateGateUser = easyGate.updateGateUser(String.valueOf(gateDB.id), intent.getStringExtra("userID"), newUser);
                                updateGateUser.execute();
                                Call<GateUsersObject> listGateUsers = easyGate.listGateUsers(gateDB.id);
                                retrofit2.Response<GateUsersObject> resp = listGateUsers.execute();
                                if (resp.body() != null) usersList = resp.body().users;
                                setUserInfo(usersList);
                                runOnUiThread(() -> {
                                    GateUsersActivity.usersArrayList = usersArrayList;
                                    RecyclerAdapterUsers.usersArrayList = usersArrayList;
                                    if(GateUsersActivity.filteredList == null || GateUsersActivity.filteredList.size() == 0) {
                                        GateUsersActivity.adapter.setUsersList(usersArrayList);
                                    } else {
                                        ArrayList<Users> newFilterList = new ArrayList<>();
                                        for(Users tmpUser: usersArrayList){
                                            for(Users tmpFilterUser:GateUsersActivity.filteredList) {
                                                if (tmpUser.id.equals(tmpFilterUser.id)) newFilterList.add(tmpUser);
                                            }
                                        }
                                        GateUsersActivity.adapter.setUsersList(newFilterList);
                                    }
                                    finish();
                                });
                            } catch (IOException e) { runOnUiThread(() -> finish()); }
                        }).start();
                    }
                });
            }
        });

        // Set OnClickListener for removeBtn to prompt user confirmation before removing the user
        removeBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                AlertDialog.Builder builder = new AlertDialog.Builder(UpdateGateUserActivity.this);
                builder.setMessage("Are you sure you want to remove user?").setPositiveButton("Remove User", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        // Create Retrofit instance for network operations
                        EasyGateAPI easyGate = ServerRequest.Request.retrofit.create(EasyGateAPI.class);
                        gateId = intent.getStringExtra("gateID");
                        UserDatabase userDatabase = UserDatabase.getDatabase(UpdateGateUserActivity.this);
                        GatesDao gatesDao = userDatabase.gatesDao();
                        LiveData<GateDB> gate = gatesDao.getGate(gateId);
                        gate.observe(UpdateGateUserActivity.this, new Observer<GateDB>() {
                            @Override
                            public void onChanged(GateDB gateDB) {
                                // PERFORMANCE FIX: Run network calls in background thread
                                new Thread(() -> {
                                    try {
                                        Call<Void> removeGateUser = easyGate.removeGateUser(String.valueOf(gateDB.id), intent.getStringExtra("userID"));
                                        removeGateUser.execute();
                                        Call<GateUsersObject> listGateUsers = easyGate.listGateUsers(gateDB.id);
                                        retrofit2.Response<GateUsersObject> resp = listGateUsers.execute();
                                        if (resp.body() != null) usersList = resp.body().users;
                                        setUserInfo(usersList);
                                        runOnUiThread(() -> {
                                            GateUsersActivity.usersArrayList = usersArrayList;
                                            RecyclerAdapterUsers.usersArrayList = usersArrayList;
                                            GateUsersActivity.adapter.setUsersList(usersArrayList);
                                            finish();
                                        });
                                    } catch (IOException e) { runOnUiThread(() -> finish()); }
                                }).start();
                            }
                        });
                    }
                }).setNegativeButton("Cancel", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        // User clicked the Cancel button, do nothing
                    }
                });
                AlertDialog dialog = builder.create();
                dialog.show(); // Show the confirmation dialog
            }
        });

        // Set OnCheckedChangeListener for adminBtn to change its background color based on state
        adminBtn.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                if(adminBtn.isChecked()){
                    adminBtn.setBackgroundTintList(ColorStateList.valueOf(getResources().getColor(R.color.blue)));
                } else {
                    adminBtn.setBackgroundTintList(ColorStateList.valueOf(getResources().getColor(R.color.gray)));
                }
            }
        });

        // Set OnCheckedChangeListener for BLEbtn to change its background color based on state
        BLEbtn.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                if(BLEbtn.isChecked()){
                    BLEbtn.setBackgroundTintList(ColorStateList.valueOf(getResources().getColor(R.color.blue)));
                } else {
                    BLEbtn.setBackgroundTintList(ColorStateList.valueOf(getResources().getColor(R.color.gray)));
                }
            }
        });

        // Set OnCheckedChangeListener for twentyFourBtn to change its background color based on state
        twentyFourBtn.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                if(twentyFourBtn.isChecked()){
                    twentyFourBtn.setBackgroundTintList(ColorStateList.valueOf(getResources().getColor(R.color.blue)));
                } else {
                    twentyFourBtn.setBackgroundTintList(ColorStateList.valueOf(getResources().getColor(R.color.gray)));
                }
            }
        });

        // Set OnCheckedChangeListener for alertsBtn to change its background color based on state
        alertsBtn.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                if(alertsBtn.isChecked()){
                    alertsBtn.setBackgroundTintList(ColorStateList.valueOf(getResources().getColor(R.color.blue)));
                } else {
                    alertsBtn.setBackgroundTintList(ColorStateList.valueOf(getResources().getColor(R.color.gray)));
                }
            }
        });

        // Set OnCheckedChangeListener for remoteBtn to change its background color based on state
        remoteBtn.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                if(remoteBtn.isChecked()){
                    remoteBtn.setBackgroundTintList(ColorStateList.valueOf(getResources().getColor(R.color.blue)));
                } else {
                    remoteBtn.setBackgroundTintList(ColorStateList.valueOf(getResources().getColor(R.color.gray)));
                }
            }
        });
    }

    /**
     * Converts a decimal integer to a binary array representation.
     *
     * @param decimal The decimal integer to convert.
     * @return An integer array representing the binary equivalent.
     */
    private int[] convertDecimal(int decimal){
        int binary[] = new int[5];
        int index = 0;
        while(decimal > 0 && index < 5){
            binary[index++] = decimal%2;
            decimal = decimal/2;
        }
        return binary;
    }

    /**
     * Converts a binary integer to its decimal representation.
     *
     * @param n The binary integer to convert.
     * @return The decimal integer equivalent.
     */
    public int convertBinary(int n)
    {
        int num = n;
        int dec_value = 0;
        int base = 1;
        int temp = num;
        while (temp > 0) {
            int last_digit = temp % 10;
            temp = temp / 10;
            dec_value += last_digit * base;
            base = base * 2;
        }
        return dec_value;
    }

    /**
     * Sets user information retrieved from the server into the local usersArrayList.
     *
     * @param users The list of users retrieved from the server.
     */
    private void setUserInfo(List<Users> users){
        for (Users user : users) {
            usersArrayList.add(user);
        }
    }
}