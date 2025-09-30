package com.example.mobiscan;

import android.Manifest;
import android.app.admin.DevicePolicyManager;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.telephony.SmsMessage;
import android.telephony.SmsManager;
import android.util.Log;

import androidx.core.content.ContextCompat;

/**
 * SmsReceiver - Handles incoming SMS commands for Mobiscan security features.
 */
public class SmsReceiver extends BroadcastReceiver {

    private static final String TAG = "SmsReceiver";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || !"android.provider.Telephony.SMS_RECEIVED".equals(intent.getAction())) {
            return; // Ignore non-SMS actions
        }

        Bundle bundle = intent.getExtras();
        if (bundle == null) return;

        Object[] pdus = (Object[]) bundle.get("pdus");
        if (pdus == null || pdus.length == 0) return;

        String format = bundle.getString("format"); // Required for API 23+

        for (Object obj : pdus) {
            SmsMessage sms;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                sms = SmsMessage.createFromPdu((byte[]) obj, format);
            } else {
                sms = SmsMessage.createFromPdu((byte[]) obj);
            }
            if (sms == null) continue;

            String from = sms.getDisplayOriginatingAddress();
            String body = sms.getMessageBody();
            if (from == null || body == null) continue;

            String msg = body.trim().toUpperCase();
            Log.d(TAG, "📩 SMS from " + from + " : " + msg);

            handleCommand(context, from, msg);
        }
    }

    /**
     * Handles recognized SMS commands securely.
     */
    private void handleCommand(Context context, String from, String msg) {
        SharedPrefManager pref = new SharedPrefManager(context);
        String altNumber = pref.getAltPhone();

        switch (msg) {
            case "MOBI START":
                startRecovery(context, from);
                sendLocation(context, from, false);
                break;

            case "MOBI STOP":
                stopRecovery(context, from);
                break;

            case "MOBI LOCATION":
                if (altNumber != null && !altNumber.isEmpty()) {
                    sendLocation(context, altNumber, false);
                } else {
                    sendSMS(context, from, "⚠️ Mobiscan: No alternate number set.");
                }
                break;

            case "MOBI ALARM":
                if (altNumber != null && from.equals(altNumber)) {
                    startAlarm(context, from);
                } else {
                    sendSMS(context, from, "⚠️ Mobiscan: Unauthorized alarm request.");
                    Log.w(TAG, "❌ Unauthorized ALARM request from " + from);
                }
                break;

            case "MOBI STOP ALARM":
                if (altNumber != null && from.equals(altNumber)) {
                    stopAlarm(context, from);
                } else {
                    sendSMS(context, from, "⚠️ Mobiscan: Unauthorized stop alarm request.");
                    Log.w(TAG, "❌ Unauthorized STOP ALARM request from " + from);
                }
                break;

            case "MOBI LOCK":
                if (altNumber != null && from.equals(altNumber)) {
                    lockDevice(context, from);
                } else {
                    sendSMS(context, from, "⚠️ Mobiscan: Unauthorized lock request.");
                    Log.w(TAG, "❌ Unauthorized LOCK request from " + from);
                }
                break;

            case "MOBI-6001 ERASE-4672":
                wipeDevice(context, from);
                break;

            default:
                sendSMS(context, from, "⚠️ Mobiscan: Unknown command. Try MOBI START.");
                Log.w(TAG, "❓ Unknown command from " + from + " : " + msg);
                break;
        }
    }

    // ---------------- Core Actions ----------------

    private void sendLocation(Context ctx, String to, boolean simAlert) {
        try {
            if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION)
                    != PackageManager.PERMISSION_GRANTED) {
                sendSMS(ctx, to, "⚠️ Mobiscan: Location permission not granted.");
                return;
            }

            LocationHelper helper = new LocationHelper(ctx);
            SharedPrefManager pref = new SharedPrefManager(ctx);

            if (simAlert) {
                String alt = pref.getAltPhone();
                helper.sendLocation((alt != null && !alt.isEmpty()) ? alt : to);
            } else {
                helper.sendLocation(to);
            }

        } catch (SecurityException se) {
            Log.e(TAG, "sendLocation security error: " + se.getMessage());
            sendSMS(ctx, to, "❌ Mobiscan: Location permission denied.");
        } catch (Exception e) {
            Log.e(TAG, "sendLocation failed: " + e.getMessage());
            sendSMS(ctx, to, "❌ Mobiscan: failed to get location.");
        }
    }

    private void startRecovery(Context ctx, String to) {
        try {
            Intent i = new Intent(ctx, RecoveryService.class);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                ctx.startForegroundService(i);
            } else {
                ctx.startService(i);
            }
            new SharedPrefManager(ctx).setServiceRunning(true);
            sendSMS(ctx, to, "✅ Mobiscan: recovery started.");
        } catch (Exception e) {
            Log.e(TAG, "startRecovery failed: " + e.getMessage());
            sendSMS(ctx, to, "❌ Mobiscan: failed to start recovery.");
        }
    }

    private void stopRecovery(Context ctx, String to) {
        try {
            ctx.stopService(new Intent(ctx, RecoveryService.class));
            new SharedPrefManager(ctx).setServiceRunning(false);
            AlarmPlayer.stop(ctx);
            sendSMS(ctx, to, "🛑 Mobiscan: recovery stopped.");
        } catch (Exception e) {
            Log.e(TAG, "stopRecovery failed: " + e.getMessage());
            sendSMS(ctx, to, "❌ Mobiscan: failed to stop recovery.");
        }
    }

    private void startAlarm(Context ctx, String to) {
        try {
            AlarmPlayer.play(ctx);
            sendSMS(ctx, to, "🔊 Mobiscan: alarm playing.");
        } catch (Exception e) {
            Log.e(TAG, "startAlarm failed: " + e.getMessage());
            sendSMS(ctx, to, "❌ Mobiscan: failed to start alarm.");
        }
    }

    private void stopAlarm(Context ctx, String to) {
        try {
            AlarmPlayer.stop(ctx);
            sendSMS(ctx, to, "🔇 Mobiscan: alarm stopped.");
        } catch (Exception e) {
            Log.e(TAG, "stopAlarm failed: " + e.getMessage());
            sendSMS(ctx, to, "❌ Mobiscan: failed to stop alarm.");
        }
    }

    private void lockDevice(Context ctx, String to) {
        try {
            DevicePolicyManager dpm =
                    (DevicePolicyManager) ctx.getSystemService(Context.DEVICE_POLICY_SERVICE);
            ComponentName admin = new ComponentName(ctx, AdminReceiver.class);
            if (dpm != null && dpm.isAdminActive(admin)) {
                dpm.lockNow();
                sendSMS(ctx, to, "🔒 Mobiscan: device locked.");
            } else {
                sendSMS(ctx, to, "⚠️ Enable Device Admin in Mobiscan first.");
            }
        } catch (Exception e) {
            Log.e(TAG, "lockDevice failed: " + e.getMessage());
            sendSMS(ctx, to, "❌ Mobiscan: failed to lock.");
        }
    }

    private void wipeDevice(Context ctx, String from) {
        try {
            SharedPreferences prefs = ctx.getSharedPreferences("MobiscanPrefs", Context.MODE_PRIVATE);
            String altNumber = prefs.getString("altNumber", null);

            if (altNumber == null || !from.equals(altNumber)) {
                sendSMS(ctx, from, "⚠️ Mobiscan: Unauthorized erase request.");
                Log.w(TAG, "❌ Unauthorized ERASE request from " + from);
                return;
            }

            DevicePolicyManager dpm =
                    (DevicePolicyManager) ctx.getSystemService(Context.DEVICE_POLICY_SERVICE);
            ComponentName admin = new ComponentName(ctx, AdminReceiver.class);

            if (dpm != null && dpm.isAdminActive(admin)) {
                dpm.wipeData(0);
                sendSMS(ctx, from, "⚠️ Mobiscan: wipe requested.");
            } else {
                sendSMS(ctx, from, "⚠️ Enable Device Admin in Mobiscan first.");
            }
        } catch (Exception e) {
            Log.e(TAG, "wipeDevice failed: " + e.getMessage());
            sendSMS(ctx, from, "❌ Mobiscan: failed to wipe.");
        }
    }

    // ---------------- SMS Helper ----------------
    private void sendSMS(Context ctx, String to, String text) {
        if (to == null || to.trim().isEmpty()) return;
        try {
            if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.SEND_SMS)
                    != PackageManager.PERMISSION_GRANTED) {
                Log.w(TAG, "SEND_SMS permission not granted.");
                return;
            }

            SmsManager smsManager = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
                    ? SmsManager.getSmsManagerForSubscriptionId(SmsManager.getDefaultSmsSubscriptionId())
                    : SmsManager.getDefault();

            smsManager.sendTextMessage(to, null, text, null, null);
            Log.d(TAG, "✅ SMS sent to " + to + " : " + text);
        } catch (Exception e) {
            Log.e(TAG, "SMS send failed: " + e.getMessage());
        }
    }
}
