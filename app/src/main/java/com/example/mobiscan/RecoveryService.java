package com.example.mobiscan;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Build;
import android.os.IBinder;
import android.util.Log;

import androidx.annotation.Nullable;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;

public class RecoveryService extends Service {

    private static final String TAG = "RecoveryService";
    private static final String CH_ID = "mobiscan_recovery";
    private FusedLocationProviderClient fused;
    private LocationCallback callback;

    @Override
    public void onCreate() {
        super.onCreate();
        fused = LocationServices.getFusedLocationProviderClient(this);

        // Foreground service must show notification immediately
        startInForeground();

        // Mark service as running in Prefs
        PrefsManager.setServiceRunning(this, true);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        startUpdates();
        return START_STICKY; // service will restart if killed
    }

    private void startInForeground() {
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel ch = new NotificationChannel(
                    CH_ID,
                    getString(R.string.notif_channel_name),
                    NotificationManager.IMPORTANCE_LOW
            );
            ch.setDescription(getString(R.string.notif_channel_desc));
            nm.createNotificationChannel(ch);
        }

        Notification n = new NotificationCompat.Builder(this, CH_ID)
                .setContentTitle("Mobiscan Recovery")
                .setContentText("📍 Tracking location in background")
                .setSmallIcon(R.mipmap.mobi) // app icon
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setOngoing(true)
                .build();

        startForeground(1001, n);
    }

    private void startUpdates() {
        LocationRequest req = new LocationRequest.Builder(10_000) // 10 sec interval
                .setMinUpdateIntervalMillis(5_000) // min 5 sec
                .setPriority(Priority.PRIORITY_HIGH_ACCURACY)
                .build();

        callback = new LocationCallback() {
            @Override
            public void onLocationResult(LocationResult result) {
                if (result != null) {
                    Location loc = result.getLastLocation();
                    if (loc != null) {
                        double lat = loc.getLatitude();
                        double lon = loc.getLongitude();
                        float acc = loc.getAccuracy();

                        Log.d(TAG, "📍 Location: " + lat + "," + lon);

                        // Save last known location
                        PrefsManager.saveLocation(RecoveryService.this, lat, lon, acc);

                        // 🔔 Broadcast so other components (SmsReceiver / SIMChangeReceiver) can use
                        Intent i = new Intent("MOBISCAN_LOCATION_UPDATE");
                        i.putExtra("lat", lat);
                        i.putExtra("lon", lon);
                        i.putExtra("acc", acc);
                        sendBroadcast(i);
                    }
                }
            }
        };

        // ✅ Permission check before requesting updates
        if (ActivityCompat.checkSelfPermission(this, android.Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED &&
                ActivityCompat.checkSelfPermission(this, android.Manifest.permission.ACCESS_COARSE_LOCATION)
                        != PackageManager.PERMISSION_GRANTED) {
            Log.e(TAG, "❌ Location permission not granted");
            return;
        }

        fused.requestLocationUpdates(req, callback, getMainLooper());
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (callback != null) {
            fused.removeLocationUpdates(callback);
        }
        PrefsManager.setServiceRunning(this, false);
        Log.d(TAG, "🛑 RecoveryService stopped");
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null; // not a bound service
    }
}
