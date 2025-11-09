package com.example.taximeter

import android.content.Context
import android.os.Bundle
import android.widget.RadioButton
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.taximeter.databinding.ActivityRegisterBinding

class RegisterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.ivBack.setOnClickListener {
            finish() // Retourne à l'activité précédente
        }

        binding.btnRegister.setOnClickListener {
            if (validateInput()) {
                registerUser()
            }
        }
    }

    private fun validateInput(): Boolean {
        if (binding.etFullName.text.toString().isEmpty()) {
            binding.tilFullName.error = "Le nom ne peut pas être vide"
            return false
        }
        if (binding.etEmail.text.toString().isEmpty()) {
            binding.tilEmail.error = "L'email ne peut pas être vide"
            return false
        }
        if (binding.etPassword.text.toString().isEmpty()) {
            binding.tilPassword.error = "Le mot de passe ne peut pas être vide"
            return false
        }
        if (binding.rgLicenseType.checkedRadioButtonId == -1) {
            Toast.makeText(this, "Veuillez sélectionner un type de permis", Toast.LENGTH_SHORT).show()
            return false
        }
        // Réinitialiser les erreurs
        binding.tilFullName.error = null
        binding.tilEmail.error = null
        binding.tilPassword.error = null
        return true
    }

    private fun registerUser() {
        // Obtenir les SharedPreferences en mode privé
        val prefs = getSharedPreferences(Constants.PREFS_ACCOUNT, Context.MODE_PRIVATE)
        val editor = prefs.edit()

        // Récupérer les données
        val fullName = binding.etFullName.text.toString()
        val email = binding.etEmail.text.toString()
        val password = binding.etPassword.text.toString()
        val phone = binding.etPhone.text.toString()

        // Récupérer le texte du RadioButton sélectionné
        val selectedLicenseId = binding.rgLicenseType.checkedRadioButtonId
        val selectedRadioButton = findViewById<RadioButton>(selectedLicenseId)
        val licenseType = selectedRadioButton.text.toString()

        // Sauvegarder les données
        editor.putString(Constants.KEY_FULL_NAME, fullName)
        editor.putString(Constants.KEY_EMAIL, email)
        editor.putString(Constants.KEY_PASSWORD, password) // Note : stocker un mot de passe en clair est déconseillé en production !
        editor.putString(Constants.KEY_PHONE, phone)
        editor.putString(Constants.KEY_LICENSE, licenseType)
        editor.putInt(Constants.KEY_AGE, 30) // Âge par défaut, car il n'est pas dans le formulaire

        // Appliquer les changements
        editor.apply()

        Toast.makeText(this, "Compte créé avec succès !", Toast.LENGTH_SHORT).show()

        // Fermer l'activité d'inscription
        finish()
    }
}