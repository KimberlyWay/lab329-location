package com.example.lab29

import android.app.Activity
import android.os.Bundle
import com.example.lab29.databinding.ActivityMainBinding
import android.Manifest
import android.content.pm.PackageManager
import android.hardware.*
import android.location.*
import kotlin.math.abs

class MainActivity : Activity(), SensorEventListener, LocationListener {
    private val sensors by lazy { getSystemService(SensorManager::class.java)!! }
    private val locations by lazy { getSystemService(LocationManager::class.java)!! }
    private val coarse = Manifest.permission.ACCESS_COARSE_LOCATION
    private val fine = Manifest.permission.ACCESS_FINE_LOCATION
    private val timeout = Runnable {
        stopSearch()
        binding.coordinates.text = "Нет сигнала. Попробуйте ещё раз"
    }

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.locate.setOnClickListener {
            if (checkSelfPermission(coarse) == PackageManager.PERMISSION_GRANTED) {
                search()
            } else requestPermissions(arrayOf(coarse, fine), 1)
        }
    }

    override fun onResume() {
        super.onResume()
        val sensor = sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (sensor == null || !sensors.registerListener(this, sensor, SensorManager.SENSOR_DELAY_UI)) {
            binding.axes.text = "Акселерометр недоступен"
            binding.tilt.text = ""
        }
    }

    override fun onSensorChanged(event: SensorEvent) {
        val (x, y, z) = event.values
        binding.axes.text = "X = %.2f    Y = %.2f    Z = %.2f".format(x, y, z)
        binding.tilt.text = when {
            abs(x) < 2 -> "Без бокового наклона"
            x > 0 -> "Наклон влево"
            else -> "Наклон вправо"
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, results: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, results)
        if (checkSelfPermission(coarse) == PackageManager.PERMISSION_GRANTED) search()
        else binding.coordinates.text = "Нет доступа к местоположению"
    }

    private fun search() {
        val providers = locations.getProviders(true).filter {
            it == LocationManager.NETWORK_PROVIDER ||
                (it == LocationManager.GPS_PROVIDER && checkSelfPermission(fine) == PackageManager.PERMISSION_GRANTED)
        }
        if (providers.isEmpty()) {
            binding.coordinates.text = "Включите геолокацию и проверьте доступ к точным координатам"
            return
        }
        binding.locate.isEnabled = false
        binding.coordinates.text = "Поиск координат…"
        try {
            for (provider in providers) locations.requestLocationUpdates(provider, 1000L, 0f, this)
            binding.locate.postDelayed(timeout, 30000)
        } catch (e: SecurityException) {
            stopSearch()
            binding.coordinates.text = "Проверьте разрешения"
        }
    }

    override fun onLocationChanged(location: Location) {
        stopSearch()
        binding.coordinates.text = "Широта: %.5f\nДолгота: %.5f\nТочность: %.0f м".format(
            location.latitude, location.longitude, location.accuracy)
    }

    private fun stopSearch() {
        binding.locate.removeCallbacks(timeout)
        locations.removeUpdates(this)
        binding.locate.isEnabled = true
    }

    override fun onPause() {
        sensors.unregisterListener(this)
        if (!binding.locate.isEnabled) {
            stopSearch()
            binding.coordinates.text = "Поиск остановлен"
        }
        super.onPause()
    }

    override fun onProviderEnabled(provider: String) {}
    override fun onProviderDisabled(provider: String) {}
    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
}
