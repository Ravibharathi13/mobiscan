package com.example.mobiscan;

import android.Manifest;
import android.app.Service;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.IBinder;
import android.telephony.SmsManager;
import android.util.Log;

import androidx.annotation.Nullable;
import androidx.core.app.ActivityCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;

import java.util.ArrayList;

public class AlertService extends Service {

    private static final String TAG = "AlertService";

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null; // Not a bound service
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        SharedPrefManager pref = new SharedPrefManager(this);
        String altNumber = pref.getAltNumber(); // 📌 set this when user registers

        if (altNumber == null || altNumber.isEmpty()) {
            Log.e(TAG, "❌ No alternate number set in SharedPref");
            stopSelf();
            return START_NOT_STICKY;
        }

        FusedLocationProviderClient fusedLocationClient =
                LocationServices.getFusedLocationProviderClient(this);

        // ✅ Check location permission
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED &&
                ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
                        != PackageManager.PERMISSION_GRANTED) {
            Log.e(TAG, "❌ Location permission not granted");
            sendSMS(altNumber, "🚨 SIM Changed! ❌ No location permission.");
            stopSelf();
            return START_NOT_STICKY;
        }

        // ✅ Try last known location first
        fusedLocationClient.getLastLocation().addOnSuccessListener(location -> {
            if (location != null) {
                sendLocationSMS(altNumber, location);
                stopSelf();
            } else {
                Log.w(TAG, "⚠️ Last location is null → requesting fresh location...");

                // ✅ Fallback: request fresh location
                fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
                        .addOnSuccessListener(freshLoc -> {
                            if (freshLoc != null) {
                                sendLocationSMS(altNumber, freshLoc);
                            } else {
                                sendSMS(altNumber, "🚨 SIM Changed! ⚠️ Location unavailable.");
                            }
                            stopSelf();
                        })
                        .addOnFailureListener(e -> {
                            Log.e(TAG, "❌ getCurrentLocation failed", e);
                            sendSMS(altNumber, "🚨 SIM Changed! ❌ Error getting location.");
                            stopSelf();
                        });
            }
        }).addOnFailureListener(e -> {
            Log.e(TAG, "❌ getLastLocation failed", e);
            sendSMS(altNumber, "🚨 SIM Changed! ❌ Error getting last location.");
            stopSelf();
        });

        return START_NOT_STICKY;
    }

    private void sendLocationSMS(String phone, Location loc) {
        String msg = "🚨 SIM Changed!\n" +
                "📍 Lat: " + loc.getLatitude() +
                ", Lon: " + loc.getLongitude() +
                "\nAccuracy: " + loc.getAccuracy() + "m\n" +
                "Google Maps: https://maps.google.com/?q=" +
                loc.getLatitude() + "," + loc.getLongitude();

        sendSMS(phone, msg);
    }

    private void sendSMS(String phone, String msg) {
        try {
            SmsManager smsManager = SmsManager.getDefault();
            ArrayList<String> parts = smsManager.divideMessage(msg); // split if too long
            smsManager.sendMultipartTextMessage(phone, null, parts, null, null);
            Log.d(TAG, "✅ SMS sent to " + phone);
        } catch (Exception e) {
            Log.e(TAG, "❌ Failed to send SMS: " + e.getMessage());
        }
    }
}
