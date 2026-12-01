package com.example.festivehub;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.AppCompatButton;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.mlkit.vision.barcode.common.Barcode;
import com.google.mlkit.vision.codescanner.GmsBarcodeScanner;
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions;
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class VolunteerScanEventQRActivity extends AppCompatActivity {
    AppCompatButton btnScanQR, btnscanstudentqr;
    FirebaseAuth auth;
    FirebaseFirestore db;
    GmsBarcodeScanner scanner;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_volunteer_scan_event_qr);

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        btnScanQR = findViewById(R.id.btnvolunteerscaneventqr);
        btnscanstudentqr = findViewById(R.id.btnscanstudentqr);

        GmsBarcodeScannerOptions options =
                new GmsBarcodeScannerOptions.Builder()
                        .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
                        .enableAutoZoom()
                        .build();

        scanner = GmsBarcodeScanning.getClient(this, options);

        // Scan admin event QR
        btnScanQR.setOnClickListener(v -> scanEventQR());

        // Scan student's personal QR
        btnscanstudentqr.setOnClickListener(v -> {
            Intent intent = new Intent(VolunteerScanEventQRActivity.this, VolunteerScanStudentQRActivity.class);
            startActivity(intent);
        });
    }

    private void scanEventQR() {

        FirebaseUser currentUser = auth.getCurrentUser();

        if (currentUser == null || currentUser.getEmail() == null) {
            Toast.makeText(this, "Please log in again.",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        scanner.startScan()
                .addOnSuccessListener(barcode -> {

                    String qrData = barcode.getRawValue();

                    if (qrData == null || qrData.trim().isEmpty()) {
                        Toast.makeText(this, "Invalid QR code.",
                                Toast.LENGTH_SHORT).show();
                        return;
                    }

                    validateQR(qrData.trim());
                })
                .addOnCanceledListener(() ->
                        Toast.makeText(this, "QR scanning cancelled.",
                                Toast.LENGTH_SHORT).show())
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Unable to scan QR: "
                                + e.getMessage(), Toast.LENGTH_LONG).show());
    }

    private void validateQR(String qrData) {

        String[] parts = qrData.split("\\|");

        if (parts.length != 3 || !parts[0].equals("FESTIVEHUB")) {
            Toast.makeText(this,
                    "This is not a valid FestiveHub event QR.",
                    Toast.LENGTH_LONG).show();
            return;
        }

        String eventId = parts[1];
        String qrToken = parts[2];

        FirebaseUser currentUser = auth.getCurrentUser();

        if (currentUser == null || currentUser.getEmail() == null) {
            Toast.makeText(this, "Please log in again.",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        String volunteerEmail = currentUser.getEmail()
                .toLowerCase(Locale.ROOT);

        db.collection("EventQR")
                .document(eventId)
                .get()
                .addOnSuccessListener(qrDocument -> {

                    if (!qrDocument.exists()
                            || !Boolean.TRUE.equals(qrDocument.getBoolean("active"))
                            || !qrToken.equals(qrDocument.getString("qrToken"))) {

                        Toast.makeText(this, "Invalid or inactive event QR.",
                                Toast.LENGTH_LONG).show();
                        return;
                    }

                    String eventTitle = qrDocument.getString("eventTitle");

                    if (eventTitle == null) {
                        Toast.makeText(this, "Event information is missing.",
                                Toast.LENGTH_SHORT).show();
                        return;
                    }

                    checkVolunteerAssignment(
                            eventId,
                            eventTitle,
                            qrToken,
                            volunteerEmail
                    );
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this,
                                "QR verification failed: " + e.getMessage(),
                                Toast.LENGTH_LONG).show());
    }

    // Check volunteer assignment
    private void checkVolunteerAssignment(
            String eventId,
            String eventTitle,
            String qrToken,
            String volunteerEmail) {

        FirebaseUser currentUser = auth.getCurrentUser();

        if (currentUser == null) {
            Toast.makeText(this, "Please log in again.",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        String volunteerUid = currentUser.getUid();
        String assignmentId = eventId + "_" + volunteerUid;

        db.collection("VolunteerEventAssignments")
                .document(assignmentId)
                .get()
                .addOnSuccessListener(document -> {

                    if (!document.exists()) {
                        Toast.makeText(this,
                                "Your assignment is not linked. Please ask admin to assign you again.",
                                Toast.LENGTH_LONG).show();
                        return;
                    }

                    String assignedEventId = document.getString("eventId");
                    String assignedUid = document.getString("volunteerUid");
                    String assignedEmail = document.getString("volunteerEmail");

                    if (!eventId.equals(assignedEventId)
                            || !volunteerUid.equals(assignedUid)
                            || assignedEmail == null
                            || !volunteerEmail.equalsIgnoreCase(assignedEmail)) {

                        Toast.makeText(this, "You are not assigned to this event.",
                                Toast.LENGTH_LONG).show();
                        return;
                    }
                    saveVolunteerAttendance(
                            eventId,
                            eventTitle,
                            qrToken,
                            volunteerEmail
                    );
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this,
                                "Unable to verify your assignment: " + e.getMessage(),
                                Toast.LENGTH_LONG).show());
    }
    private void saveVolunteerAttendance(
            String eventId,
            String eventTitle,
            String qrToken,
            String volunteerEmail) {

        FirebaseUser currentUser = auth.getCurrentUser();

        if (currentUser == null) {
            Toast.makeText(this, "Please log in again.",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        String userId = currentUser.getUid();
        String attendanceId = userId + "_" + eventId;

        DocumentReference attendanceRef =
                db.collection("VolunteerEventAttendance")
                        .document(attendanceId);

        db.runTransaction(transaction -> {

            if (transaction.get(attendanceRef).exists()) {
                return false;
            }

            Map<String, Object> attendance = new HashMap<>();

            attendance.put("userId", userId);
            attendance.put("volunteerEmail", volunteerEmail);
            attendance.put("eventId", eventId);
            attendance.put("eventTitle", eventTitle);
            attendance.put("qrToken", qrToken);
            attendance.put("status", "Present");
            attendance.put("checkInTime", FieldValue.serverTimestamp());

            transaction.set(attendanceRef, attendance);

            return true;

        }).addOnSuccessListener(isNewAttendance -> {

            if (isNewAttendance) {
                Toast.makeText(this,
                        "Volunteer attendance marked successfully!",
                        Toast.LENGTH_LONG).show();
            } else {
                Toast.makeText(this,
                        "You have already checked in for this event!",
                        Toast.LENGTH_LONG).show();
            }

        }).addOnFailureListener(e ->
                Toast.makeText(this,
                        "Unable to mark attendance: " + e.getMessage(),
                        Toast.LENGTH_LONG).show());
    }
}
