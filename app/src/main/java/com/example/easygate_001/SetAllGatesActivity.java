package com.example.easygate_001;

import androidx.appcompat.app.AppCompatActivity;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.RadioGroup;
import android.widget.Toast;
import java.io.IOException;

import retrofit2.Call;

public class SetAllGatesActivity extends AppCompatActivity {
    private RadioGroup radioGroup;
    private Button gateUsersBtn;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_set_all_gates);

        radioGroup = findViewById(R.id.radioGroup);
        gateUsersBtn = findViewById(R.id.gateUsersBtn);

        // Get override group client name from SharedPreferences
        SharedPreferences sharedPreferences = getSharedPreferences("userDetails", Context.MODE_PRIVATE);
        String overrideClient = sharedPreferences.getString("override_group_client", null);


        EasyGateAPI easyGate = ServerRequest.Request.retrofit.create(EasyGateAPI.class);

        radioGroup.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(RadioGroup group, int checkedId) {
                if (overrideClient == null || overrideClient.isEmpty()) {
                    Toast.makeText(SetAllGatesActivity.this, "Error: No override group client", Toast.LENGTH_SHORT).show();
                    return;
                }

                String action = null;

                if (checkedId == R.id.openAllGates) {
                    action = "open-all";
                } else if (checkedId == R.id.closeAllGates) {
                    action = "close-all";
                } else if (checkedId == R.id.auto) {
                    action = "auto";
                }

                if (action != null) {
                    // PERFORMANCE FIX: Run network call in background thread
                    OverrideGroupActionRequest request = new OverrideGroupActionRequest(action, overrideClient);
                    final String finalAction = action;
                    new Thread(() -> {
                        try {
                            retrofit2.Response<Void> response = easyGate.overrideGroupAction(request).execute();
                            runOnUiThread(() -> {
                                if (response.isSuccessful()) {
                                    Toast.makeText(SetAllGatesActivity.this, "Action completed: " + finalAction, Toast.LENGTH_SHORT).show();
                                } else {
                                    Toast.makeText(SetAllGatesActivity.this, "Error: " + response.code(), Toast.LENGTH_SHORT).show();
                                }
                            });
                        } catch (IOException e) {
                            runOnUiThread(() -> Toast.makeText(SetAllGatesActivity.this, "Network error", Toast.LENGTH_SHORT).show());
                        }
                    }).start();
                }
            }
        });

        gateUsersBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
    }
}