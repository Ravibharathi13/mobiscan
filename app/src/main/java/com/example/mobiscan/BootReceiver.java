package com.example.mobiscan;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.util.Log;

/**
 * BootReceiver:
 * Runs after the device finishes booting.
 * Ensures that RecoveryService starts automatically,
 * so SIM change detection and command listening continue.
 */
public class BootReceiver extends BroadcastReceiver {

    private static final String TAG = "BootReceiver";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || intent.getAction() == null) return;

        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())
                || Intent.ACTION_LOCKED_BOOT_COMPLETED.equals(intent.getAction())) {

            Log.d(TAG, "✅ Boot completed - starting RecoveryService");

            try {
                Intent serviceIntent = new Intent(context, RecoveryService.class);

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(serviceIntent);
                } else {
                    context.startService(serviceIntent);
                }

                Log.d(TAG, "🚀 RecoveryService started successfully after boot");
            } catch (Exception e) {
                Log.e(TAG, "❌ Failed to start RecoveryService after boot: " + e.getMessage());
            }
        }
    }
}
