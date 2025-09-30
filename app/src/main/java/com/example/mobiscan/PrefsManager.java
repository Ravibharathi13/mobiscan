package com.example.mobiscan;

import android.content.Context;
import android.content.SharedPreferences;

public class PrefsManager {

    private static final String PREFS = "mobiscan_prefs";
    private static final String KEY_LAT = "last_latitude";
    private static final String KEY_LON = "last_longitude";
    private static final String KEY_ACC = "last_accuracy";
    private static final String KEY_SERVICE = "service_running";
    private static final String KEY_CUSTOM_TRIGGER = "custom_trigger";

    // ✅ NEW: trusted/alternate phone number (used for secure replies)
    private static final String KEY_ALT_PHONE = "alternate_phone";

    // ---------- Location (unchanged) ----------
    public static void saveLocation(Context ctx, double lat, double lon, float acc) {
        SharedPreferences sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        sp.edit()
                .putLong(KEY_LAT, Double.doubleToRawLongBits(lat))
                .putLong(KEY_LON, Double.doubleToRawLongBits(lon))
                .putFloat(KEY_ACC, acc)
                .apply();
    }

    public static double getLastLatitude(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        return Double.longBitsToDouble(sp.getLong(KEY_LAT, Double.doubleToRawLongBits(0.0)));
    }

    public static double getLastLongitude(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        return Double.longBitsToDouble(sp.getLong(KEY_LON, Double.doubleToRawLongBits(0.0)));
    }

    public static float getLastAccuracy(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        return sp.getFloat(KEY_ACC, 0f);
    }

    // ---------- Service state (unchanged) ----------
    public static void setServiceRunning(Context ctx, boolean running) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_SERVICE, running)
                .apply();
    }

    public static boolean isServiceRunning(Context ctx) {
        return ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getBoolean(KEY_SERVICE, false);
    }

    // ---------- Human-readable last location (unchanged) ----------
    public static String getLocationText(Context ctx) {
        double lat = getLastLatitude(ctx);
        double lon = getLastLongitude(ctx);
        float acc = getLastAccuracy(ctx);

        if (acc == 0f) {
            return "❌ No location saved yet.";
        } else {
            return "📍 " + lat + ", " + lon + " (±" + acc + "m)\n"
                    + "🌍 https://maps.google.com/?q=" + lat + "," + lon;
        }
    }

    // ---------- Custom trigger (unchanged) ----------
    public static void setCustomTrigger(Context ctx, String trigger) {
        if (trigger == null || trigger.trim().isEmpty()) return;
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_CUSTOM_TRIGGER, trigger.trim().toUpperCase())
                .apply();
    }

    public static String getCustomTrigger(Context ctx) {
        return ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString(KEY_CUSTOM_TRIGGER, "MY_TRIGGER")
                .toUpperCase();
    }

    // ---------- NEW: Alternate / Trusted number ----------
    /**
     * Save the trusted/alternate phone number.
     * Stored trimmed; you can pass in +91xxxxxxxxxx or local format.
     */
    public static void setAlternateNumber(Context ctx, String phone) {
        if (phone == null) return;
        String normalized = phone.trim();
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_ALT_PHONE, normalized)
                .apply();
    }

    /**
     * Get the trusted/alternate phone number (empty string if not set).
     */
    public static String getAlternateNumber(Context ctx) {
        String p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString(KEY_ALT_PHONE, "");
        return (p == null) ? "" : p.trim();
    }

    // ---------- Optional: clear all (unchanged) ----------
    public static void clearPrefs(Context ctx) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .clear()
                .apply();
    }
}
