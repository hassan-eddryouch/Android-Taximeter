package com.example.taximeter

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.taximeter.databinding.ActivityLoginBinding


import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences(Constants.PREFS_SETTINGS, Context.MODE_PRIVATE)
        // Utiliser "fr" comme langue par défaut si rien n'est trouvé
        val language = prefs.getString(Constants.KEY_LANGUAGE, "fr") ?: "fr"
        val appLocale = LocaleListCompat.forLanguageTags(language)
        AppCompatDelegate.setApplicationLocales(appLocale)

        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnLogin.setOnClickListener {
            binding.progressBar.visibility = View.VISIBLE
            binding.btnLogin.isEnabled = false

            // Simuler un délai réseau
            binding.root.postDelayed({
                performLogin()
                binding.progressBar.visibility = View.GONE
                binding.btnLogin.isEnabled = true
            }, 1000)
        }

        binding.tvRegister.setOnClickListener {
            val intent = Intent(this, RegisterActivity::class.java)
            startActivity(intent)
        }
    }

    private fun performLogin() {
        val inputEmail = binding.etEmail.text.toString()
        val inputPassword = binding.etPassword.text.toString()

        // Valider les champs
        if (inputEmail.isEmpty()) {
            binding.tilEmail.error = "L'email est requis"
            return
        } else {
            binding.tilEmail.error = null
        }

        if (inputPassword.isEmpty()) {
            binding.tilPassword.error = "Le mot de passe est requis"
            return
        } else {
            binding.tilPassword.error = null
        }

        // Lire les données de SharedPreferences
        val prefs = getSharedPreferences(Constants.PREFS_ACCOUNT, Context.MODE_PRIVATE)
        val savedEmail = prefs.getString(Constants.KEY_EMAIL, null)
        val savedPassword = prefs.getString(Constants.KEY_PASSWORD, null)

        // Vérifier la correspondance
        if (savedEmail == null) {
            binding.tilEmail.error = "Aucun compte trouvé. Veuillez vous inscrire."
            return
        }

        if (inputEmail == savedEmail && inputPassword == savedPassword) {
            // Succès
            Toast.makeText(this, "Connexion réussie !", Toast.LENGTH_SHORT).show()
            val intent = Intent(this, MainActivity::class.java)
            startActivity(intent)
            finish() // Empêche l'utilisateur de revenir à l'écran de connexion
        } else {
            // Échec
            binding.tilPassword.error = "Email ou mot de passe incorrect"
        }
    }
}