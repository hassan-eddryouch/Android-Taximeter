package com.example.taximeter.service

import android.annotation.SuppressLint
import android.app.*
import android.content.Context
import android.content.Intent
import android.location.Location
import android.os.*
import android.util.Log
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.localbroadcastmanager.content.LocalBroadcastManager
import com.example.taximeter.Constants
import com.example.taximeter.MainActivity
import com.example.taximeter.R
import com.google.android.gms.location.*
import java.util.concurrent.TimeUnit

class LocationService : Service() {

    companion object {
        const val ACTION_START_OR_RESUME_SERVICE = "ACTION_START_OR_RESUME_SERVICE"
        const val ACTION_STOP_SERVICE = "ACTION_STOP_SERVICE"

        const val NOTIFICATION_CHANNEL_ID = "location_service_channel"
        const val NOTIFICATION_CHANNEL_NAME = "Location Service Channel"
        const val NOTIFICATION_ID = 1

        const val INTENT_ACTION_BROADCAST = "location_service_broadcast"
        const val EXTRA_TOTAL_DISTANCE = "totalDistance"
        const val EXTRA_TOTAL_TIME_IN_MILLIS = "totalTimeInMillis"
        const val EXTRA_CURRENT_FARE = "currentFare"
    }

    // Paramètres de tarification
    private var baseFare = Constants.DEFAULT_BASE_FARE.toDouble()
    private var farePerKm = Constants.DEFAULT_FARE_KM.toDouble()
    private var farePerMinute = Constants.DEFAULT_FARE_MIN.toDouble()

    private lateinit var fusedLocationProviderClient: FusedLocationProviderClient
    private lateinit var locationCallback: LocationCallback

    private var totalDistanceInMeters = 0.0
    private var startTimeInMillis: Long = 0
    private var lastLocation: Location? = null
    private var isServiceRunning = false

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var timerRunnable: Runnable

    override fun onCreate() {
        super.onCreate()
        loadFareSettings() // Charger les tarifs sauvegardés
        fusedLocationProviderClient = LocationServices.getFusedLocationProviderClient(this)

        locationCallback = object : LocationCallback() {
            override fun onLocationResult(locationResult: LocationResult) {
                super.onLocationResult(locationResult)
                val newLocation = locationResult.lastLocation ?: return

                if (isServiceRunning && lastLocation != null) {
                    val distance = lastLocation!!.distanceTo(newLocation)
                    totalDistanceInMeters += distance
                }
                lastLocation = newLocation
            }
        }
    }

    private fun loadFareSettings() {
        val prefs = getSharedPreferences(Constants.PREFS_SETTINGS, Context.MODE_PRIVATE)
        baseFare = prefs.getFloat(Constants.KEY_BASE_FARE, Constants.DEFAULT_BASE_FARE).toDouble()
        farePerKm = prefs.getFloat(Constants.KEY_FARE_KM, Constants.DEFAULT_FARE_KM).toDouble()
        farePerMinute = prefs.getFloat(Constants.KEY_FARE_MIN, Constants.DEFAULT_FARE_MIN).toDouble()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        intent?.let {
            when (it.action) {
                ACTION_START_OR_RESUME_SERVICE -> {
                    if (!isServiceRunning) {
                        // Recharger les tarifs au cas où ils ont changé
                        loadFareSettings()

                        startForegroundService()
                        startLocationUpdates()
                        startTimer()
                        isServiceRunning = true
                        Log.d("LocationService", "Service started")
                    }else{
                        Toast.makeText(this, "erreur localisation service", Toast.LENGTH_SHORT).show()
                    }
                }
                ACTION_STOP_SERVICE -> {
                    stopServiceAndTrip()
                    Log.d("LocationService", "Service stopped")
                }
                // CORRECTION: Ajout du 'else' pour être "exhaustif"
                else -> {
                }
            }
        }
        return START_STICKY
    }

