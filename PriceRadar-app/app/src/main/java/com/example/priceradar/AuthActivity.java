package com.example.priceradar;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.util.Log;
import android.util.Patterns;
import android.widget.*;

import com.google.firebase.auth.*;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.messaging.FirebaseMessaging;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;

public class AuthActivity extends AppCompatActivity {

    private EditText emailField, passwordField;
    private Button authBtn;
    private TextView switchMode;
    private FirebaseAuth mAuth;
    private boolean isLoginMode = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_auth);

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 101);
        }

        NotificationChannel channel = new NotificationChannel("price_drop", "Price Drop", NotificationManager.IMPORTANCE_DEFAULT);
        channel.setDescription("notifications when the price drops below the notifyPrice");
        NotificationManager notificationManager = getSystemService(NotificationManager.class);
        if (notificationManager != null) {
            notificationManager.createNotificationChannel(channel);
        }

        mAuth = FirebaseAuth.getInstance();

        emailField = findViewById(R.id.email);
        passwordField = findViewById(R.id.password);
        authBtn = findViewById(R.id.authBtn);
        switchMode = findViewById(R.id.switchMode);

        switchMode.setOnClickListener(v -> toggleMode());
        authBtn.setOnClickListener(v -> handleAuth());
    }

    private void toggleMode() {
        isLoginMode = !isLoginMode;
        if (isLoginMode) {
            authBtn.setText("Login");
            switchMode.setText("Don't have an account? Register");
        } else {
            authBtn.setText("Register");
            switchMode.setText("Already have an account? Login");
        }
    }

    private void handleAuth() {
        String email = emailField.getText().toString().trim();
        String password = passwordField.getText().toString().trim();

        if (!validate(email, password)) return;

        if (isLoginMode) {
            mAuth.signInWithEmailAndPassword(email, password)
                    .addOnCompleteListener(task -> {
                        if (task.isSuccessful()) {
                            getAndSaveFcmToken();
                            goToHome();
                        } else {
                            showError(task.getException());
                        }
                    });
        } else {
            mAuth.createUserWithEmailAndPassword(email, password)
                    .addOnCompleteListener(task -> {
                        if (task.isSuccessful()) {
                            FirebaseUser firebaseUser = mAuth.getCurrentUser();
                            if (firebaseUser != null) {
                                createUserDocument(firebaseUser.getUid(), email);
                            }
                        } else {
                            showError(task.getException());
                        }
                    });
        }
    }

    private void createUserDocument(String uid, String email) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();

        Map<String, Object> userData = new HashMap<>();
        userData.put("email", email);
        userData.put("createdAt", new Date());

        db.collection("users")
                .document(uid)
                .set(userData)
                .addOnSuccessListener(unused -> {
                    getAndSaveFcmToken();
                    goToHome();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Failed to create user data: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    goToHome();
                });
    }

    private void getAndSaveFcmToken() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) return;

        FirebaseMessaging.getInstance().getToken().addOnCompleteListener(task -> {
            if (!task.isSuccessful()) {
                Log.w("FCM", "Fetching FCM registration token failed", task.getException());
                return;
            }

            String token = task.getResult();
            FirebaseFirestore db = FirebaseFirestore.getInstance();

            Map<String, Object> tokenData = new HashMap<>();
            tokenData.put("token", token);
            tokenData.put("updatedAt", new Date());

            db.collection("fcmTokens")
                    .document(user.getUid())
                    .set(tokenData)
                    .addOnSuccessListener(aVoid -> Log.d("FCM", "Token saved successfully"))
                    .addOnFailureListener(e -> Log.w("FCM", "Error saving token", e));
        });
    }

    private boolean validate(String email, String password) {
        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Please fill in all fields", Toast.LENGTH_SHORT).show();
            return false;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            Toast.makeText(this, "Invalid email format", Toast.LENGTH_SHORT).show();
            return false;
        }
        if (password.length() < 6) {
            Toast.makeText(this, "Password must be at least 6 characters", Toast.LENGTH_SHORT).show();
            return false;
        }
        return true;
    }

    private void showError(Exception e) {
        Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_LONG).show();
    }

    private void goToHome() {
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }

    @Override
    protected void onStart() {
        super.onStart();
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser != null) {
            getAndSaveFcmToken();
            startActivity(new Intent(this, MainActivity.class));
            finish();
        }
    }
}
