package com.example.mobiscan;

import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

public class MainActivity extends AppCompatActivity {

    private static final int REQUEST_CODE_ENABLE_ADMIN = 1001;

    private TextView tvUsername, tvCurrentNumber, tvStatus;
    private LinearLayout layoutChangeNumber;
    private EditText etNewNumber;

    private SharedPrefManager prefManager;

    // Device Admin
    private DevicePolicyManager dpm;
    private ComponentName adminReceiver;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_main);

        // Initialize UI
        tvUsername = findViewById(R.id.tvUsername);
        tvCurrentNumber = findViewById(R.id.tvCurrentNumber);
        tvStatus = findViewById(R.id.tvStatus);
        Button btnStart = findViewById(R.id.btnStart);
        Button btnStop = findViewById(R.id.btnStop);
        Button btnChangeNumber = findViewById(R.id.btnChangeNumber);
        layoutChangeNumber = findViewById(R.id.layoutChangeNumber);
        etNewNumber = findViewById(R.id.etNewNumber);
        Button btnSaveNumber = findViewById(R.id.btnSaveNumber);
        Button btnLogout = findViewById(R.id.btnLogout);

        // SharedPrefManager
        prefManager = new SharedPrefManager(this);

        // Show saved details
        tvUsername.setText("Username: " +
                (prefManager.getUserName() != null ? prefManager.getUserName() : "Not set"));
        tvCurrentNumber.setText("Alternate Number: " +
                (prefManager.getAltNumber() != null ? prefManager.getAltNumber() : "Not set"));

        // Show service state
        updateServiceStatus();

        // Device Admin setup
        dpm = (DevicePolicyManager) getSystemService(Context.DEVICE_POLICY_SERVICE);
        adminReceiver = new ComponentName(this, AdminReceiver.class);

        if (!dpm.isAdminActive(adminReceiver)) {
            Intent intent = new Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN);
            intent.putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, adminReceiver);
            intent.putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                    "Mobiscan requires device admin permission to lock or wipe your phone if it’s stolen.");
            startActivityForResult(intent, REQUEST_CODE_ENABLE_ADMIN);
        }

        // Start Recovery
        btnStart.setOnClickListener(v -> {
            ContextCompat.startForegroundService(this, new Intent(this, RecoveryService.class));
            prefManager.setServiceRunning(true);
            updateServiceStatus();
            Toast.makeText(this, "Recovery started", Toast.LENGTH_SHORT).show();
        });

        // Stop Recovery
        btnStop.setOnClickListener(v -> {
            stopService(new Intent(this, RecoveryService.class));
            prefManager.setServiceRunning(false);
            updateServiceStatus();
            Toast.makeText(this, "Recovery stopped", Toast.LENGTH_SHORT).show();
        });

        // Toggle number change layout
        btnChangeNumber.setOnClickListener(v -> {
            layoutChangeNumber.setVisibility(

                    layoutChangeNumber.getVisibility() == View.GONE ? View.VISIBLE : View.GONE
            );
        });

        // Save new number
        btnSaveNumber.setOnClickListener(v -> {
            String newNumber = etNewNumber.getText().toString().trim();
            if (newNumber.isEmpty() || newNumber.length() < 10 || !newNumber.matches("^[+]?[0-9]{10,15}$")) {
                Toast.makeText(this, "Enter a valid phone number", Toast.LENGTH_SHORT).show();
                return;
            }
            prefManager.updateAltNumber(newNumber);
            tvCurrentNumber.setText("Alternate Number: " + newNumber);
            layoutChangeNumber.setVisibility(View.GONE);
            etNewNumber.setText("");
            Toast.makeText(this, "Number updated", Toast.LENGTH_SHORT).show();
        });

        // Logout
        btnLogout.setOnClickListener(v -> {
            prefManager.setServiceRunning(false);
            prefManager.logout();
            Toast.makeText(this, "Logged out successfully", Toast.LENGTH_SHORT).show();

            Intent i = new Intent(MainActivity.this, LoginActivity.class);
            i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(i);
            finish();
        });
    }

    private void updateServiceStatus() {
        boolean running = prefManager.isServiceRunning();
        tvStatus.setText("Recovery Service: " + (running ? "Running ✅" : "Stopped ❌"));
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_CODE_ENABLE_ADMIN) {
            if (dpm.isAdminActive(adminReceiver)) {
                Toast.makeText(this, "Device Admin enabled", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Device Admin NOT enabled", Toast.LENGTH_SHORT).show();
            }
        }
    }
}