    private fun stopServiceAndTrip() {
        isServiceRunning = false
        if (::fusedLocationProviderClient.isInitialized) {
            fusedLocationProviderClient.removeLocationUpdates(locationCallback)
        }
        if (::timerRunnable.isInitialized) {
            handler.removeCallbacks(timerRunnable)
        }

        // CORRECTION: Ajout de 'else 0' pour l'expression 'if'
        val totalTimeInMillis = if(startTimeInMillis > 0) System.currentTimeMillis() - startTimeInMillis else 0

        val finalFare = calculateFare(totalDistanceInMeters, totalTimeInMillis)

        // Envoyer un dernier broadcast avec les infos finales
        sendBroadcast(totalTimeInMillis, finalFare)

        // Arrêter le service de premier plan
        stopForeground(true)
        stopSelf()
    }

    private fun startTimer() {
        startTimeInMillis = System.currentTimeMillis()
        totalDistanceInMeters = 0.0 // Réinitialiser la distance au début
        lastLocation = null // Réinitialiser la dernière position

        timerRunnable = object : Runnable {
            override fun run() {
                if (!isServiceRunning) return

                val currentTimeInMillis = System.currentTimeMillis()
                val totalTimeInMillis = currentTimeInMillis - startTimeInMillis
                val currentFare = calculateFare(totalDistanceInMeters, totalTimeInMillis)

                sendBroadcast(totalTimeInMillis, currentFare)
                updateNotification(currentFare)

                // Répéter chaque seconde
                handler.postDelayed(this, 1000)
            }
        }
        handler.post(timerRunnable)
    }

    private fun calculateFare(distanceInMeters: Double, timeInMillis: Long): Double {
        val distanceInKm = distanceInMeters / 1000.0
        val timeInMinutes = timeInMillis / 1000.0 / 60.0

        val distanceFare = distanceInKm * farePerKm
        val timeFare = timeInMinutes * farePerMinute

        // Ne pas ajouter le tarif de base si la course n'a pas bougé
        if (distanceInMeters == 0.0 && timeInMillis < 1000) {
            return 0.0
        }

        return baseFare + distanceFare + timeFare
    }

    private fun sendBroadcast(totalTimeInMillis: Long, currentFare: Double) {
        val intent = Intent(INTENT_ACTION_BROADCAST)
        intent.putExtra(EXTRA_TOTAL_DISTANCE, totalDistanceInMeters)
        intent.putExtra(EXTRA_TOTAL_TIME_IN_MILLIS, totalTimeInMillis)
        intent.putExtra(EXTRA_CURRENT_FARE, currentFare)
        LocalBroadcastManager.getInstance(this).sendBroadcast(intent)
    }

    @SuppressLint("MissingPermission")
    private fun startLocationUpdates() {
        // Vérifier si la permission est accordée avant de démarrer
        if (checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            Log.e("LocationService", "Permission de localisation manquante.")
            stopServiceAndTrip() // Arrêter le service s'il n'y a pas de permission
            return
        }

        val locationRequest = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 5000)
            .setWaitForAccurateLocation(true)
            .setMinUpdateIntervalMillis(2000)
            .build()

        fusedLocationProviderClient.requestLocationUpdates(locationRequest, locationCallback, Looper.getMainLooper())
    }

    private fun startForegroundService() {
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        createNotificationChannel(notificationManager)

        val notification = createNotification(0.0)
        startForeground(NOTIFICATION_ID, notification)
    }

    private fun createNotification(fare: Double): Notification {
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).also {
                it.flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, NOTIFICATION_CHANNEL_ID)
            .setAutoCancel(false)
            .setOngoing(true)
            .setSmallIcon(R.drawable.ic_taxi)
            .setContentTitle(getString(R.string.location_service_notification_title))
            .setContentText(getString(R.string.location_service_notification_text, String.format("%.2f", fare)))
            .setContentIntent(pendingIntent)
            .build()
    }

    private fun updateNotification(fare: Double) {
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val notification = createNotification(fare)
        notificationManager.notify(NOTIFICATION_ID, notification)
    }

    private fun createNotificationChannel(notificationManager: NotificationManager) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                NOTIFICATION_CHANNEL_ID,
                getString(R.string.location_service_channel_name),
                NotificationManager.IMPORTANCE_LOW // Faible importance pour ne pas déranger
            )
            notificationManager.createNotificationChannel(channel)
        }
    }

    override fun onBind(intent: Intent?): IBinder? {
        return null // Pas de binding pour ce service
    }

    override fun onDestroy() {
        super.onDestroy()
        // Assurer l'arrêt propre
        if (isServiceRunning) {
            stopServiceAndTrip()
        }
    }
}