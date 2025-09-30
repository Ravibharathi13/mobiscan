package com.example.mobiscan;

import android.Manifest;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Handler;
import android.os.Looper;
import android.telephony.SubscriptionInfo;
import android.telephony.SubscriptionManager;
import android.util.Log;
import android.widget.Toast;

import androidx.core.app.ActivityCompat;

import java.util.List;

public class SIMChangeReceiver extends BroadcastReceiver {

    private static final String TAG = "SIMChangeReceiver";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent != null && "android.intent.action.SIM_STATE_CHANGED".equals(intent.getAction())) {
            try {
                //  Permission check
                if (ActivityCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE)
                        != PackageManager.PERMISSION_GRANTED) {
                    Log.e(TAG, "❌ Missing permission: READ_PHONE_STATE");
                    return;
                }

                SubscriptionManager subscriptionManager =
                        (SubscriptionManager) context.getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE);

                if (subscriptionManager == null) {
                    Log.e(TAG, "❌ SubscriptionManager unavailable");
                    return;
                }

                List<SubscriptionInfo> subscriptionInfos = subscriptionManager.getActiveSubscriptionInfoList();
                if (subscriptionInfos == null || subscriptionInfos.isEmpty()) {
                    Log.e(TAG, "❌ No active SIM found");
                    return;
                }

                //  Get first SIM ICCID
                String currentIccId = subscriptionInfos.get(0).getIccId();
                if (currentIccId == null) {
                    Log.e(TAG, "❌ Could not fetch SIM ICCID");
                    return;
                }

                SharedPrefManager prefManager = new SharedPrefManager(context);
                String savedIccId = prefManager.getSimSerial();

                //  Store ICCID first time
                if (savedIccId == null || savedIccId.isEmpty()) {
                    prefManager.updateSimSerial(currentIccId);
                    Log.d(TAG, "✅ First SIM ICCID stored: " + currentIccId);
                    return;
                }
                
                //  Compare stored ICCID vs current
                if (!savedIccId.equals(currentIccId)) {
                    Log.w(TAG, "⚠️ SIM card changed!");

                    String altNumber = prefManager.getAltNumber();
                    if (altNumber == null || altNumber.trim().isEmpty()) {
                        Toast.makeText(context, "⚠️ No alternate number set!", Toast.LENGTH_LONG).show();
                        return;
                    }

                    // ⏳ Delay 15 seconds before sending SMS with location
                    new Handler(Looper.getMainLooper()).postDelayed(() -> {
                        try {
                            LocationHelper helper = new LocationHelper(context);
                            helper.sendLocation(altNumber);

                            Toast.makeText(context,
                                    "⚠️ SIM Change detected! Location sent to " + altNumber,
                                    Toast.LENGTH_LONG).show();

                            Log.d(TAG, "📩 Alert SMS sent after 15 sec delay");

                            // ✅ Save new SIM ICCID for next detection
                            prefManager.updateSimSerial(currentIccId);

                        } catch (Exception ex) {
                            Log.e(TAG, "❌ Error while sending delayed SMS", ex);
                        }
                    }, 15000); // 15 sec delay

                } else {
                    Log.d(TAG, "✅ SIM ICCID matches saved ICCID");
                }

            } catch (SecurityException se) {
                Log.e(TAG, "❌ SecurityException: " + se.getMessage());
            } catch (Exception e) {
                Log.e(TAG, "❌ Error in SIMChangeReceiver", e);
            }
        }
    }
}

