package com.example.easygate_001;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import java.io.IOException;

import retrofit2.Call;

/**
 * SplashScreenActivity displays a splash screen while initializing the application.
 */
public class SplashScreenActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash_screen);

        SharedPreferences sharedPreferences = getApplicationContext().getSharedPreferences("userDetails", Context.MODE_PRIVATE);
        String name = sharedPreferences.getString("name", "");
        String phoneNumber = sharedPreferences.getString("phone", "");
        String deviceId = sharedPreferences.getString("device_id", "");

        new Handler().postDelayed(new Runnable() {
            @Override
            public void run() {
                if(name != null && !name.isEmpty() && phoneNumber != null && !phoneNumber.isEmpty()) {
                    // PERFORMANCE FIX: Move network call to background thread
                    new Thread(() -> {
                        EasyGateAPI easyGate = ServerRequest.Request.retrofit.create(EasyGateAPI.class);
                        UserProperties userProperties = UserProperties.forLogin(phoneNumber);
                        Call<LoginResponse> callLogin = easyGate.login(userProperties);

                        LoginResponse loginResponse = null;
                        try {
                            retrofit2.Response<LoginResponse> response = callLogin.execute();
                            if (response.isSuccessful() && response.body() != null) {
                                loginResponse = response.body();
                            }
                        } catch (IOException e) {
                            // Proceed to main activity even on error
                        }

                        final boolean hasOverride = loginResponse != null && loginResponse.hasOverrideGroup();
                        SharedPreferences.Editor editor = sharedPreferences.edit();
                        editor.putBoolean("has_override_group", hasOverride);
                        editor.apply();

                        // Navigate on main thread
                        runOnUiThread(() -> {
                            Intent intent1 = new Intent(SplashScreenActivity.this, GateActivity.class);
                            startActivity(intent1);
                            finish();
                        });
                    }).start();
                } else {
                    // No user details, redirect to login
                    Intent intent2 = new Intent(SplashScreenActivity.this, LoginActivity.class);
                    startActivity(intent2);
                    finish();
                }
            }
        }, 1000);
    }
}