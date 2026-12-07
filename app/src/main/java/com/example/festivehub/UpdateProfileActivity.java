package com.example.festivehub;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.AppCompatButton;

import com.bumptech.glide.Glide;
import com.cloudinary.android.MediaManager;
import com.cloudinary.android.callback.ErrorInfo;
import com.cloudinary.android.callback.UploadCallback;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class UpdateProfileActivity extends AppCompatActivity {

    TextView txtbackupdateprofile, txtupdateemail;
    EditText edtupdatename, edtupdatemobile;
    ImageView imgprofilepicture;
    AppCompatButton btnchooseprofilepicture, btnsaveprofile;
    FirebaseAuth auth;
    FirebaseFirestore db;
    Uri imageUri;
    String userId, mobileField = "mobile";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_update_profile);

        txtbackupdateprofile = findViewById(R.id.txtbackupdateprofile);
        txtupdateemail = findViewById(R.id.txtupdateemail);
        edtupdatename = findViewById(R.id.edtupdatename);
        edtupdatemobile = findViewById(R.id.edtupdatemobile);
        imgprofilepicture = findViewById(R.id.imgprofilepicture);
        btnchooseprofilepicture = findViewById(R.id.btnchooseprofilepicture);
        btnsaveprofile = findViewById(R.id.btnsaveprofile);

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        FirebaseUser user = auth.getCurrentUser();

        if (user == null) {
            Toast.makeText(this, "Please login first", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        userId = user.getUid();
        loadProfile();

        //back btn
        txtbackupdateprofile.setOnClickListener(v -> finish());
       //choose select
        btnchooseprofilepicture.setOnClickListener(v -> openGallery());
        btnsaveprofile.setOnClickListener(v -> updateProfile());
    }

    // Open phone gallery
    private void openGallery() {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("image/*");
        startActivityForResult(intent, 100);
    }

    // Get selected image
    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == 100 && resultCode == RESULT_OK && data != null) {
            imageUri = data.getData();
            imgprofilepicture.setImageURI(imageUri);
        }
    }

    // Load existing profile details
    private void loadProfile() {

        db.collection("Users").document(userId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {

                    if (documentSnapshot.exists()) {
                        edtupdatename.setText(documentSnapshot.getString("name"));
                        txtupdateemail.setText(documentSnapshot.getString("email"));

                        if (documentSnapshot.contains("mobile")) {
                            mobileField = "mobile";
                            edtupdatemobile.setText(documentSnapshot.getString("mobile"));
                        }
                        else {
                            mobileField = "phone";
                            edtupdatemobile.setText(documentSnapshot.getString("phone"));
                        }

                        String imageUrl = documentSnapshot.getString("profileImageUrl");

                        if (imageUrl != null && !imageUrl.isEmpty()) {
                            Glide.with(this)
                                    .load(imageUrl)
                                    .placeholder(android.R.drawable.ic_menu_camera)
                                    .into(imgprofilepicture);
                        }
                    }
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Failed to load profile", Toast.LENGTH_SHORT).show()
                );
    }

    // Save profile details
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
        btnsaveprofile.setEnabled(false);
        btnsaveprofile.setText("Please wait...");

        // Upload image only if a new image was selected
        if (imageUri != null) {
            uploadProfilePicture(name, mobile);
        }
        else {
            saveProfileDetails(name, mobile, null);
        }
    }

    // Upload selected image to Cloudinary
    private void uploadProfilePicture(String name, String mobile) {

        MediaManager.get().upload(imageUri)
                .unsigned("festivehub_events")
                .option("folder", "festivehub/profile_pictures")
                .callback(new UploadCallback() {

                    @Override
                    public void onStart(String requestId) {
                    }

                    @Override
                    public void onProgress(String requestId, long bytes, long totalBytes) {
                    }

                    @Override
                    public void onSuccess(String requestId, Map resultData) {

                        String imageUrl = resultData.get("secure_url").toString();
                        saveProfileDetails(name, mobile, imageUrl);
                    }

                    @Override
                    public void onError(String requestId, ErrorInfo error) {
                        runOnUiThread(() -> {
                            btnsaveprofile.setEnabled(true);
                            btnsaveprofile.setText("Save Changes");

                            Toast.makeText(UpdateProfileActivity.this, "Image upload failed: " + error.getDescription(),
                                    Toast.LENGTH_LONG).show();
                        });
                    }
                    @Override
                    public void onReschedule(String requestId,
                                             ErrorInfo error) {
                        runOnUiThread(() -> {
                            btnsaveprofile.setEnabled(true);
                            btnsaveprofile.setText("Save Changes");

                            Toast.makeText(UpdateProfileActivity.this, "Image upload rescheduled", Toast.LENGTH_SHORT).show();
                        });
                    }

                })
                .dispatch();
    }

    // Save name, mobile and image URL in Firestore
    private void saveProfileDetails(String name, String mobile, String imageUrl) {
        Map<String, Object> updates = new HashMap<>();

        updates.put("name", name);
        updates.put(mobileField, mobile);

        if (imageUrl != null) {
            updates.put("profileImageUrl", imageUrl);
        }

        db.collection("Users").document(userId)
                .update(updates)
                .addOnSuccessListener(unused -> {
                    Toast.makeText(this, "Profile updated successfully", Toast.LENGTH_SHORT).show();
                    btnsaveprofile.setEnabled(true);
                    btnsaveprofile.setText("Save Changes");

                    finish();
                })
                .addOnFailureListener(e -> {
                    btnsaveprofile.setEnabled(true);
                    btnsaveprofile.setText("Save Changes");

                    Toast.makeText(this, "Profile update failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }
}
