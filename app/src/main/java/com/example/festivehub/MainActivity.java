package com.example.festivehub;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import android.app.AlertDialog;
import android.text.InputType;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

public class MainActivity extends AppCompatActivity {

    EditText edtemail, edtpassword;
    Button btnlogin;
    TextView txtsignup, txtforgotpassword;
    FirebaseAuth auth;
    FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        edtemail = findViewById(R.id.edtemail);
        edtpassword = findViewById(R.id.edtpassword);
        btnlogin = findViewById(R.id.btnlogin);
        txtsignup = findViewById(R.id.txtsignup);
        txtforgotpassword = findViewById(R.id.txtforgotPassword);

        // Login
        btnlogin.setOnClickListener(view -> loginUser());

        // Sign Up
        txtsignup.setOnClickListener(view -> {
            Intent intent = new Intent(MainActivity.this, RegistrationActivity.class);
            startActivity(intent);
        });

        //forgot pw
        txtforgotpassword.setOnClickListener(view -> forgotPassword());
    }

    //check email and password role based
    private void loginUser() {
        String email = edtemail.getText().toString().trim();
        String password = edtpassword.getText().toString().trim();

        if (email.isEmpty()){
            edtemail.setError("Please Enter your email");
            return;
        }
        if (password.isEmpty()){
            edtpassword.setError("Please Enter your password");
            return;
        }
        btnlogin.setEnabled(false);

        auth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        String uid = auth.getCurrentUser().getUid();
                        checkAdmin(uid);
                    }
                    else {
                        btnlogin.setEnabled(true);
                        Toast.makeText(MainActivity.this, "Invalid email or password", Toast.LENGTH_SHORT).show();
                        }
                });
    }
    //first role : Admin
    private void checkAdmin(String uid) {
     db.collection("Admins").document(uid).get()
             .addOnSuccessListener(documentSnapshot -> {
                 if (documentSnapshot.exists() && "admin".equals(documentSnapshot.getString("role"))){
                     Toast.makeText(this, "Admin Login Successfully!", Toast.LENGTH_SHORT).show();
                 Intent intent = new Intent(MainActivity.this,AdminDashboardActivity.class);
                 startActivity(intent);
                 finish();
             }
             else{
                 checkVolunteer(auth.getCurrentUser().getEmail(),uid);
        }
    }).addOnFailureListener(e -> {
        auth.signOut();
        btnlogin.setEnabled(true);

        Toast.makeText(this, "Unable to check admin account: " + e.getMessage(), Toast.LENGTH_LONG).show();
    });
}

//second role : Volunteer
    private void checkVolunteer(String email, String uid) {
    db.collection("Volunteers")
            .whereEqualTo("email",email)
            .limit(1)
            .get()
            .addOnSuccessListener(querySnapshot -> {
                if (!querySnapshot.isEmpty())
                {
                    DocumentSnapshot volunteerDoc = querySnapshot.getDocuments().get(0);
                    String exisingUid = volunteerDoc.getString("authUid");

                    if (exisingUid != null && !exisingUid.equals(uid)){
                        auth.signOut();
                        btnlogin.setEnabled(true);

                        Toast.makeText(this, "This Account is linked to another login", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    volunteerDoc.getReference().update("authUid",uid)
                            .addOnSuccessListener(unused -> {
                                Toast.makeText(this, "Welcome Volunteer!!", Toast.LENGTH_SHORT).show();
                                Intent intent = new Intent(MainActivity.this,HomeActivity.class);
                                startActivity(intent);
                                finish();
                            })
                            .addOnFailureListener(e -> {
                                auth.signOut();
                                btnlogin.setEnabled(true);

                                Toast.makeText(this, "unable to find volunteer account" + e.getMessage() ,Toast.LENGTH_SHORT).show();
                            });
                }
                else {
                    checkStudent(uid);
                }
            }).addOnFailureListener(e -> {

            auth.signOut();
            btnlogin.setEnabled(true);

            Toast.makeText(this, "Unable to verify volunteer: " + e.getMessage(), Toast.LENGTH_LONG).show();
        });
    }

    //role 3 : Student
    private void checkStudent(String uid) {
        db.collection("Users").document(uid).get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()){
                        Toast.makeText(this, "Student Login Successful", Toast.LENGTH_SHORT).show();
                        Intent intent = new Intent(MainActivity.this,HomeActivity.class);
                        startActivity(intent);
                        finish();
                    }
                    else {
                        auth.signOut();
                        btnlogin.setEnabled(true);

                        Toast.makeText(this, "You are not registered", Toast.LENGTH_SHORT).show();
                    }
                })
                .addOnFailureListener(e -> {
                    auth.signOut();
                    btnlogin.setEnabled(true);

                    Toast.makeText(this, "Unable to find student account" + e.getMessage() , Toast.LENGTH_SHORT).show();
                });
        }

        //Forgot Pw
        private void forgotPassword() {

            // Load the forgot password XML
            View dialogView = getLayoutInflater().inflate(R.layout.dialog_forgot_password, null);

            EditText resetEmail = dialogView.findViewById(R.id.edtforgotemail);
            Button btnReset = dialogView.findViewById(R.id.btnresetlink);
            TextView btnCancel = dialogView.findViewById(R.id.btncancel);

            // Show the email already entered on the login screen
            resetEmail.setText(edtemail.getText().toString().trim());

            // Create the dialog
            AlertDialog dialog = new AlertDialog.Builder(this)
                    .setView(dialogView)
                    .create();

            dialog.show();

            // Send password reset email
            btnReset.setOnClickListener(v -> {
                String email = resetEmail.getText().toString().trim();
                if (email.isEmpty()) {
                    resetEmail.setError("Please enter your email");
                    return;
                }
                btnReset.setEnabled(false);

                auth.sendPasswordResetEmail(email)
                        .addOnCompleteListener(task -> {

                            btnReset.setEnabled(true);

                            if (task.isSuccessful()) {
                                Toast.makeText(MainActivity.this, "Password reset email sent!", Toast.LENGTH_LONG).show();
                                dialog.dismiss();

                            }
                            else {
                                Toast.makeText(MainActivity.this, "Failed: " + task.getException().getMessage(), Toast.LENGTH_LONG).show();
                            }
                        });
            });
            // Close the dialog
            btnCancel.setOnClickListener(v -> dialog.dismiss());
        }
}

