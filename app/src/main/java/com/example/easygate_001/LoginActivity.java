package com.example.easygate_001;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;
import java.io.IOException;

import retrofit2.Call;

/**
 * LoginActivity handles the user login process.
 * It collects user details, validates them, and sends a verification request.
 */
public class LoginActivity extends AppCompatActivity {
    /**
     * Button to submit the login details.
     */
    private Button submit;

    /**
     * EditText for the user to enter their phone number.
     */
    private EditText phoneNumber;

    /**
     * EditText for the user to enter their name.
     */
    private EditText name;

    /**
     * Called when the activity is starting. This is where most initialization should go.
     *
     * @param savedInstanceState If the activity is being re-initialized after previously being shut down then this Bundle contains the data it most recently supplied. Otherwise it is null.
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        submit = findViewById(R.id.submit);
        phoneNumber = findViewById(R.id.phone);
        name = findViewById(R.id.name);

        submit.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                if (name.getText().toString().isEmpty() || phoneNumber.getText().toString().isEmpty()) {
                    Toast.makeText(LoginActivity.this, "Please enter all details", Toast.LENGTH_LONG).show();
                } else {
                    if (phoneNumber.getText().toString().length() < 10) {
                        Toast.makeText(LoginActivity.this, "Please make sure that your phone number is valid!", Toast.LENGTH_LONG).show();
                    } else {
                        // PERFORMANCE FIX: Run network call in background thread
                        String phoneStr = phoneNumber.getText().toString();
                        String nameStr = name.getText().toString();
                        EasyGateAPI easyGate = ServerRequest.Request.retrofit.create(EasyGateAPI.class);
                        UserProperties userProperties = new UserProperties(phoneStr, nameStr);
                        new Thread(() -> {
                            try { easyGate.sendVerifyPhone(userProperties).execute(); } catch (IOException e) { /* ignore */ }
                            runOnUiThread(() -> {
                                Intent intent = new Intent(LoginActivity.this, VerificationActivity.class);
                                intent.putExtra("PHONE", phoneStr);
                                intent.putExtra("NAME", nameStr);
                                startActivity(intent);
                                finish();
                            });
                        }).start();
                    }
                }
            }
        });
    }
}