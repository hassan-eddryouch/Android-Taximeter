package com.example.taximeter

object Constants {

    // Fichier de préférences pour le compte
    const val PREFS_ACCOUNT = "account_prefs"
    const val KEY_EMAIL = "email"
    const val KEY_PASSWORD = "password"
    const val KEY_FULL_NAME = "full_name"
    const val KEY_PHONE = "phone"
    const val KEY_LICENSE = "license"
    const val KEY_AGE = "age" // Ajouté pour le profil

    // Fichier de préférences pour les paramètres
    const val PREFS_SETTINGS = "settings_prefs"
    const val KEY_BASE_FARE = "base_fare"
    const val KEY_FARE_KM = "fare_km"
    const val KEY_FARE_MIN = "fare_min"
    const val KEY_LANGUAGE = "language"

    // Valeurs par défaut des tarifs
    const val DEFAULT_BASE_FARE = 2.5f
    const val DEFAULT_FARE_KM = 1.5f
    const val DEFAULT_FARE_MIN = 0.5f
}