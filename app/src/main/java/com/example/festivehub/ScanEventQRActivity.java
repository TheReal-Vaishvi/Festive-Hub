package com.example.festivehub;

import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import com.google.mlkit.vision.barcode.common.Barcode;
import com.google.mlkit.vision.codescanner.GmsBarcodeScanner;
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions;
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning;

import java.util.HashMap;
import java.util.Map;

public class ScanEventQRActivity extends AppCompatActivity {

    FirebaseFirestore db;
    FirebaseAuth auth;
    GmsBarcodeScanner scanner;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();

        // Check whether the student is logged in
        if (auth.getCurrentUser() == null) {
            Toast.makeText(this, "Please login first!", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Allow only QR code scanning
        GmsBarcodeScannerOptions options =
                new GmsBarcodeScannerOptions.Builder()
                        .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
                        .build();

        scanner = GmsBarcodeScanning.getClient(this, options);
        startQRScanner();
    }

    private void startQRScanner() {
        scanner.startScan()
                .addOnSuccessListener(barcode -> {

                    String qrContent = barcode.getRawValue();

                    if (qrContent == null || qrContent.isEmpty()) {
                        showMessage("Invalid QR code!");
                        finish();
                        return;
                    }
                    verifyQR(qrContent);
                })
                .addOnCanceledListener(this::finish)
                .addOnFailureListener(e -> {
                    showMessage("Scanner failed: " + e.getMessage());
                    finish();
                });
    }

    private void verifyQR(String qrContent) {

        String[] parts = qrContent.split("\\|", -1);

        // Check the QR code format
        if (parts.length != 3 ||
                !parts[0].equals("FESTIVEHUB") ||
                parts[1].isEmpty() ||
                parts[2].isEmpty()) {

            showMessage("Invalid FestiveHub QR code!");
            finish();
            return;
        }

        String eventId = parts[1];
        String scannedToken = parts[2];
        String userId = auth.getCurrentUser().getUid();

        // Verify the event QR document
        db.collection("EventQR")
                .document(eventId)
                .get()
                .addOnSuccessListener(qrDocument -> {

                    if (!qrDocument.exists()) {
                        showMessage("Event QR not found!");
                        finish();
                        return;
                    }

                    String savedToken = qrDocument.getString("qrToken");
                    Boolean active = qrDocument.getBoolean("active");

                    if (savedToken == null ||
                            !savedToken.equals(scannedToken) ||
                            !Boolean.TRUE.equals(active)) {

                        showMessage("Invalid or inactive QR code!");
                        finish();
                        return;
                    }

                    // Check whether the student registered for this event
                    String registrationId = userId + "_" + eventId;

                    db.collection("EventRegistrations")
                            .document(registrationId)
                            .get()
                            .addOnSuccessListener(registration -> {

                                if (!registration.exists()) {
                                    showMessage("You are not registered for this event!");
                                    finish();
                                    return;
                                }

                                saveAttendance(
                                        userId,
                                        eventId,
                                        qrDocument.getString("eventTitle"),
                                        scannedToken
                                );
                            })
                            .addOnFailureListener(e -> {
                                showMessage("Registration check failed: " + e.getMessage());
                                finish();
                            });
                })
                .addOnFailureListener(e -> {
                    showMessage("QR verification failed: " + e.getMessage());
                    finish();
                });
    }

    private void saveAttendance(String userId,
                                String eventId,
                                String eventTitle,
                                String qrToken) {

        String attendanceId = userId + "_" + eventId;

        DocumentReference attendanceRef =
                db.collection("EventAttendance").document(attendanceId);

        // Create the attendance details
        Map<String, Object> attendanceData = new HashMap<>();

        attendanceData.put("userId", userId);
        attendanceData.put("eventId", eventId);
        attendanceData.put("eventTitle", eventTitle);
        attendanceData.put("qrToken", qrToken);
        attendanceData.put("status", "Present");
        attendanceData.put("checkInTime", FieldValue.serverTimestamp());

        // Prevent duplicate attendance
        db.runTransaction(transaction -> {

            //existing attendance document
            DocumentSnapshot attendanceDocument =
                    transaction.get(attendanceRef);

            //  attendance already exists
            if (attendanceDocument.exists()) {
                return false;
            }

            // Save attendance
            transaction.set(attendanceRef, attendanceData);
            return true;

        }).addOnSuccessListener(saved -> {

            if (Boolean.TRUE.equals(saved)) {
                Toast.makeText(this, "Attendance marked successfully!", Toast.LENGTH_LONG).show();
            }
            else {
                Toast.makeText(this, "You have already checked in!", Toast.LENGTH_LONG).show();
            }

            finish();

        }).addOnFailureListener(e -> {
            Toast.makeText(this, "Attendance failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
            finish();
        });
    }

    private void showMessage(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }
}