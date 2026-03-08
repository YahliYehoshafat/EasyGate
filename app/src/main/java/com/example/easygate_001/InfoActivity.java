package com.example.easygate_001;

import androidx.appcompat.app.AppCompatActivity;

import android.os.Bundle;

import com.example.easygate_001.databinding.ActivityInfoBinding;

public class InfoActivity extends DrawerBaseActivity {

    ActivityInfoBinding activityInfoBinding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        activityInfoBinding = ActivityInfoBinding.inflate(getLayoutInflater());
        setContentView(activityInfoBinding.getRoot());
        allocateActivityTitle("About Easy Gate");
    }
}