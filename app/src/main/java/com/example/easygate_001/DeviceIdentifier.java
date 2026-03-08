package com.example.easygate_001;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.provider.Settings;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.UUID;

/**
 * DeviceIdentifier - מחלקה ליצירת מזהה יחודי למכשיר
 * משמשת לזיהוי ומניעת שימוש במספר טלפון על מספר מכשירים
 */
public class DeviceIdentifier {

    private static final String PREFS_NAME = "device_prefs";
    private static final String KEY_INSTANCE_ID = "instance_id";

    /**
     * יוצר מזהה יחודי למכשיר המבוסס על מספר פרמטרים
     *
     * @param context Application context
     * @return מזהה יחודי (SHA-256 hash)
     */
    public static String getDeviceId(Context context) {
        // 1. Android ID (משתנה לאחר איפוס מפעל)
        String androidId = Settings.Secure.getString(
                context.getContentResolver(),
                Settings.Secure.ANDROID_ID
        );

        // 2. Device model + manufacturer
        String deviceInfo = Build.MANUFACTURER + "_" +
                Build.MODEL + "_" +
                Build.DEVICE;

        // 3. App instance ID (UUID ייחודי לאפליקציה)
        String instanceId = getOrCreateInstanceId(context);

        // שלב הכל ליצירת hash יחודי
        String combined = androidId + deviceInfo + instanceId;

        return hashString(combined);
    }

    /**
     * מחזיר או יוצר Instance ID ייחודי
     *
     * @param context Application context
     * @return UUID string
     */
    private static String getOrCreateInstanceId(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String instanceId = prefs.getString(KEY_INSTANCE_ID, null);

        if (instanceId == null) {
            // צור UUID חדש ושמור אותו
            instanceId = UUID.randomUUID().toString();
            prefs.edit().putString(KEY_INSTANCE_ID, instanceId).apply();
        }

        return instanceId;
    }

    /**
     * מחשב SHA-256 hash של מחרוזת
     *
     * @param input המחרוזת להצפנה
     * @return Hex string של ה-hash
     */
    private static String hashString(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));

            // המר ל-Hex string
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();

        } catch (NoSuchAlgorithmException e) {
            e.printStackTrace();
            // fallback - החזר UUID אקראי
            return UUID.randomUUID().toString();
        }
    }

    /**
     * מחזיר את דגם המכשיר בפורמט קריא
     *
     * @return דגם המכשיר (לדוגמא: "Samsung Galaxy S21")
     */
    public static String getDeviceModel() {
        String manufacturer = Build.MANUFACTURER;
        String model = Build.MODEL;

        if (model.toLowerCase().startsWith(manufacturer.toLowerCase())) {
            return capitalize(model);
        } else {
            return capitalize(manufacturer) + " " + model;
        }
    }

    /**
     * מחזיר גרסת אנדרואיד
     *
     * @return גרסת OS (לדוגמא: "Android 13")
     */
    public static String getOsVersion() {
        return "Android " + Build.VERSION.RELEASE;
    }

    /**
     * עוזר להפוך את האות הראשונה לגדולה
     */
    private static String capitalize(String str) {
        if (str == null || str.isEmpty()) {
            return str;
        }
        return str.substring(0, 1).toUpperCase() + str.substring(1);
    }
}