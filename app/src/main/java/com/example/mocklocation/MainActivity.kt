package com.example.mocklocation

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.preference.PreferenceManager
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.example.mocklocation.databinding.ActivityMainBinding
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private var isMocking = false
    private var currentMarker: Marker? = null

    companion object {
        private const val PERMISSION_REQUEST_CODE = 100
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Initialize Osmdroid configuration
        Configuration.getInstance().load(applicationContext, PreferenceManager.getDefaultSharedPreferences(applicationContext))

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupMap()
        setupControls()
        checkPermissions()
    }

    private fun setupMap() {
        binding.map.setTileSource(TileSourceFactory.MAPNIK)
        binding.map.setMultiTouchControls(true)
        
        val mapController = binding.map.controller
        mapController.setZoom(15.0)
        val startPoint = GeoPoint(40.7128, -74.0060) // New York
        mapController.setCenter(startPoint)

        val mapEventsReceiver = object : MapEventsReceiver {
            override fun singleTapConfirmedHelper(p: GeoPoint?): Boolean {
                p?.let {
                    updateMarker(it)
                    updateInputs(it)
                    if (isMocking) {
                        updateService(it)
                    }
                }
                return true
            }

            override fun longPressHelper(p: GeoPoint?): Boolean {
                return false
            }
        }
        binding.map.overlays.add(MapEventsOverlay(mapEventsReceiver))
    }

    private fun setupControls() {
        binding.btnAction.setOnClickListener {
            if (isMocking) {
                stopMocking()
            } else {
                startMocking()
            }
        }
    }

    private fun updateMarker(point: GeoPoint) {
        if (currentMarker == null) {
            currentMarker = Marker(binding.map)
            currentMarker?.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
            binding.map.overlays.add(currentMarker)
        }
        currentMarker?.position = point
        binding.map.invalidate()
    }

    private fun updateInputs(point: GeoPoint) {
        binding.etLatitude.setText(point.latitude.toString())
        binding.etLongitude.setText(point.longitude.toString())
    }

    private fun updateService(point: GeoPoint) {
        val intent = Intent(this, MockLocationService::class.java).apply {
            action = MockLocationService.ACTION_UPDATE
            putExtra(MockLocationService.EXTRA_LAT, point.latitude)
            putExtra(MockLocationService.EXTRA_LNG, point.longitude)
        }
        startService(intent)
    }

    private fun startMocking() {
        val latStr = binding.etLatitude.text.toString()
        val lngStr = binding.etLongitude.text.toString()

        if (latStr.isEmpty() || lngStr.isEmpty()) {
            Toast.makeText(this, R.string.error_invalid_input, Toast.LENGTH_SHORT).show()
            return
        }

        try {
            val lat = latStr.toDouble()
            val lng = lngStr.toDouble()

            val intent = Intent(this, MockLocationService::class.java).apply {
                action = MockLocationService.ACTION_START
                putExtra(MockLocationService.EXTRA_LAT, lat)
                putExtra(MockLocationService.EXTRA_LNG, lng)
            }
            
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(intent)
            } else {
                startService(intent)
            }

            isMocking = true
            updateUIState()

        } catch (e: NumberFormatException) {
            Toast.makeText(this, R.string.error_invalid_input, Toast.LENGTH_SHORT).show()
        }
    }

    private fun stopMocking() {
        val intent = Intent(this, MockLocationService::class.java).apply {
            action = MockLocationService.ACTION_STOP
        }
        startService(intent)
        isMocking = false
        updateUIState()
    }

    private fun updateUIState() {
        if (isMocking) {
            binding.btnAction.text = getString(R.string.stop_mock)
            binding.tvStatus.text = getString(R.string.status_running)
            binding.etLatitude.isEnabled = false
            binding.etLongitude.isEnabled = false
        } else {
            binding.btnAction.text = getString(R.string.start_mock)
            binding.tvStatus.text = getString(R.string.status_stopped)
            binding.etLatitude.isEnabled = true
            binding.etLongitude.isEnabled = true
        }
    }

    private fun checkPermissions() {
        val permissions = arrayOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
        
        val permissionsToRequest = permissions.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }

        if (permissionsToRequest.isNotEmpty()) {
            ActivityCompat.requestPermissions(this, permissionsToRequest.toTypedArray(), PERMISSION_REQUEST_CODE)
        }
    }
    
    // Need to import Build for version check in startMocking
    // Adding import android.os.Build
}
