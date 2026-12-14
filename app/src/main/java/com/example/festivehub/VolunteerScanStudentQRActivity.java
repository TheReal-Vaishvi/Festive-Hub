package com.example.festivehub;

import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.AppCompatButton;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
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

public class VolunteerScanStudentQRActivity extends AppCompatActivity {

    AppCompatButton btnScanStudentQR;
    FirebaseAuth auth;
    FirebaseFirestore db;
    GmsBarcodeScanner scanner;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_volunteer_scan_student_qr);

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        btnScanStudentQR = findViewById(R.id.btnvolunteerscanstudentqr);

        // Allow only QR code scanning
        GmsBarcodeScannerOptions options =
                new GmsBarcodeScannerOptions.Builder()
                        .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
                        .enableAutoZoom()
                        .build();

        scanner = GmsBarcodeScanning.getClient(this, options);

        btnScanStudentQR.setOnClickListener(v -> scanStudentQR());
    }

    private void scanStudentQR() {

        FirebaseUser currentUser = auth.getCurrentUser();

        if (currentUser == null) {
            Toast.makeText(this, "Please log in again.", Toast.LENGTH_SHORT).show();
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

                    validateStudentQR(qrData.trim());
                })
                .addOnCanceledListener(() ->
                        Toast.makeText(this, "Scanning cancelled.", Toast.LENGTH_SHORT).show())
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Unable to scan QR: " + e.getMessage(), Toast.LENGTH_LONG).show());
    }

    private void validateStudentQR(String qrData) {

        String[] parts = qrData.split("\\|");

        if (parts.length != 4 || !parts[0].equals("FESTIVEHUB_USER")) {
            Toast.makeText(this, "Invalid student QR code.",
                    Toast.LENGTH_LONG).show();
            return;
        }

        String studentId = parts[1];
        String eventId = parts[2];
        String qrToken = parts[3];

        FirebaseUser volunteer = auth.getCurrentUser();

        if (volunteer == null) {
            Toast.makeText(this, "Please log in again.",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        String volunteerUid = volunteer.getUid();

        // Check whether this volunteer is assigned to the event
        String assignmentId = eventId + "_" + volunteerUid;

        db.collection("VolunteerEventAssignments")
                .document(assignmentId)
                .get()
                .addOnSuccessListener(assignment -> {

                    if (!assignment.exists()) {
                        Toast.makeText(this,
                                "You are not assigned to this event.",
                                Toast.LENGTH_LONG).show();
                        return;
                    }

                    String assignedEventId = assignment.getString("eventId");
                    String assignedUid = assignment.getString("volunteerUid");

                    if (!eventId.equals(assignedEventId)
                            || !volunteerUid.equals(assignedUid)) {

                        Toast.makeText(this,
                                "You are not assigned to this event.",
                                Toast.LENGTH_LONG).show();
                        return;
                    }

                    // Check the student's registration
                    checkStudentRegistration(
                            studentId,
                            eventId,
                            qrToken
                    );
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this,
                                "Assignment verification failed: " + e.getMessage(),
                                Toast.LENGTH_LONG).show());
    }

    private void checkStudentRegistration(
            String studentId,
            String eventId,
            String qrToken) {

        String registrationId = studentId + "_" + eventId;

        db.collection("EventRegistrations")
                .document(registrationId)
                .get()
                .addOnSuccessListener(registration -> {

                    if (!registration.exists()) {
                        Toast.makeText(this,
                                "Student is not registered for this event.",
                                Toast.LENGTH_LONG).show();
                        return;
                    }

                    String savedToken = registration.getString("qrToken");
                    String status = registration.getString("status");
                    String savedEventId = registration.getString("eventId");
                    String savedStudentId = registration.getString("userId");
                    String eventTitle = registration.getString("eventTitle");

                    if (savedToken == null
                            || !savedToken.equals(qrToken)
                            || !"Registered".equals(status)
                            || !eventId.equals(savedEventId)
                            || !studentId.equals(savedStudentId)
                            || eventTitle == null) {

                        Toast.makeText(this,
                                "Invalid student QR or registration.",
                                Toast.LENGTH_LONG).show();
                        return;
                    }

                    // Registration and QR are valid
                    markStudentAttendance(
                            studentId,
                            eventId,
                            eventTitle,
                            qrToken
                    );
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Registration verification failed: " + e.getMessage(), Toast.LENGTH_LONG).show());
    }

    private void markStudentAttendance(
            String studentId,
            String eventId,
            String eventTitle,
            String qrToken) {
        String attendanceId = studentId + "_" + eventId;
        DocumentReference attendanceRef =
                db.collection("EventAttendance").document(attendanceId);

        FirebaseUser volunteer = auth.getCurrentUser();

        if (volunteer == null) {
            Toast.makeText(this, "Please log in again.",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        String volunteerUid = volunteer.getUid();

        // Create the student's attendance details
        Map<String, Object> attendance = new HashMap<>();

        attendance.put("userId", studentId);
        attendance.put("eventId", eventId);
        attendance.put("eventTitle", eventTitle);
        attendance.put("qrToken", qrToken);
        attendance.put("status", "Present");
        attendance.put("checkInTime", FieldValue.serverTimestamp());

        // Record which volunteer checked in the student
        attendance.put("checkedInBy", volunteerUid);

        // Prevent duplicate student attendance
        db.runTransaction(transaction -> {

            // existing attendance document
            DocumentSnapshot attendanceDocument =
                    transaction.get(attendanceRef);

            // attendance already exists
            if (attendanceDocument.exists()) {
                return false;
            }

            // save attendance
            transaction.set(attendanceRef, attendance);
            return true;

        }).addOnSuccessListener(isNewAttendance -> {

            if (isNewAttendance) {
                Toast.makeText(this, "Student attendance marked successfully!", Toast.LENGTH_LONG).show();
            }
            else {
                Toast.makeText(this, "Student has already checked in!", Toast.LENGTH_LONG).show();
            }

        }).addOnFailureListener(e ->
                Toast.makeText(this, "Attendance failed: " + e.getMessage(), Toast.LENGTH_LONG).show());
    }
}