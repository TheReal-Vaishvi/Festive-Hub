package com.example.festivehub;

import android.os.Bundle;
import android.util.Base64;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.AppCompatButton;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.WriteBatch;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

public class AssignVolunteerActivity extends AppCompatActivity {
    Spinner spinnerassignevent, spinnervolunteer;
    AppCompatButton btnassignvolunteer;
    TextView txtbackassign;
    FirebaseFirestore db;
    ArrayList<String> eventNames = new ArrayList<>();
    ArrayList<String> eventIds = new ArrayList<>();
    ArrayList<String> volunteerNames = new ArrayList<>();
    ArrayList<String> volunteerEmails = new ArrayList<>();
    ArrayList<String> volunteerIds = new ArrayList<>();
    ArrayList<String> volunteerUids = new ArrayList<>();
    String selectedEventId,selectedVolunteerEmail,selectedVolunteerName,selectedVolunteerUid,selectedEventTitle,selectedEventDate,
            selectedEventTime,selectedEventLocation;
    boolean eventsLoaded = false, volunteersLoaded = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_assign_volunteer);

        db = FirebaseFirestore.getInstance();

        spinnerassignevent = findViewById(R.id.spinnerassignevent);
        spinnervolunteer = findViewById(R.id.spinnervolunteer);
        btnassignvolunteer = findViewById(R.id.btnvolunteerassign);
        txtbackassign = findViewById(R.id.txtbackassign);

        txtbackassign.setOnClickListener(v -> finish());
        btnassignvolunteer.setEnabled(false);

        loadEvents();
        loadVolunteers();

        spinnerassignevent.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {
                    @Override
                    public void onItemSelected(
                            AdapterView<?> parent,
                            View view,
                            int position,
                            long id) {
                        if (position >= 0 && position < eventIds.size()) {
                            selectedEventId = eventIds.get(position);
                            selectedEventTitle = eventNames.get(position);
                        }
                    }
                    @Override
                    public void onNothingSelected(AdapterView<?> parent) {
                        selectedEventId = null;
                    }
                }
        );

        spinnervolunteer.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {
                    @Override
                    public void onItemSelected(
                            AdapterView<?> parent,
                            View view,
                            int position,
                            long id) {
                        if (position >= 0 && position < volunteerEmails.size()) {
                            selectedVolunteerEmail = volunteerEmails.get(position);
                            selectedVolunteerName = volunteerNames.get(position);
                            selectedVolunteerUid = volunteerUids.get(position);
                        }
                    }
                    @Override
                    public void onNothingSelected(AdapterView<?> parent) {
                        selectedVolunteerEmail = null;
                        selectedVolunteerUid = null;
                    }
                }
        );
        btnassignvolunteer.setOnClickListener(v -> assignVolunteer());
    }
    private void loadEvents() {
        db.collection("Events")
                .get()
                .addOnSuccessListener(querySnapshot -> {

                    eventNames.clear();
                    eventIds.clear();

                    for (DocumentSnapshot document : querySnapshot.getDocuments()) {
                        String title = document.getString("title");

                        if (title != null && !title.trim().isEmpty()) {
                            eventIds.add(document.getId());
                            eventNames.add(title);
                        }
                    }
                    if (eventNames.isEmpty()) {
                        Toast.makeText(this, "No events found.", Toast.LENGTH_SHORT).show();
                    }
                    ArrayAdapter<String> adapter = new ArrayAdapter<>(
                            this, R.layout.item_spinner_selected, eventNames);

                    adapter.setDropDownViewResource(
                            R.layout.item_spinner_dropdown);

                    spinnerassignevent.setAdapter(adapter);
                    if (!eventIds.isEmpty()) {
                        selectedEventId = eventIds.get(0);
                        selectedEventTitle = eventNames.get(0);
                    }
                    eventsLoaded = true;
                    updateAssignButton();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Unable to load events: " + e.getMessage(), Toast.LENGTH_LONG).show()
                );
    }
    private void loadVolunteers() {
        db.collection("Volunteers")
                .get()
                .addOnSuccessListener(querySnapshot -> {

                    volunteerNames.clear();
                    volunteerEmails.clear();
                    volunteerIds.clear();
                    volunteerUids.clear();
                    for (DocumentSnapshot document : querySnapshot.getDocuments()) {
                        String name = document.getString("name");
                        String email = document.getString("email");
                        String authUid = document.getString("authUid");
                      //check name and email
                        if (name != null && email != null && !email.trim().isEmpty()) {
                            volunteerIds.add(document.getId());
                            volunteerNames.add(name);
                            volunteerEmails.add(email.trim());
                            volunteerUids.add(authUid);
                        }
                    }
                    ArrayList<String> displayNames = new ArrayList<>();
                    for (int i = 0; i < volunteerNames.size(); i++) {
                        displayNames.add(volunteerNames.get(i) + " (" + volunteerEmails.get(i) + ")"
                        );
                    }
                    if (displayNames.isEmpty()) {
                        Toast.makeText(this, "No volunteers found.", Toast.LENGTH_SHORT).show();
                    }
                    ArrayAdapter<String> adapter = new ArrayAdapter<>(
                            this, R.layout.item_spinner_selected, eventNames);

                    adapter.setDropDownViewResource(
                            R.layout.item_spinner_dropdown);

                    spinnervolunteer.setAdapter(adapter);
                    if (!volunteerEmails.isEmpty()) {
                        selectedVolunteerEmail = volunteerEmails.get(0);
                        selectedVolunteerName = volunteerNames.get(0);
                        selectedVolunteerUid = volunteerUids.get(0);
                    }
                    volunteersLoaded = true;
                    updateAssignButton();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Unable to load volunteers: " + e.getMessage(), Toast.LENGTH_LONG).show()
                );
    }
    private void updateAssignButton() {
        btnassignvolunteer.setEnabled(
                eventsLoaded
                        && volunteersLoaded
                        && !eventIds.isEmpty()
                        && !volunteerEmails.isEmpty()
        );
    }

    private void assignVolunteer() {
        if (selectedEventId == null || selectedVolunteerEmail == null) {
            Toast.makeText(this, "Please select an event and volunteer.", Toast.LENGTH_SHORT).show();
            return;
        }
        if (selectedVolunteerUid == null || selectedVolunteerUid.trim().isEmpty()) {
            Toast.makeText(this, "This volunteer must log in once before assignment.", Toast.LENGTH_LONG).show();
            return;
        }
        btnassignvolunteer.setEnabled(false);

        // Read selected event details from Firestore.
        db.collection("Events")
                .document(selectedEventId)
                .get()
                .addOnSuccessListener(eventDocument -> {

                    if (!eventDocument.exists()) {
                        btnassignvolunteer.setEnabled(true);
                        Toast.makeText(this, "Selected event not found.", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    selectedEventTitle = eventDocument.getString("title");
                    selectedEventDate = eventDocument.getString("date");
                    selectedEventTime = eventDocument.getString("time");
                    selectedEventLocation = eventDocument.getString("location");
                    saveAssignment();
                })
                .addOnFailureListener(e -> {
                    btnassignvolunteer.setEnabled(true);
                    Toast.makeText(this, "Unable to get event details: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }
    private void saveAssignment() {
        String email = selectedVolunteerEmail.trim().toLowerCase();
        String encodedEmail = Base64.encodeToString(
                email.getBytes(StandardCharsets.UTF_8),
                Base64.URL_SAFE | Base64.NO_WRAP | Base64.NO_PADDING
        );
        // Old assignment document ID
        String assignmentId = selectedEventId + "_" + encodedEmail;

        // New UID-based assignment document ID
        String volunteerUidAssignmentId =
                selectedEventId + "_" + selectedVolunteerUid;

        // Old EventAssignments data
        Map<String, Object> assignment = new HashMap<>();

        assignment.put("eventId", selectedEventId);
        assignment.put("eventTitle", selectedEventTitle);
        assignment.put("eventDate", selectedEventDate != null ? selectedEventDate : "");
        assignment.put("eventTime", selectedEventTime != null ? selectedEventTime : "");
        assignment.put("eventLocation", selectedEventLocation != null ? selectedEventLocation : "");
        assignment.put("volunteerEmail", email);
        assignment.put("volunteerName", selectedVolunteerName);
        assignment.put("status", "Assigned");
        assignment.put("assignedAt", FieldValue.serverTimestamp());

        // New VolunteerEventAssignments data
        Map<String, Object> uidAssignment = new HashMap<>();

        uidAssignment.put("eventId", selectedEventId);
        uidAssignment.put("eventTitle", selectedEventTitle);
        uidAssignment.put("volunteerUid", selectedVolunteerUid);
        uidAssignment.put("volunteerEmail", email);
        uidAssignment.put("volunteerName", selectedVolunteerName);
        uidAssignment.put("assignedAt", FieldValue.serverTimestamp());

        com.google.firebase.firestore.DocumentReference existingRef =
                db.collection("EventAssignments").document(assignmentId);

        com.google.firebase.firestore.DocumentReference uidRef =
                db.collection("VolunteerEventAssignments").document(volunteerUidAssignmentId);

        // First check the old assignment
        existingRef.get().addOnSuccessListener(existingDocument -> {

                    // Then check the UID-based assignment
                    uidRef.get().addOnSuccessListener(uidDocument -> {

                                if (existingDocument.exists() && uidDocument.exists()) {
                                    btnassignvolunteer.setEnabled(true);
                                    Toast.makeText(this, "This volunteer is already assigned to this event.", Toast.LENGTH_LONG).show();
                                    return;
                                }
                                // Create only the missing document(s)
                                WriteBatch batch = db.batch();
                                if (!existingDocument.exists()) {
                                    batch.set(existingRef, assignment);
                                }
                                if (!uidDocument.exists()) {
                                    batch.set(uidRef, uidAssignment);
                                }
                                batch.commit()
                                        .addOnSuccessListener(unused -> {
                                            btnassignvolunteer.setEnabled(true);
                                            if (existingDocument.exists()) {
                                                Toast.makeText(this, "Existing assignment linked successfully for QR attendance!",
                                                        Toast.LENGTH_LONG).show();
                                            }
                                            else {
                                                Toast.makeText(this, "Volunteer assigned successfully!", Toast.LENGTH_SHORT).show();
                                            }
                                        })
                                        .addOnFailureListener(e -> {
                                            btnassignvolunteer.setEnabled(true);
                                            Toast.makeText(this, "Assignment failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                                        });

                            })
                            .addOnFailureListener(e -> {
                                btnassignvolunteer.setEnabled(true);
                                Toast.makeText(this, "Unable to check UID assignment: " + e.getMessage(), Toast.LENGTH_LONG).show();
                            });

                })
                .addOnFailureListener(e -> {
                    btnassignvolunteer.setEnabled(true);
                    Toast.makeText(this, "Unable to check assignment: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }
}
