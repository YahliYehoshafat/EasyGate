package com.example.easygate_001;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;

import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.FrameLayout;
import com.google.android.material.navigation.NavigationView;

import java.io.IOException;

import retrofit2.Call;

/**
 * Base activity class that implements a drawer layout with navigation capabilities.
 * Activities extending DrawerBaseActivity will have a navigation drawer and toolbar.
 */
public class DrawerBaseActivity extends AppCompatActivity implements NavigationView.OnNavigationItemSelectedListener {

    DrawerLayout drawerLayout;

    @Override
    public void setContentView(View view) {
        drawerLayout = (DrawerLayout) getLayoutInflater().inflate(R.layout.activity_drawer_base, null);
        FrameLayout container = drawerLayout.findViewById(R.id.activityContainer);
        container.addView(view);
        super.setContentView(drawerLayout);

        Toolbar toolbar = findViewById(R.id.toolBar);
        // FIX: בדיקה אם כבר קיים ActionBar לפני הגדרתו
        if (getSupportActionBar() == null) {
            setSupportActionBar(toolbar);
        }

        NavigationView navigationView = drawerLayout.findViewById(R.id.nav_view);
        navigationView.setNavigationItemSelectedListener(this);

        // Removed ActionBarDrawerToggle - no hamburger icon needed
        // User can still open drawer by swiping from left edge

        // Update version dynamically in menu
        updateVersionInMenu(navigationView);
    }

    /**
     * Updates the version text in the navigation menu from BuildConfig
     */
    private void updateVersionInMenu(NavigationView navigationView) {
        if (navigationView != null && navigationView.getMenu() != null) {
            MenuItem versionItem = navigationView.getMenu().findItem(R.id.nav_version);
            if (versionItem != null) {
                try {
                    String version = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
                    versionItem.setTitle("EasyGate version: " + version);
                } catch (Exception e) {
                    // Keep default version if error
                    versionItem.setTitle("EasyGate version: 1.0.83");
                }
            }
        }
    }

    /**
     * Handles navigation item selection from the navigation drawer.
     *
     * @param item The selected menu item.
     * @return true to consume the event here, false to allow normal menu processing to proceed.
     */
    @Override
    public boolean onNavigationItemSelected(@NonNull MenuItem item) {
        drawerLayout.closeDrawer(GravityCompat.START);
        int itemId = item.getItemId();

        if(itemId == R.id.nav_privacy){
            // Open Privacy Policy in browser
            String url = "https://crea-cell.com/EasyGate/privacy-policy.html";
            Intent browserIntent = new Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url));
            startActivity(browserIntent);
        } else if(itemId == R.id.nav_exit){
            // PERFORMANCE FIX: Run logout in background thread
            EasyGateAPI easyGate = ServerRequest.Request.retrofit.create(EasyGateAPI.class);
            Call<Void> call = easyGate.logout();
            new Thread(() -> {
                try { call.execute(); } catch (IOException e) { /* ignore */ }
                runOnUiThread(() -> finish());
            }).start();
        }
        // nav_version is disabled, so it won't be clicked

        return false;
    }

    /**
     * Sets the title for the activity's action bar.
     *
     * @param titleString The title to be set for the activity.
     */
    protected void allocateActivityTitle(String titleString){
        if(getSupportActionBar() != null){
            getSupportActionBar().setTitle(titleString);
        }
    }
}