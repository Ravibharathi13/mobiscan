package com.example.mobiscan;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.telephony.SubscriptionInfo;
import android.telephony.SubscriptionManager;
import android.telephony.TelephonyManager;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import java.util.List;

public class LoginActivity extends AppCompatActivity {

    EditText etName, etPhone, etEmail, etAlt, etSimSerial;
    Button btnRegister;
    SharedPrefManager prefManager;

    private static final int PERMISSION_REQUEST = 101;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        prefManager = new SharedPrefManager(this);

        // ✅ Skip login if already registered
        if (prefManager.isUserRegistered()) {
            startActivity(new Intent(this, MainActivity.class));
            finish();
            return;
        }

        setContentView(R.layout.activity_login);

        // ✅ Match XML IDs
        etName = findViewById(R.id.etName);
        etPhone = findViewById(R.id.etPhone);
        etEmail = findViewById(R.id.etEmail);
        etAlt = findViewById(R.id.etAlt);
        etSimSerial = findViewById(R.id.etSimSerial);
        btnRegister = findViewById(R.id.btnRegister);

        btnRegister.setOnClickListener(v -> {
            String name = etName.getText().toString().trim();
            String phone = etPhone.getText().toString().trim();
            String email = etEmail.getText().toString().trim();
            String alt = etAlt.getText().toString().trim();
            String manualSim = etSimSerial.getText().toString().trim();

            // 👉 Normalize phone numbers with +91 prefix
            if (!TextUtils.isEmpty(phone) && !phone.startsWith("+")) {
                phone = "+91" + phone;
            }
            if (!TextUtils.isEmpty(alt) && !alt.startsWith("+")) {
                alt = "+91" + alt;
            }

            if (TextUtils.isEmpty(name) || TextUtils.isEmpty(phone) ||
                    TextUtils.isEmpty(email) || TextUtils.isEmpty(alt)) {
                Toast.makeText(this, "⚠️ Please fill all fields", Toast.LENGTH_SHORT).show();
                return;
            }

            if (!TextUtils.isEmpty(manualSim)) {
                // ✅ User entered SIM manually
                saveAndProceed(name, phone, email, alt, manualSim);
            } else {
                // ✅ Try to fetch automatically
                if (ActivityCompat.checkSelfPermission(this, Manifest.permission.READ_PHONE_STATE)
                        != PackageManager.PERMISSION_GRANTED) {
                    ActivityCompat.requestPermissions(this,
                            new String[]{
                                    Manifest.permission.READ_PHONE_STATE,
                                    Manifest.permission.READ_PHONE_NUMBERS // Android 10+
                            }, PERMISSION_REQUEST);
                } else {
                    fetchSimIdentifierAndSave(name, phone, email, alt);
                }
            }
        });
    }

    /**
     * ✅ Try to fetch SIM Identifier (ICCID → fallback if restricted)
     */
    private String getSimIdentifier() {
        String simId = "UNKNOWN";
        try {
            TelephonyManager tm = (TelephonyManager) getSystemService(TELEPHONY_SERVICE);

            if (ActivityCompat.checkSelfPermission(this, Manifest.permission.READ_PHONE_STATE)
                    == PackageManager.PERMISSION_GRANTED) {

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP_MR1) {
                    SubscriptionManager subscriptionManager =
                            (SubscriptionManager) getSystemService(TELEPHONY_SUBSCRIPTION_SERVICE);

                    if (subscriptionManager != null) {
                        List<SubscriptionInfo> subscriptionInfos =
                                subscriptionManager.getActiveSubscriptionInfoList();

                        if (subscriptionInfos != null && !subscriptionInfos.isEmpty()) {
                            SubscriptionInfo info = subscriptionInfos.get(0);
                            simId = info.getIccId(); // ✅ ICCID if available
                        }
                    }
                } else {
                    simId = tm.getSimSerialNumber(); // Legacy Android
                }

                // 👉 If still empty (Android 10+), fallback
                if (TextUtils.isEmpty(simId)) {
                    String operator = tm.getSimOperatorName();   // Airtel, Jio, etc.
                    String operatorCode = tm.getSimOperator();   // MCC+MNC
                    simId = operator + "_" + operatorCode;
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        if (TextUtils.isEmpty(simId)) {
            simId = "UNKNOWN";
        }
        return simId;
    }

    /**
     * ✅ Fetch SIM safely and Save User
     */
    private void fetchSimIdentifierAndSave(String name, String phone, String email, String alt) {
        String simSerial = getSimIdentifier();
        saveAndProceed(name, phone, email, alt, simSerial);
    }

    /**
     * ✅ Save to SharedPreferences and move to MainActivity
     */
    private void saveAndProceed(String name, String phone, String email, String alt, String simSerial) {
        if ("UNKNOWN".equals(simSerial)) {
            Toast.makeText(this, "⚠️ SIM ID not readable! Saved as UNKNOWN.", Toast.LENGTH_LONG).show();
        } else {
            Toast.makeText(this, "✅ SIM ID: " + simSerial, Toast.LENGTH_LONG).show();
        }

        prefManager.saveUser(name, phone, email, alt, simSerial);

        startActivity(new Intent(LoginActivity.this, MainActivity.class));
        finish();
    }

    /**
     * ✅ Handle Permission Result
     */
    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == PERMISSION_REQUEST && grantResults.length > 0 &&
                grantResults[0] == PackageManager.PERMISSION_GRANTED) {

            String name = etName.getText().toString().trim();
            String phone = etPhone.getText().toString().trim();
            String email = etEmail.getText().toString().trim();
            String alt = etAlt.getText().toString().trim();

            if (!TextUtils.isEmpty(phone) && !phone.startsWith("+")) {
                phone = "+91" + phone;
            }
            if (!TextUtils.isEmpty(alt) && !alt.startsWith("+")) {
                alt = "+91" + alt;
            }

            fetchSimIdentifierAndSave(name, phone, email, alt);
        } else {
            Toast.makeText(this, "❌ Permission denied! Cannot fetch SIM serial.", Toast.LENGTH_SHORT).show();
        }
    }
}
