package com.example.taximeter

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.*
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.localbroadcastmanager.content.LocalBroadcastManager
import com.example.taximeter.databinding.ActivityMainBinding
import com.example.taximeter.service.LocationService
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MapStyleOptions

// NOUVEAUX IMPORTS
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
// FIN DES NOUVEAUX IMPORTS

import pub.devrel.easypermissions.AfterPermissionGranted
import pub.devrel.easypermissions.EasyPermissions
import java.util.concurrent.TimeUnit

class MainActivity : AppCompatActivity(), OnMapReadyCallback, EasyPermissions.PermissionCallbacks, EasyPermissions.RationaleCallbacks {

    private lateinit var binding: ActivityMainBinding
    private var googleMap: GoogleMap? = null
    private var isTripStarted = false

    // NOUVEAU : Client de localisation pour le zoom initial
    private lateinit var fusedLocationClient: FusedLocationProviderClient

    private val locationUpdateReceiver = object : BroadcastReceiver() {
        // ... (votre code de BroadcastReceiver reste inchangé)
        override fun onReceive(context: Context, intent: Intent) {
            val distance = intent.getDoubleExtra(LocationService.EXTRA_TOTAL_DISTANCE, 0.0)
            val timeInMillis = intent.getLongExtra(LocationService.EXTRA_TOTAL_TIME_IN_MILLIS, 0)
            val fare = intent.getDoubleExtra(LocationService.EXTRA_CURRENT_FARE, 0.0)
            updateUI(distance, timeInMillis, fare)
        }
    }

    companion object {
        // ... (votre code 'companion object' reste inchangé)
        private const val PERMISSION_LOCATION_REQUEST_CODE = 1
        private const val PERMISSION_NOTIFICATION_REQUEST_CODE = 2
        private const val TRIP_FINISHED_CHANNEL_ID = "trip_finished_channel"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // NOUVEAU : Initialiser le client de localisation
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        val mapFragment = supportFragmentManager.findFragmentById(R.id.map) as SupportMapFragment
        mapFragment.getMapAsync(this)

        setupClickListeners()
        requestLocationPermission()
        requestNotificationPermission()

        LocalBroadcastManager.getInstance(this).registerReceiver(
            locationUpdateReceiver,
            IntentFilter(LocationService.INTENT_ACTION_BROADCAST)
        )

        createTripFinishedNotificationChannel()
    }

    private fun setupClickListeners() {
        // ... (votre code setupClickListeners reste inchangé)
        binding.btnStartStop.setOnClickListener {
            if (isTripStarted) {
                stopTrip()
            } else {
                startTrip()
            }
        }
        binding.btnSettings.setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
        binding.btnProfile.setOnClickListener {
            startActivity(Intent(this, ProfileActivity::class.java))
        }
    }

    private fun startTrip() {
        // ... (votre code startTrip reste inchangé)
        if (!hasLocationPermission()) {
            requestLocationPermission()
            return
        }
        updateUI(0.0, 0, 0.0)
        isTripStarted = true
        binding.btnStartStop.text = getString(R.string.stop_trip)
        binding.btnStartStop.setIconResource(android.R.drawable.ic_media_pause)
        binding.btnStartStop.setBackgroundColor(Color.RED)
        Intent(applicationContext, LocationService::class.java).also {
            it.action = LocationService.ACTION_START_OR_RESUME_SERVICE
            startService(it)
        }
    }

    private fun stopTrip() {
        // ... (votre code stopTrip reste inchangé)
        isTripStarted = false
        binding.btnStartStop.text = getString(R.string.start_trip)
        binding.btnStartStop.setIconResource(android.R.drawable.ic_media_play)
        binding.btnStartStop.setBackgroundColor(ContextCompat.getColor(this, R.color.taxi_yellow))
        Intent(applicationContext, LocationService::class.java).also {
            it.action = LocationService.ACTION_STOP_SERVICE
            startService(it)
        }
        showTripFinishedNotification(
            binding.tvFare.text.toString(),
            binding.tvDistance.text.toString(),
            binding.tvTime.text.toString()
        )
    }

