package com.example.taximeter

import android.content.Context
import com.example.taximeter.R
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.taximeter.databinding.ActivitySettingsBinding
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
class SettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySettingsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        loadSettings() // Charger les paramètres actuels

        binding.toolbar.setNavigationOnClickListener {
            finish() // Retourne à l'activité principale
        }

        binding.btnSaveSettings.setOnClickListener {
            saveSettings()
        }
    }

    private fun loadSettings() {
        val prefs = getSharedPreferences(Constants.PREFS_SETTINGS, Context.MODE_PRIVATE)

        // Charger les tarifs
        val baseFare = prefs.getFloat(Constants.KEY_BASE_FARE, Constants.DEFAULT_BASE_FARE)
        val farePerKm = prefs.getFloat(Constants.KEY_FARE_KM, Constants.DEFAULT_FARE_KM)
        val farePerMin = prefs.getFloat(Constants.KEY_FARE_MIN, Constants.DEFAULT_FARE_MIN)

        binding.etBaseFare.setText(baseFare.toString())
        binding.etFarePerKm.setText(farePerKm.toString())
        binding.etFarePerMinute.setText(farePerMin.toString())

        // Charger la langue (juste l'état du bouton radio)
        val language = prefs.getString(Constants.KEY_LANGUAGE, "fr")
        when (language) {
            "ar" -> binding.rbArabic.isChecked = true
            "en" -> binding.rbEnglish.isChecked = true
            "fr" -> binding.rbFrench.isChecked = true
        }

        // TODO: Charger les autres switchs (notifications, carte)
    }

    private fun saveSettings() {
        val prefs = getSharedPreferences(Constants.PREFS_SETTINGS, Context.MODE_PRIVATE)
        val editor = prefs.edit()

        // Sauvegarder les tarifs
        val baseFare = binding.etBaseFare.text.toString().toFloatOrNull() ?: Constants.DEFAULT_BASE_FARE
        val farePerKm = binding.etFarePerKm.text.toString().toFloatOrNull() ?: Constants.DEFAULT_FARE_KM
        val farePerMin = binding.etFarePerMinute.text.toString().toFloatOrNull() ?: Constants.DEFAULT_FARE_MIN

        editor.putFloat(Constants.KEY_BASE_FARE, baseFare)
        editor.putFloat(Constants.KEY_FARE_KM, farePerKm)
        editor.putFloat(Constants.KEY_FARE_MIN, farePerMin)

        // Sauvegarder la langue
        val selectedLangId = binding.rgLanguage.checkedRadioButtonId
        val language = when (selectedLangId) {
            R.id.rbArabic -> "ar"
            R.id.rbEnglish -> "en"
            R.id.rbFrench -> "fr"
            else -> "fr"
        }
        editor.putString(Constants.KEY_LANGUAGE, language)
        // Note : Changer la langue de l'application en temps réel est complexe.
        // Cela enregistre seulement la préférence.

        editor.apply()

        val appLocale = LocaleListCompat.forLanguageTags(language)
        AppCompatDelegate.setApplicationLocales(appLocale)
        // ================================================

        // Votre Toast va maintenant s'afficher dans la nouvelle langue !
        Toast.makeText(this, getString(R.string.save_settings) + " !", Toast.LENGTH_SHORT).show()

        // Note : L'activité va se recréer
        finish()
    }
}