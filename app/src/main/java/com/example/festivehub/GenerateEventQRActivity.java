package com.example.festivehub;

import android.graphics.Bitmap;
import android.os.Bundle;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.MultiFormatWriter;
import com.google.zxing.common.BitMatrix;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class GenerateEventQRActivity extends AppCompatActivity {
    TextView txtEventTitle, txtEventDate, txtQRStatus;
    ImageView imgEventQR;
    FirebaseFirestore db;
    String eventId, eventTitle, eventDate, qrToken;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_generate_event_qr);

        txtEventTitle = findViewById(R.id.txtEventTitle);
        txtEventDate = findViewById(R.id.txtEventDate);
        txtQRStatus = findViewById(R.id.txtQRStatus);
        imgEventQR = findViewById(R.id.imgEventQR);

        db = FirebaseFirestore.getInstance();

        eventId = getIntent().getStringExtra("eventId");
        eventTitle = getIntent().getStringExtra("eventTitle");
        eventDate = getIntent().getStringExtra("eventDate");
        if (eventId == null || eventId.isEmpty()) {
            Toast.makeText(this, "Event information missing!",
                    Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        txtEventTitle.setText(eventTitle);
        txtEventDate.setText("Date: " + eventDate);
        generateAndSaveQR();
    }

    private void generateAndSaveQR() {
        // Generate a unique token
        qrToken = UUID.randomUUID().toString();

        // QR content contains event ID and unique token
        String qrContent = "FESTIVEHUB|" + eventId + "|" + qrToken;

        try {
            // Generate QR Bitmap
            Map<EncodeHintType, Object> hints = new HashMap<>();
            hints.put(EncodeHintType.MARGIN, 1);

            BitMatrix bitMatrix = new MultiFormatWriter().encode(
                    qrContent,
                    BarcodeFormat.QR_CODE,
                    600,
                    600,
                    hints
            );

            Bitmap bitmap = Bitmap.createBitmap(600, 600, Bitmap.Config.RGB_565);
            for (int x = 0; x < 600; x++) {
                for (int y = 0; y < 600; y++) {
                    bitmap.setPixel(
                            x,
                            y,
                            bitMatrix.get(x, y) ? 0xFF000000 : 0xFFFFFFFF
                    );
                }
            }
            imgEventQR.setImageBitmap(bitmap);
            txtQRStatus.setText("Saving QR code...");
            saveQRToFirebase();
        }
        catch (Exception e) {
            Toast.makeText(this, "QR generation failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }
    private void saveQRToFirebase() {
        Map<String, Object> qrData = new HashMap<>();

        qrData.put("eventId", eventId);
        qrData.put("eventTitle", eventTitle);
        qrData.put("qrToken", qrToken);
        qrData.put("active", true);
        qrData.put("createdAt", FieldValue.serverTimestamp());

        db.collection("EventQR")
                .document(eventId)
                .set(qrData)
                .addOnSuccessListener(unused -> {
                    txtQRStatus.setText("QR code generated successfully!");
                    Toast.makeText(this, "Event QR saved successfully!", Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> {
                    txtQRStatus.setText("Failed to save QR code.");
                    Toast.makeText(this, "Firebase error: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }
}