    private fun updateUI(distanceInMeters: Double, timeInMillis: Long, fare: Double) {
        // ... (votre code updateUI reste inchangé)
        val distanceInKm = distanceInMeters / 1000.0
        val formattedTime = formatTime(timeInMillis)
        binding.tvDistance.text = String.format("%.2f km", distanceInKm)
        binding.tvTime.text = formattedTime
        if(fare == 0.0) {
            binding.tvFare.text = "0.00 DH"
        } else {
            binding.tvFare.text = String.format("%.2f DH", fare)
        }
    }

    private fun formatTime(millis: Long): String {
        // ... (votre code formatTime reste inchangé)
        val hours = TimeUnit.MILLISECONDS.toHours(millis)
        val minutes = TimeUnit.MILLISECONDS.toMinutes(millis) % 60
        val seconds = TimeUnit.MILLISECONDS.toSeconds(millis) % 60
        return String.format("%02d:%02d:%02d", hours, minutes, seconds)
    }

    override fun onMapReady(map: GoogleMap) {
        googleMap = map
        try {
            val success = googleMap?.setMapStyle(MapStyleOptions.loadRawResourceStyle(this, R.raw.map_style_dark))
            if (success == false) {
                Log.e("MainActivity", "Style parsing failed.")
            }
        } catch (e: Exception) {
            Log.e("MainActivity", "Can't apply map style.", e)
        }
        // enableMyLocation va maintenant zoomer sur vous
        enableMyLocation()
    }


    // =================================================================
    // CORRECTION MAJEURE : CETTE FONCTION EST ENTIÈREMENT REMPLACÉE
    // =================================================================
    @SuppressLint("MissingPermission")
    private fun enableMyLocation() {
        if (!hasLocationPermission() || googleMap == null) {
            // Si la permission n'est pas (encore) accordée, ou si la carte est nulle
            // On centre sur Rabat par défaut pour que la carte ne soit pas vide
            if(googleMap != null) {
                val rabat = LatLng(34.020882, -6.84165)
                googleMap?.moveCamera(CameraUpdateFactory.newLatLngZoom(rabat, 12f))
            }
            return
        }

        // La permission EST accordée et la carte existe
        googleMap?.isMyLocationEnabled = true
        googleMap?.uiSettings?.isMyLocationButtonEnabled = true

        // Demander la dernière localisation connue
        fusedLocationClient.lastLocation.addOnSuccessListener(this) { location ->
            val cameraTarget: LatLng
            val zoomLevel: Float

            if (location != null) {
                // Succès : On a trouvé la localisation de l'utilisateur
                cameraTarget = LatLng(location.latitude, location.longitude)
                zoomLevel = 15f // Zoom plus proche
                Log.d("MainActivity", "Zoom initial sur la localisation de l'utilisateur.")
            } else {
                // Échec : 'location' est null. Utiliser Rabat par défaut.
                cameraTarget = LatLng(34.020882, -6.84165)
                zoomLevel = 12f // Zoom plus large
                Log.w("MainActivity", "Dernière localisation inconnue. Zoom sur Rabat par défaut.")
            }

            // Déplacer la caméra
            googleMap?.moveCamera(CameraUpdateFactory.newLatLngZoom(cameraTarget, zoomLevel))

        }.addOnFailureListener {
            // Erreur lors de la récupération. Utiliser Rabat par défaut.
            val rabat = LatLng(34.020882, -6.84165)
            googleMap?.moveCamera(CameraUpdateFactory.newLatLngZoom(rabat, 12f))
            Log.e("MainActivity", "Échec de l'obtention de la localisation.", it)
        }
    }
    // =================================================================
    // FIN DE LA CORRECTION
    // =================================================================


    // --- Gestion des Permissions (Reste inchangé) ---
    private fun hasLocationPermission() =
        EasyPermissions.hasPermissions(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION
        )

