package com.example.mobiscan;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import android.telephony.SmsManager;
import android.util.Log;

import androidx.core.app.ActivityCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;

import java.util.ArrayList;

/**
 * Handles fetching and sending location via SMS.
 * Works for both trigger commands (manual) and SIM-change events (auto).
 * ✅ Updated: Location is always sent ONLY to the alternate number stored in PrefsManager.
 */
public class LocationHelper {

    private static final String TAG = "LocationHelper";
    private final FusedLocationProviderClient fused;
    private final Context ctx;

    public LocationHelper(Context ctx) {
        this.ctx = ctx.getApplicationContext(); // safer
        fused = LocationServices.getFusedLocationProviderClient(this.ctx);
    }

    /**
     * Sends location SMS, but always to the trusted alternate number.
     */
    public void sendLocation(String ignoredSender) {
        // ✅ Always use alternate number from Prefs
        String phone = PrefsManager.getAlternateNumber(ctx);

        if (phone == null || phone.isEmpty()) {
            Log.e(TAG, "❌ No alternate number set in PrefsManager");
            return;
        }

        // Check location permissions
        if (ActivityCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
                ActivityCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            Log.e(TAG, "❌ Location permission not granted");
            sendSMS(phone, "❌ Mobiscan: no location permission.");
            return;
        }

        // Try last known location first
        fused.getLastLocation().addOnSuccessListener(loc -> {
            if (loc != null) {
                handleLocation(phone, loc);
            } else {
                Log.w(TAG, "⚠️ getLastLocation = null → requesting fresh location...");
                requestFreshLocation(phone);
            }
        }).addOnFailureListener(e -> {
            Log.e(TAG, "❌ getLastLocation failed", e);
            sendSMS(phone, "❌ Mobiscan: error getting location.");
        });
    }

    /**
     * Request fresh location if last known is null.
     */
    private void requestFreshLocation(String phone) {
        fused.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
                .addOnSuccessListener(freshLoc -> {
                    if (freshLoc != null) {
                        handleLocation(phone, freshLoc);
                    } else {
                        sendSMS(phone, "⚠️ Mobiscan: location unavailable (try again).");
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "❌ getCurrentLocation failed", e);
                    sendSMS(phone, "❌ Mobiscan: error getting location.");
                });
    }

    /**
     * Formats location, saves it, and sends via SMS.
     */
    private void handleLocation(String phone, Location loc) {
        // ✅ Save in PrefsManager (so we can fetch later)
        PrefsManager.saveLocation(ctx, loc.getLatitude(), loc.getLongitude(), loc.getAccuracy());

        String msg = "📍 Mobiscan Location:\n" +
                "Lat: " + loc.getLatitude() + "\n" +
                "Lon: " + loc.getLongitude() + "\n" +
                "Accuracy: " + loc.getAccuracy() + "m\n" +
                "Google Maps: https://maps.google.com/?q=" +
                loc.getLatitude() + "," + loc.getLongitude();

        sendSMS(phone, msg);
        Log.d(TAG, "📤 Sent location SMS → " + phone + " @ " + loc.getLatitude() + "," + loc.getLongitude());
    }

    /**
     * Send SMS (splits long messages).
     */
    private void sendSMS(String phone, String msg) {
        try {
            SmsManager sms = SmsManager.getDefault();
            ArrayList<String> parts = sms.divideMessage(msg); // split if too long
            sms.sendMultipartTextMessage(phone, null, parts, null, null);
            Log.d(TAG, "✅ SMS sent to " + phone);
        } catch (Exception e) {
            Log.e(TAG, "❌ SMS failed: " + e.getMessage());
        }
    }
}
