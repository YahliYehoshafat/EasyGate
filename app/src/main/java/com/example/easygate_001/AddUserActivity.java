package com.example.easygate_001;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.database.Cursor;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.Observer;

import android.net.Uri;
import android.os.Bundle;
import android.provider.ContactsContract;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.Toast;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;

public class AddUserActivity extends AppCompatActivity {
    private Button chooseContactBtn;
    private EditText nameEditText;
    private EditText phoneEditText;
    private Button addUserBtn;
    private CheckBox adminBtn;
    private CheckBox BLEbtn;
    private CheckBox twentyFourBtn;
    private CheckBox alertsBtn;
    private CheckBox remoteBtn;
    private Button gateUsersBtn;
    private ArrayList<Users> usersList = new ArrayList<>();
    private List<Users> users;
    private static final int REQUEST_READ_CONTACTS_PERMISSION = 0;
    // Activity result launcher for contact picker
    private ActivityResultLauncher<Intent> activityResultLauncher = registerForActivityResult(new ActivityResultContracts
                    .StartActivityForResult(), result -> {
                if(result.getResultCode() == RESULT_OK){
                    Intent data = result.getData();
                    Cursor cursor = null,cursor2;
                    if(data != null){
                        Uri uri = data.getData();
                        if(uri != null){
                            cursor = getContentResolver().query(uri, null,null,null,null);
                        } if(cursor != null && cursor.moveToFirst()){
                            String contactId = cursor.getString(cursor.getColumnIndexOrThrow(ContactsContract.Contacts._ID));
                            String idResult = cursor.getString(cursor.getColumnIndexOrThrow(ContactsContract.Contacts.HAS_PHONE_NUMBER));

                            int idResultHold = Integer.parseInt(idResult);
                            if(idResultHold == 1){
                                cursor2 = getContentResolver().query(ContactsContract.CommonDataKinds.Phone.CONTENT_URI,null,ContactsContract.CommonDataKinds.Phone.CONTACT_ID + " = " + contactId,
                                        null, null);

                                if(cursor2 != null){
                                    cursor2.moveToFirst();
                                    String contactNumber = cursor2.getString(cursor2.getColumnIndexOrThrow(ContactsContract.
                                            CommonDataKinds.Phone.NUMBER));
                                    String name = cursor2.getString(cursor2.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone
                                            .DISPLAY_NAME));
                                    nameEditText.setText(name);
                                    phoneEditText.setText(contactNumber);
                                    //       Toast.makeText(AddUserActivity.this, "Name: "+name+"\nNumber: "+contactNumber, Toast.LENGTH_LONG).show();
                                }
                            }else {
                                Toast.makeText(AddUserActivity.this, "No contact number found!", Toast.LENGTH_LONG).show();
                            }
                        }
                    }
                }
            }
    );

    /**
     * Called when the activity is first created.
     *
     * @param savedInstanceState If the activity is being re-initialized after previously being shut down, this contains the data it most recently supplied in onSaveInstanceState(Bundle). Otherwise, it is null.
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_user);

        // Initialize UI elements
        int[] binaryType = {0,0,0,0,0};
        nameEditText = findViewById(R.id.nameEt);
        phoneEditText = findViewById(R.id.phoneEditText);
        chooseContactBtn = findViewById(R.id.chooseContactBtn);
        addUserBtn = findViewById(R.id.addUserBtn);
        adminBtn = findViewById(R.id.adminBtn);
        BLEbtn = findViewById(R.id.BLEbtn);
        twentyFourBtn = findViewById(R.id.twentyFourBtn);
        alertsBtn = findViewById(R.id.alertsBtn);
        remoteBtn = findViewById(R.id.remoteBtn);
        gateUsersBtn = findViewById(R.id.gateUsersBtn);

        // Set up button click listeners
        gateUsersBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        addUserBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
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
                // Convert binaryType array to a binary string
                String sBinary = "";
                for(int i = 4; i>=0;i--){
                    sBinary += binaryType[i];
                }
                int intBinary = Integer.parseInt(sBinary);


                NewUser newUser = new NewUser(String.valueOf(phoneEditText.getText()), String.valueOf(nameEditText.getText()), convertBinary(intBinary));
                EasyGateAPI easyGate = ServerRequest.Request.retrofit.create(EasyGateAPI.class);
                Intent intent = getIntent();
                UserDatabase userDatabase = UserDatabase.getDatabase(AddUserActivity.this);
                GatesDao gatesDao = userDatabase.gatesDao();
                LiveData<GateDB> gate = gatesDao.getGate(intent.getStringExtra("gateID"));
                gate.observe(AddUserActivity.this, new Observer<GateDB>() {
                    @Override
                    public void onChanged(GateDB gateDB) {
                        // PERFORMANCE FIX: Run network calls in background thread
                        new Thread(() -> {
                            try {
                                Call<Void> call = easyGate.addGateUser(String.valueOf(gateDB.id), newUser);
                                call.execute();
                                Call<GateUsersObject> call2 = easyGate.listGateUsers(gateDB.id);
                                retrofit2.Response<GateUsersObject> resp = call2.execute();
                                if (resp.body() != null) users = resp.body().users;
                                setUserInfo(users);
                                runOnUiThread(() -> {
                                    GateUsersActivity.usersArrayList = usersList;
                                    RecyclerAdapterUsers.usersArrayList = usersList;
                                    GateUsersActivity.adapter.setUsersList(usersList);
                                    finish();
                                });
                            } catch (IOException e) { runOnUiThread(() -> finish()); }
                        }).start();
                    }
                });
            }
        });
        // Set up checkbox change listeners
        adminBtn.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                if(adminBtn.isChecked()){
                    adminBtn.setBackgroundTintList(ColorStateList.valueOf(getResources().getColor(R.color.blue)));
                }else{
                    adminBtn.setBackgroundTintList(ColorStateList.valueOf(getResources().getColor(R.color.gray)));
                }
            }
        });
        BLEbtn.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                if(BLEbtn.isChecked()){
                    BLEbtn.setBackgroundTintList(ColorStateList.valueOf(getResources().getColor(R.color.blue)));
                }else{
                    BLEbtn.setBackgroundTintList(ColorStateList.valueOf(getResources().getColor(R.color.gray)));
                }
            }
        });
        twentyFourBtn.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                if(twentyFourBtn.isChecked()){
                    twentyFourBtn.setBackgroundTintList(ColorStateList.valueOf(getResources().getColor(R.color.blue)));
                }else{
                    twentyFourBtn.setBackgroundTintList(ColorStateList.valueOf(getResources().getColor(R.color.gray)));
                }
            }
        });
        alertsBtn.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                if(alertsBtn.isChecked()){
                    alertsBtn.setBackgroundTintList(ColorStateList.valueOf(getResources().getColor(R.color.blue)));
                }else{
                    alertsBtn.setBackgroundTintList(ColorStateList.valueOf(getResources().getColor(R.color.gray)));
                }
            }
        });
        remoteBtn.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                if(remoteBtn.isChecked()){
                    remoteBtn.setBackgroundTintList(ColorStateList.valueOf(getResources().getColor(R.color.blue)));
                }else{
                    remoteBtn.setBackgroundTintList(ColorStateList.valueOf(getResources().getColor(R.color.gray)));
                }
            }
        });

        // Set up choose contact button click listener
        chooseContactBtn.setOnClickListener(v -> requestContactsPermission());
    }

    /**
     * Requests permission to read contacts. If granted, starts the contact picker activity.
     */
    private void requestContactsPermission() {
        if(ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED){
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.READ_CONTACTS}, REQUEST_READ_CONTACTS_PERMISSION);
        }else{
            pickContact();
        }
    }

    /**
     * Launches the contact picker activity.
     */
    private void pickContact() {
        final Intent pickContact = new Intent(Intent.ACTION_PICK, ContactsContract.Contacts.CONTENT_URI);
        activityResultLauncher.launch(pickContact);
    }

    /**
     * Handles the result of the permission request.
     *
     * @param requestCode The request code passed in requestPermissions(android.app.Activity, String[], int).
     * @param permissions The requested permissions. Never null.
     * @param grantResults The grant results for the corresponding permissions which is either PERMISSION_GRANTED or PERMISSION_DENIED. Never null.
     */
    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if(requestCode == REQUEST_READ_CONTACTS_PERMISSION && grantResults.length > 0){
            pickContact();
        }
    }
    /**
     * Converts a binary number to its decimal representation.
     *
     * @param n The binary number.
     * @return The decimal representation of the binary number.
     */
    public int convertBinary(int n)
    {
        int num = n;
        int dec_value = 0;
        // Initializing base
        // value to 1, i.e 2^0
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
     * Populates the users list with data.
     *
     * @param users The list of users to populate.
     */
    private void setUserInfo(List<Users> users){
        for (Users user : users) {
            usersList.add(user);
        }
    }
}