package com.example.festivehub;

import android.graphics.Bitmap;
import android.graphics.Color;
import android.os.Bundle;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.AppCompatButton;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.MultiFormatWriter;

public class ShowPersonalQR extends AppCompatActivity {

    TextView txtpersonalqreventtitle, txtpersonalqrinfo;
    ImageView imgpersonalqr;
    AppCompatButton btnbackpersonalqr;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_show_personal_qr);

        txtpersonalqreventtitle = findViewById(R.id.txtpersonalqreventtitle);
        txtpersonalqrinfo = findViewById(R.id.txtpersonalqrinfo);
        imgpersonalqr = findViewById(R.id.imgpersonalqr);
        btnbackpersonalqr = findViewById(R.id.btnbackpersonalqr);

        btnbackpersonalqr.setOnClickListener(view -> finish());

        // Get registration details from the adapter
        String userId = getIntent().getStringExtra("userId");
        String eventId = getIntent().getStringExtra("eventId");
        String eventTitle = getIntent().getStringExtra("eventTitle");
        String qrToken = getIntent().getStringExtra("qrToken");

        if (userId == null || eventId == null ||
                qrToken == null || qrToken.isEmpty()) {

            Toast.makeText(this, "QR details not found",
                    Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        txtpersonalqreventtitle.setText(eventTitle);

        // Create personal QR information
        String qrText = "FESTIVEHUB_USER|" +
                userId + "|" +
                eventId + "|" +
                qrToken;

        generateQRCode(qrText);
    }

    // Generate QR code image
    private void generateQRCode(String qrText) {
        try {
            MultiFormatWriter writer = new MultiFormatWriter();
            BitMatrix bitMatrix = writer.encode(
                    qrText,
                    BarcodeFormat.QR_CODE,
                    800,
                    800
            );
            Bitmap bitmap = Bitmap.createBitmap(
                    800,
                    800,
                    Bitmap.Config.RGB_565
            );
            for (int x = 0; x < 800; x++) {
                for (int y = 0; y < 800; y++) {
                    if (bitMatrix.get(x, y)) {
                        bitmap.setPixel(x, y, Color.BLACK);
                    }
                    else {
                        bitmap.setPixel(x, y, Color.WHITE);
                    }
                }
            }
            imgpersonalqr.setImageBitmap(bitmap);
        }
        catch (WriterException e) {
            Toast.makeText(this, "Unable to generate QR code", Toast.LENGTH_LONG).show();
        }
    }
}