    @AfterPermissionGranted(PERMISSION_LOCATION_REQUEST_CODE)
    private fun requestLocationPermission() {
        if (hasLocationPermission()) {
            // La permission est déjà là.
            // Si la carte est prête, on active la localisation.
            if (googleMap != null) {
                enableMyLocation()
            }
        } else {
            EasyPermissions.requestPermissions(
                this,
                getString(R.string.permission_location_rationale),
                PERMISSION_LOCATION_REQUEST_CODE,
                Manifest.permission.ACCESS_FINE_LOCATION
            )
        }
    }

    private fun requestNotificationPermission() {
        // ... (votre code requestNotificationPermission reste inchangé)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (!EasyPermissions.hasPermissions(this, Manifest.permission.POST_NOTIFICATIONS)) {
                EasyPermissions.requestPermissions(
                    this,
                    "La notification est requise pour la fin de course",
                    PERMISSION_NOTIFICATION_REQUEST_CODE,
                    Manifest.permission.POST_NOTIFICATIONS
                )
                Log.d("MainActivity", "Demande de permission de notification...")
            } else {
                Log.d("MainActivity", "Permission de notification déjà accordée.")
            }
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        EasyPermissions.onRequestPermissionsResult(requestCode, permissions, grantResults, this)
    }

    override fun onPermissionsGranted(requestCode: Int, perms: MutableList<String>) {
        if (requestCode == PERMISSION_LOCATION_REQUEST_CODE) {
            // L'utilisateur a accordé la permission.
            // Si la carte est prête, on active la localisation.
            if (googleMap != null) {
                enableMyLocation()
            }
        }
        if (requestCode == PERMISSION_NOTIFICATION_REQUEST_CODE) {
            Log.d("MainActivity", "Permission de notification accordée par l'utilisateur.")
        }
    }

    override fun onPermissionsDenied(requestCode: Int, perms: MutableList<String>) {
        // ... (votre code onPermissionsDenied reste inchangé)
        if (EasyPermissions.somePermissionPermanentlyDenied(this, perms)) {
            Toast.makeText(this, "Permission refusée. Vous devez l'activer manuellement dans les paramètres de l'application.", Toast.LENGTH_LONG).show()
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
            val uri = Uri.fromParts("package", packageName, null)
            intent.data = uri
            startActivity(intent)
        } else {
            if (requestCode == PERMISSION_LOCATION_REQUEST_CODE) {
                Toast.makeText(this, "Permission de localisation refusée.", Toast.LENGTH_SHORT).show()
            }
            if (requestCode == PERMISSION_NOTIFICATION_REQUEST_CODE) {
                Toast.makeText(this, "Permission de notification refusée.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onRationaleAccepted(requestCode: Int) {
        // ... (votre code onRationaleAccepted reste inchangé)
    }

    override fun onRationaleDenied(requestCode: Int) {
        // ... (votre code onRationaleDenied reste inchangé)
    }


    // --- Gestion des Notifications (Reste inchangé) ---
    private fun createTripFinishedNotificationChannel() {
        // ... (votre code createTripFinishedNotificationChannel reste inchangé)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                TRIP_FINISHED_CHANNEL_ID,
                getString(R.string.trip_finished_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    private fun showTripFinishedNotification(fare: String, distance: String, time: String) {
        // ... (votre code showTripFinishedNotification reste inchangé)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                Log.w("MainActivity", "Impossible d'afficher la notif de fin, permission refusée.")
                return
            }
        }
        val notificationText = getString(R.string.trip_finished_notification_text, fare, distance, time)
        val notification = NotificationCompat.Builder(this, TRIP_FINISHED_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_taxi)
            .setContentTitle(getString(R.string.trip_finished_notification_title))
            .setContentText(notificationText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(notificationText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(2, notification)
    }


    override fun onDestroy() {
        // ... (votre code onDestroy reste inchangé)
        super.onDestroy()
        LocalBroadcastManager.getInstance(this).unregisterReceiver(locationUpdateReceiver)
        if (isTripStarted) {
            stopTrip()
        }
    }
}