package com.example.festivehub;

import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class AdminEventAttendanceActivity extends AppCompatActivity {

    TextView txtbackattendance, txtattendanceeventtitle, txtattendancecount,txtstudentattendancecount,txtvolunteerattendancecount,
            txtnostudentattendance,txtnovolunteerattendance;

    LinearLayout layoutstudentattendance, layoutvolunteerattendance;

    FirebaseFirestore db;

    String eventId, eventTitle;

    int studentCount = 0;
    int volunteerCount = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_event_attendance);
        txtbackattendance = findViewById(R.id.txtbackattendance);
        txtattendanceeventtitle = findViewById(R.id.txtattendanceeventtitle);
        txtattendancecount = findViewById(R.id.txtattendancecount);

        txtstudentattendancecount = findViewById(R.id.txtstudentattendancecount);
        txtvolunteerattendancecount = findViewById(R.id.txtvolunteerattendancecount);

        txtnostudentattendance = findViewById(R.id.txtnostudentattendance);
        txtnovolunteerattendance = findViewById(R.id.txtnovolunteerattendance);

        layoutstudentattendance = findViewById(R.id.layoutstudentattendance);
        layoutvolunteerattendance = findViewById(R.id.layoutvolunteerattendance);

        db = FirebaseFirestore.getInstance();

        // Get event details
        eventId = getIntent().getStringExtra("eventId");
        eventTitle = getIntent().getStringExtra("eventTitle");

        txtattendanceeventtitle.setText(eventTitle);
        //back btn
        txtbackattendance.setOnClickListener(v -> finish());

        // Check event ID
        if (eventId == null || eventId.isEmpty()) {
            Toast.makeText(this, "Event ID not found!", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        // Load both attendance records
        loadStudentAttendance();
        loadVolunteerAttendance();
    }

    // Load student attendance
    private void loadStudentAttendance() {
        db.collection("EventAttendance")
                .whereEqualTo("eventId", eventId)
                .get()
                .addOnSuccessListener(result -> {

                    layoutstudentattendance.removeAllViews();
                    studentCount = result.size();
                    txtstudentattendancecount.setText("Students Present: " + studentCount);
                    updateTotalCount();
                    if (studentCount == 0) {
                        txtnostudentattendance.setVisibility(View.VISIBLE);
                    }
                    else {
                        txtnostudentattendance.setVisibility(View.GONE);
                    }
                    for (DocumentSnapshot document : result.getDocuments()) {

                        String userId = document.getString("userId");
                        String status = document.getString("status");
                        Timestamp time = document.getTimestamp("checkInTime");
                        if (userId != null) {
                            loadStudentDetails(userId, status, time);
                        }
                    }
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Student attendance error: " + e.getMessage(), Toast.LENGTH_LONG).show()
                );
    }
    // Get student name and email
    private void loadStudentDetails(String userId, String status, Timestamp time) {

        db.collection("Users")
                .document(userId)
                .get()
                .addOnSuccessListener(document -> {
                    String name = "Student";
                    String email = "Email not available";

                    if (document.exists()) {
                        if (document.getString("name") != null) {
                            name = document.getString("name");
                        }

                        if (document.getString("email") != null) {
                            email = document.getString("email");
                        }
                    }
                    addAttendanceCard(
                            layoutstudentattendance,
                            name,
                            email,
                            status,
                            time,
                            "STUDENT"
                    );
                });
    }

    // Load volunteer attendance
    private void loadVolunteerAttendance() {
        db.collection("VolunteerEventAttendance")
                .whereEqualTo("eventId", eventId)
                .get()
                .addOnSuccessListener(result -> {
                    layoutvolunteerattendance.removeAllViews();
                    volunteerCount = result.size();
                    txtvolunteerattendancecount.setText("Volunteers Present: " + volunteerCount);
                    updateTotalCount();

                    if (volunteerCount == 0) {
                        txtnovolunteerattendance.setVisibility(View.VISIBLE);
                    }
                    else {
                        txtnovolunteerattendance.setVisibility(View.GONE);
                    }

                    for (DocumentSnapshot document : result.getDocuments()) {

                        String email = document.getString("volunteerEmail");
                        String status = document.getString("status");
                        Timestamp time = document.getTimestamp("checkInTime");

                        if (email != null) {
                            loadVolunteerDetails(email, status, time);
                        }
                    }
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Volunteer attendance error: " + e.getMessage(), Toast.LENGTH_LONG).show()
                );
    }

    // Get volunteer name
    private void loadVolunteerDetails(String email, String status, Timestamp time) {

        db.collection("Volunteers")
                .whereEqualTo("email", email)
                .limit(1)
                .get()
                .addOnSuccessListener(result -> {
                    String name = "Volunteer";
                    if (!result.isEmpty()) {

                        name = result.getDocuments()
                                .get(0)
                                .getString("name");

                        if (name == null) {
                            name = "Volunteer";
                        }
                    }
                    addAttendanceCard(
                            layoutvolunteerattendance,
                            name,
                            email,
                            status,
                            time,
                            "VOLUNTEER"
                    );
                });
    }

    // Display attendance details in a card
    //it will pass values to the methods
    private void addAttendanceCard(
            LinearLayout layout,
            String name,
            String email,
            String status,
            Timestamp time,
            String role) {

        //card will be created
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(20, 20, 20, 20);

        //card bg
        android.graphics.drawable.GradientDrawable background =
                new android.graphics.drawable.GradientDrawable();

        background.setColor(0xFFFFFFFF);
        background.setCornerRadius(12);
        background.setStroke(1, 0xFFE5D9F0);

        card.setBackground(background);

        TextView nameText = new TextView(this);
        nameText.setText(role + "\n" + name);
        nameText.setTextColor(0xFF333333);
        nameText.setTextSize(17);
        nameText.setTypeface(null, android.graphics.Typeface.BOLD);

        TextView emailText = new TextView(this);
        emailText.setText(email);
        emailText.setTextColor(0xFF666666);
        emailText.setTextSize(14);

        TextView statusText = new TextView(this);
        statusText.setText("Status: " + status);
        statusText.setTextColor(0xFF2E7D32);
        statusText.setTextSize(14);

        TextView timeText = new TextView(this);
        timeText.setText("Check-in: " + formatTime(time)); //it will convert timestamp to real time to display
        timeText.setTextColor(0xFF666666);
        timeText.setTextSize(13);

        card.addView(nameText);
        card.addView(emailText);
        card.addView(statusText);
        card.addView(timeText);

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        params.setMargins(0, 0, 0, 12);

        card.setLayoutParams(params);

        layout.addView(card);
    }

    // Calculate total student and volunteer attendance
    private void updateTotalCount() {

        int total = studentCount + volunteerCount;

        txtattendancecount.setText("Total Present: " + total);
    }

    // Convert timestamp into readable date and time
    private String formatTime(Timestamp timestamp) {

        if (timestamp == null) {
            return "Time not available";
        }

        Date date = timestamp.toDate();

        SimpleDateFormat sdf = new SimpleDateFormat(
                "dd MMM yyyy, hh:mm a",
                Locale.getDefault()
        );
        return sdf.format(date);
    }
}
