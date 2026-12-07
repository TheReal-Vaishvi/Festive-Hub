package com.example.festivehub;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AlertDialog;

import com.bumptech.glide.Glide;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

public class ProfileActivity extends AppCompatActivity {
    Button btnupdateprofile,btnpchangepassword, btnmyregisteredevents, btnlogout;
    TextView txtbackprofile;
    ImageView imgprofilemain;
    FirebaseFirestore db;
    FirebaseAuth auth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        auth = FirebaseAuth.getInstance();

        btnupdateprofile = findViewById(R.id.btnupdateprofile);
        btnpchangepassword = findViewById(R.id.btnpchangepassword);
        btnmyregisteredevents = findViewById(R.id.btnmyregisteredevents);
        btnlogout = findViewById(R.id.btnlogout);
        txtbackprofile = findViewById(R.id.txtbackprofile);

        //picture
        imgprofilemain = findViewById(R.id.imgprofilemain);
        db = FirebaseFirestore.getInstance();

        loadProfilePicture();
        
        txtbackprofile.setOnClickListener(v -> {
            finish();
        });

        btnupdateprofile.setOnClickListener(view -> {
            Intent intent = new Intent(ProfileActivity.this,UpdateProfileActivity.class);
            startActivity(intent);
        });

        btnpchangepassword.setOnClickListener(v -> {
            Intent intent = new Intent(ProfileActivity.this, ChangePasswordActivity.class);
            startActivity(intent);
        });

        btnmyregisteredevents.setOnClickListener(view -> {
            Intent intent = new Intent(ProfileActivity.this, RegisteredEventsActivity.class);
            startActivity(intent);
        });

        // Logout button
        btnlogout.setOnClickListener(v -> showLogoutDialog());
    }

    private void loadProfilePicture() {
        String userId = FirebaseAuth.getInstance()
                .getCurrentUser().getUid();

        db.collection("Users").document(userId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {

                    if (documentSnapshot.exists()) {
                        String imageUrl = documentSnapshot.getString("profileImageUrl");
                        if (imageUrl != null && !imageUrl.isEmpty()) {
                            Glide.with(this)
                                    .load(imageUrl)
                                    .placeholder(android.R.drawable.ic_menu_camera)
                                    .into(imgprofilemain);
                        }
                    }
                });
    }
    //refresh home page after uploading a picture
    @Override
    protected void onResume() {
        super.onResume();

        if (imgprofilemain != null) {
            loadProfilePicture();
        }
    }

    // Confirmation dialog before logout
    private void showLogoutDialog() {

        new AlertDialog.Builder(this)
                .setTitle("Logout")
                .setMessage("Are you sure you want to logout?")
                .setNegativeButton("Cancel", (dialog, which) -> {
                    dialog.dismiss();
                })
                .setPositiveButton("Logout", (dialog, which) -> {
                    // Sign out from Firebase
                    auth.signOut();
                    // Navigate to Login screen
                    Intent intent = new Intent(ProfileActivity.this, MainActivity.class);

                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                })
                .show();
    }
}
