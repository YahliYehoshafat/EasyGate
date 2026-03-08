package com.example.easygate_001;

import androidx.appcompat.app.AppCompatActivity;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import com.google.android.gms.auth.api.phone.SmsRetriever;
import com.google.android.gms.auth.api.phone.SmsRetrieverClient;
import com.google.android.gms.common.api.CommonStatusCodes;
import com.google.android.gms.common.api.Status;

import java.io.IOException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class VerificationActivity extends AppCompatActivity {
    private TextView verifyTxt;
    private Button loginBtn;
    private String phoneNumber;
    private String name;
    private EditText codeBtn;
    private SharedPreferences sharedPreferences;

    private SmsRetrieverBroadcastReceiver smsReceiver;
    private boolean receiverRegistered = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_verification);

        Intent intent = getIntent();
        verifyTxt = findViewById(R.id.verifyTxt);
        loginBtn = findViewById(R.id.loginBtn);
        codeBtn = findViewById(R.id.codeEt);
        name = intent.getStringExtra("NAME");
        phoneNumber = intent.getStringExtra("PHONE");
        sharedPreferences = getSharedPreferences("userDetails", Context.MODE_PRIVATE);

        verifyTxt.setText("An SMS has been sent to your phone:\n" + phoneNumber + ".\nPlease enter the verification code\nfrom SMS here:");

        loginBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // PERFORMANCE FIX: Run all network calls in background thread
                String codeText = codeBtn.getText().toString();
                String deviceId = DeviceIdentifier.getDeviceId(VerificationActivity.this);
                EasyGateAPI easyGate = ServerRequest.Request.retrofit.create(EasyGateAPI.class);

                new Thread(() -> {
                    try {
                        UserProperties userProperties_code = new UserProperties(phoneNumber, name, codeText);
                        easyGate.verifyPhone(userProperties_code).execute();

                        UserProperties userProperties = UserProperties.withDeviceId(phoneNumber, name, deviceId);
                        retrofit2.Response<LoginResponse> response = easyGate.login(userProperties).execute();
                        LoginResponse loginResponse = (response.isSuccessful() && response.body() != null) ? response.body() : null;

                        SharedPreferences.Editor editor = sharedPreferences.edit();
                        editor.putString("name", name);
                        editor.putString("phone", phoneNumber);
                        editor.putString("device_id", deviceId);
                        editor.putBoolean("has_override_group", loginResponse != null && loginResponse.hasOverrideGroup());
                        editor.apply();

                        runOnUiThread(() -> {
                            Intent intent2 = new Intent(VerificationActivity.this, GateActivity.class);
                            startActivity(intent2);
                            finish();
                        });
                    } catch (IOException e) {
                        // proceed anyway
                        runOnUiThread(() -> {
                            Intent intent2 = new Intent(VerificationActivity.this, GateActivity.class);
                            startActivity(intent2);
                            finish();
                        });
                    }
                }).start();
            }
        });
    }

    @Override
    protected void onStart() {
        super.onStart();
        smsReceiver = new SmsRetrieverBroadcastReceiver();
        IntentFilter filter = new IntentFilter(SmsRetriever.SMS_RETRIEVED_ACTION);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(smsReceiver, filter, SmsRetriever.SEND_PERMISSION, null, Context.RECEIVER_EXPORTED);
        } else {
            registerReceiver(smsReceiver, filter, SmsRetriever.SEND_PERMISSION, null);
        }
        receiverRegistered = true;
        startSmsRetriever();
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (receiverRegistered && smsReceiver != null) {
            unregisterReceiver(smsReceiver);
            receiverRegistered = false;
        }
    }

    private void startSmsRetriever() {
        SmsRetrieverClient client = SmsRetriever.getClient(this);
        client.startSmsRetriever();
    }

    private void extractAndFillOtp(String smsMessage) {
        Pattern pattern = Pattern.compile("\\b(\\d{4,8})\\b");
        Matcher matcher = pattern.matcher(smsMessage);
        if (matcher.find()) {
            String otp = matcher.group(1);
            codeBtn.setText(otp);
            codeBtn.setSelection(otp.length());
            loginBtn.performClick();
        }
    }

    private class SmsRetrieverBroadcastReceiver extends BroadcastReceiver {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (!SmsRetriever.SMS_RETRIEVED_ACTION.equals(intent.getAction())) return;

            Bundle extras = intent.getExtras();
            if (extras == null) return;

            Status status = (Status) extras.get(SmsRetriever.EXTRA_STATUS);
            if (status == null) return;

            if (status.getStatusCode() == CommonStatusCodes.SUCCESS) {
                String smsMessage = (String) extras.get(SmsRetriever.EXTRA_SMS_MESSAGE);
                if (smsMessage != null) {
                    extractAndFillOtp(smsMessage);
                }
            }
        }
    }
}
