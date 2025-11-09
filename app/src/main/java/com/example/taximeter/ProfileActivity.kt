package com.example.taximeter

import android.content.Context
import android.graphics.Bitmap
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.taximeter.databinding.ActivityProfileBinding
import com.google.zxing.BarcodeFormat
import com.google.zxing.MultiFormatWriter
import com.google.zxing.common.BitMatrix
import com.journeyapps.barcodescanner.BarcodeEncoder

class ProfileActivity : AppCompatActivity() {

    private lateinit var binding: ActivityProfileBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.toolbar.setNavigationOnClickListener {
            finish()
        }

        loadProfileData()
    }

    private fun loadProfileData() {
        // Charger les données depuis les SharedPreferences
        val prefs = getSharedPreferences(Constants.PREFS_ACCOUNT, Context.MODE_PRIVATE)

        val driverName = prefs.getString(Constants.KEY_FULL_NAME, "Nom du chauffeur")
        val driverEmail = prefs.getString(Constants.KEY_EMAIL, "email@example.com")
        val driverAge = prefs.getInt(Constants.KEY_AGE, 0)
        val driverLicense = prefs.getString(Constants.KEY_LICENSE, "Type de permis")
        val driverPhone = prefs.getString(Constants.KEY_PHONE, "+212 000 000 000")

        // Afficher les infos
        binding.tvDriverName.text = driverName
        binding.tvDriverEmail.text = driverEmail
        binding.tvDriverAge.text = "Âge: ${if (driverAge > 0) "$driverAge ans" else "N/A"}"
        binding.tvDriverLicense.text = "Permis: $driverLicense"
        binding.tvDriverPhone.text = "Téléphone: $driverPhone"

        // Créer les données pour le QR Code (format vCard)
        val qrCodeData = """
            BEGIN:VCARD
            VERSION:3.0
            FN:$driverName
            TEL:$driverPhone
            EMAIL:$driverEmail
            NOTE:Permis $driverLicense
            END:VCARD
        """.trimIndent()

        generateAndSetQRCode(qrCodeData)
    }

    private fun generateAndSetQRCode(data: String) {
        try {
            val multiFormatWriter = MultiFormatWriter()
            val bitMatrix: BitMatrix = multiFormatWriter.encode(data, BarcodeFormat.QR_CODE, 600, 600)
            val barcodeEncoder = BarcodeEncoder()
            val bitmap: Bitmap = barcodeEncoder.createBitmap(bitMatrix)
            binding.ivQRCode.setImageBitmap(bitmap)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}