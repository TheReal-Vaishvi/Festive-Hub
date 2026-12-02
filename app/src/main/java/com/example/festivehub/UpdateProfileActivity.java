package com.example.festivehub;

import android.os.Bundle;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.AppCompatButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class UpdateProfileActivity extends AppCompatActivity {

    TextView txtbackupdateprofile, txtupdateemail;
    EditText edtupdatename, edtupdatemobile;
    AppCompatButton btnsaveprofile;
    FirebaseAuth auth;
    FirebaseFirestore db;
    String userId, mobileField = "mobile";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_update_profile);

        txtbackupdateprofile = findViewById(R.id.txtbackupdateprofile);
        txtupdateemail = findViewById(R.id.txtupdateemail);
        edtupdatename = findViewById(R.id.edtupdatename);
        edtupdatemobile = findViewById(R.id.edtupdatemobile);
        btnsaveprofile = findViewById(R.id.btnsaveprofile);

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        FirebaseUser user = auth.getCurrentUser();

        if (user == null)
        {
            Toast.makeText(this, "Please login first", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        userId = user.getUid();
        txtbackupdateprofile.setOnClickListener(v -> finish());
        loadProfile();
        btnsaveprofile.setOnClickListener(v -> updateProfile());
    }

    private void loadProfile() {
        DocumentReference documentReference =
                db.collection("Users").document(userId);
        documentReference.get().addOnSuccessListener(document -> {

            if (document.exists())
            {
                String name = document.getString("name");
                String email = document.getString("email");

                if (name != null)
                {
                    edtupdatename.setText(name);
                }
                if (email == null && auth.getCurrentUser() != null)
                {
                    email = auth.getCurrentUser().getEmail();
                }
                txtupdateemail.setText(email);

                if (document.contains("mobile"))
                {
                    mobileField = "mobile";
                    edtupdatemobile.setText(document.getString("mobile"));
                }
                else if (document.contains("phone"))
                {
                    mobileField = "phone";
                    edtupdatemobile.setText(document.getString("phone"));
                }

            }
            else
            {
                Toast.makeText(this, "Profile details not found", Toast.LENGTH_SHORT).show();
            }

        }).addOnFailureListener(e -> {
            Toast.makeText(this, "Failed to load profile: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        });
    }
    private void updateProfile() {
        String name = edtupdatename.getText().toString().trim();
        String mobile = edtupdatemobile.getText().toString().trim();

        if (name.isEmpty()) {
            edtupdatename.setError("Enter your name");
            return;
        }
        if (mobile.isEmpty()) {
            edtupdatemobile.setError("Enter mobile number");
            return;
        }
        Map<String, Object> updateData = new HashMap<>();
        updateData.put("name", name);
        updateData.put(mobileField, mobile);

        db.collection("Users")
                .document(userId)
                .update(updateData)
                .addOnSuccessListener(unused -> {
                    Toast.makeText(this, "Profile updated successfully",Toast.LENGTH_SHORT).show();
                    finish();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Update failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }
}
