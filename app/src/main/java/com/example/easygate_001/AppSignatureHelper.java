package com.example.easygate_001;

import android.content.Context;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.util.Base64;
import android.util.Log;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;

/**
 * TEMPORARY HELPER - Use once to get the app hash for SMS Retriever API.
 * Call AppSignatureHelper.logHash(this) in VerificationActivity.onCreate,
 * read the hash from Logcat (tag: APP_HASH), then DELETE this file.
 */
public class AppSignatureHelper {

    private static final String TAG = "APP_HASH";

    public static void logHash(Context context) {
        try {
            PackageManager pm = context.getPackageManager();
            String packageName = context.getPackageName();
            Signature[] signatures = pm.getPackageInfo(packageName, PackageManager.GET_SIGNATURES).signatures;
            for (Signature sig : signatures) {
                String hash = computeHash(packageName, sig.toCharsString());
                if (hash != null) {
                    Log.d(TAG, "App hash for SMS Retriever: [" + hash + "]");
                }
            }
        } catch (PackageManager.NameNotFoundException e) {
            Log.e(TAG, "Package not found", e);
        }
    }

    private static String computeHash(String packageName, String signature) {
        try {
            String appInfo = packageName + " " + signature;
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            md.update(appInfo.getBytes(StandardCharsets.UTF_8));
            byte[] hashBytes = Arrays.copyOfRange(md.digest(), 0, 9);
            String base64Hash = Base64.encodeToString(hashBytes, Base64.NO_PADDING | Base64.NO_WRAP);
            return base64Hash.substring(0, 11);
        } catch (NoSuchAlgorithmException e) {
            return null;
        }
    }
}
