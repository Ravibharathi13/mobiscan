package com.example.mobiscan;

import android.content.Context;
import android.content.SharedPreferences;

public class SharedPrefManager {

    // SharedPreference File Name
    private static final String PREF_NAME = "mobiscan_prefs";

    // Keys for User details
    private static final String KEY_NAME = "name";
    private static final String KEY_PHONE = "phone";
    private static final String KEY_EMAIL = "email";
    private static final String KEY_ALT = "alt";
    private static final String KEY_SIM_ICCID = "sim_iccid";  // Store SIM ICCID

    // ✅ New key for tracking background service state
    private static final String KEY_SERVICE_RUNNING = "service_running";

    private final SharedPreferences sharedPreferences;
    private final SharedPreferences.Editor editor;

    // Constructor
    public SharedPrefManager(Context context) {
        sharedPreferences = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        editor = sharedPreferences.edit();
    }

    // ========================= Utility =========================

    /**
     * Normalize phone number (removes spaces, +, -, keeps only digits)
     */
    private String normalizeNumber(String number) {
        if (number == null) return "";
        return number.replaceAll("[^0-9]", ""); // keep only digits
    }

    // ========================= Save User =========================

    /**
     * Save all user details
     */
    public void saveUser(String name, String phone, String email, String alt, String simIccid) {
        editor.putString(KEY_NAME, name != null ? name : "");
        editor.putString(KEY_PHONE, normalizeNumber(phone));
        editor.putString(KEY_EMAIL, email != null ? email : "");
        editor.putString(KEY_ALT, normalizeNumber(alt));
        editor.putString(KEY_SIM_ICCID, simIccid != null ? simIccid : "");
        editor.apply();
    }

    // ========================= Getters =========================

    public String getUserName() {
        return sharedPreferences.getString(KEY_NAME, "");
    }

    public String getPhone() {
        return sharedPreferences.getString(KEY_PHONE, "");
    }

    public String getEmail() {
        return sharedPreferences.getString(KEY_EMAIL, "");
    }

    // ✅ Alternate number (always normalized)
    public String getAltNumber() {
        return sharedPreferences.getString(KEY_ALT, "");
    }

    public String getAltPhone() {
        return getAltNumber(); // alias for compatibility
    }

    // ✅ SIM serial
    public String getSimSerial() {
        return sharedPreferences.getString(KEY_SIM_ICCID, "");
    }

    // ========================= Updates =========================

    public void updateAltNumber(String newAlt) {
        editor.putString(KEY_ALT, normalizeNumber(newAlt));
        editor.apply();
    }

    public void setAltPhone(String number) {
        updateAltNumber(number); // alias for compatibility
    }

    public void updateSimSerial(String newSimIccid) {
        editor.putString(KEY_SIM_ICCID, newSimIccid != null ? newSimIccid : "");
        editor.apply();
    }

    // ========================= Checks =========================

    /**
     * Check if user has registered (Phone & SIM must be stored)
     */
    public boolean isUserRegistered() {
        return !getPhone().isEmpty() && !getSimSerial().isEmpty();
    }

    /**
     * Detect if SIM has been changed
     */
    public boolean isSimChanged(String currentSimIccid) {
        String savedSim = getSimSerial();
        return savedSim != null && !savedSim.isEmpty()
                && currentSimIccid != null
                && !savedSim.equals(currentSimIccid);
    }

    // ========================= Service State =========================

    public void setServiceRunning(boolean running) {
        editor.putBoolean(KEY_SERVICE_RUNNING, running);
        editor.apply();
    }

    public boolean isServiceRunning() {
        return sharedPreferences.getBoolean(KEY_SERVICE_RUNNING, false);
    }

    // ========================= Logout =========================

    public void logout() {
        editor.clear();
        editor.apply();
    }
}
