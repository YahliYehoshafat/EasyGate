package com.example.easygate_001;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.Observer;
import androidx.recyclerview.widget.LinearLayoutManager;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.AsyncTask;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import retrofit2.Call;

/**
 * UpdateGateActivity allows users to update the properties of a gate.
 * It retrieves gate details from a Room database, displays them for editing,
 * and updates the server with the modified information upon user confirmation.
 */
public class UpdateGateActivity extends AppCompatActivity {

    private Button backToMenuBtn;
    private Button updateGateBtn;
    private Button usersBtn;
    private Button historyBtn;
    private EditText nameGateEt;
    private TextView gateIdTxt;
    private String gateId;
    private int intId;
    private String gateName = "";
    private ArrayList<Gate> gateArrayList;
    private List<Gate> gatesList = new ArrayList<>();
    public static GateDB gate;
    private ArrayList<GateDB> roomGateArrayList = GateActivity.roomGateArrayList;

    // TextWatcher to enable update button when text changes
    private TextWatcher textWatcher = new TextWatcher() {
        @Override
        public void beforeTextChanged(CharSequence s, int start, int count, int after) {
        }

        @Override
        public void onTextChanged(CharSequence s, int start, int before, int count) {
            updateGateBtn.setEnabled(true);
            updateGateBtn.setBackgroundTintList(ColorStateList.valueOf(getResources().getColor(R.color.blue)));
        }

        @Override
        public void afterTextChanged(Editable s) {

        }
    };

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
        setContentView(R.layout.activity_update_gate); // Set the content view to the layout defined in activity_update_gate.xml

        // Initialize UI components
        nameGateEt = findViewById(R.id.nameGateEt);
        usersBtn = findViewById(R.id.usersBtn);
        historyBtn = findViewById(R.id.historyBtn);
        updateGateBtn = findViewById(R.id.updateGateBtn);
        backToMenuBtn = findViewById(R.id.backToMenuBtn);
        gateIdTxt = findViewById(R.id.gateIdTxt);

        // Retrieve gate ID from intent
        Intent intent = getIntent();
        gateId = intent.getStringExtra("ID");
        intId = intent.getIntExtra("intID", -1);
        gateIdTxt.setText("Gate ID: "+ gateId);

        // Initialize Room database and observe changes in gate details
        UserDatabase userDatabase = UserDatabase.getDatabase(this);
        GatesDao gatesDao = userDatabase.gatesDao();
        LiveData<GateDB> gate = gatesDao.getGate(gateId);
        gate.observe(this, new Observer<GateDB>() {
            @Override
            public void onChanged(GateDB gateDB) {
                // Populate UI with gate details from Room database
                nameGateEt.setText(gateDB.name);
                gateName = gateDB.name;
                int binary[] = convertDecimal(gateDB.userTypeNew);
                if(binary[4] != 1){
                    usersBtn.setVisibility(View.INVISIBLE);
                    historyBtn.setVisibility(View.INVISIBLE);
                }
                // Enable text watcher to update button state based on text changes
                if(nameGateEt.getText().toString().equals(gateName) && gateName != ""){
                    nameGateEt.addTextChangedListener(textWatcher);
                }
            }
        });

        // Set onClickListener for update button
        updateGateBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // Create OkHttpClient with extended timeout settings
                OkHttpClient client = new OkHttpClient.Builder()
                        .connectTimeout(30, TimeUnit.SECONDS)
                        .writeTimeout(30, TimeUnit.SECONDS)
                        .readTimeout(30, TimeUnit.SECONDS)
                        .build();

                // Create Retrofit instance for network operations
                EasyGateAPI easyGate = ServerRequest.Request.retrofit.create(EasyGateAPI.class);
                Intent intent = getIntent();
                UserDatabase userDatabase = UserDatabase.getDatabase(UpdateGateActivity.this);
                GatesDao gatesDao = userDatabase.gatesDao();
                LiveData<GateDB> gate = gatesDao.getGate(intent.getStringExtra("ID"));
                gate.observe(UpdateGateActivity.this, new Observer<GateDB>() {
                    @Override
                    public void onChanged(GateDB gateDB) {
                        // PERFORMANCE FIX: Run network call in background thread
                        new Thread(() -> {
                            try {
                                Call<Void> updateGateProperties = easyGate.updateGateProperties(String.valueOf(gateDB.id), String.valueOf(nameGateEt.getText()));
                                updateGateProperties.execute();
                                getGatesList();
                            } catch (IOException e) {
                                // ignore
                            }
                            runOnUiThread(() -> finish());
                        }).start();
                    }
                });
            }
        });

        // Set onClickListener for back button
        backToMenuBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish(); // Finish the activity and return to previous screen
            }
        });

        // Set onClickListener for users button
        usersBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // Navigate to GateUsersActivity to manage users associated with the gate
                Intent intent = new Intent(UpdateGateActivity.this, GateUsersActivity.class);
                intent.putExtra("ID", gateId);
                startActivity(intent);
            }
        });

        // Set onClickListener for history button
        historyBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // Navigate to GateUsersActivity to manage users associated with the gate
                Intent intent = new Intent(UpdateGateActivity.this, GateHistoryActivity.class);
                intent.putExtra("gate_id", intId);
                intent.putExtra("gate_name", gateName);
                startActivity(intent);
            }
        });
    }

    /**
     * Retrieves the list of gates from the server.
     */
    public void getGatesList(){
        // PERFORMANCE FIX: Already called from background thread - runs inline
        EasyGateAPI easyGate = ServerRequest.Request.retrofit.create(EasyGateAPI.class);
        Call<GatesObject> gates_obj = easyGate.gates_obj();
        gatesList = new ArrayList<>();
        try {
            retrofit2.Response<GatesObject> resp = gates_obj.execute();
            if (resp.body() != null) gatesList = resp.body().gates;
        } catch (IOException e) {
            return;
        }
        setGateInfo(gatesList);
        updateDB();
        RecyclerAdapterGates.gateDBList = roomGateArrayList;
    }

    /**
     * Converts a decimal number to a binary array representation.
     *
     * @param decimal The decimal number to convert.
     * @return An array representing the binary form of the decimal number.
     */
    private int[] convertDecimal(int decimal){
        int binary[] = new int[5];
        int index = 0;
        while(decimal > 0 && index < 5){
            binary[index++] = decimal%2;
            decimal = decimal/2;
        }
        for(int i = index-1;i >= 0;i--){
            System.out.print(binary[i]);
        }
        return binary;
    }

    /**
     * Populates the local gateArrayList with Gate objects.
     *
     * @param gates The list of Gate objects retrieved from the server.
     */
    private void setGateInfo(List<Gate> gates){
        gateArrayList = new ArrayList<>();
        for (Gate gate : gates) {
            gateArrayList.add(gate);
        }
    }

    /**
     * Updates the local Room database with the modified gate information.
     */
    private void updateDB(){
        // Update local gate information with new names
        for(int i = 0;i< roomGateArrayList.size();i++){
            roomGateArrayList.get(i).name = gatesList.get(i).name;
        }

        // Asynchronously update Room database
        AsyncTask.execute(new Runnable() {
            @Override
            public void run() {
                UserDatabase.getDatabase(getApplicationContext()).gatesDao().updateName(nameGateEt.getText().toString(), gateId);
            }
        });
    }
}