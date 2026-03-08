package com.example.week_6sensors_2

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import android.os.PowerManager
import android.util.Log
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class MainActivity : AppCompatActivity(), SensorEventListener {

    private lateinit var sensorManager: SensorManager
    private var proximitySensor: Sensor? = null

    private lateinit var powerManager: PowerManager
    private lateinit var wakeLock: PowerManager.WakeLock

    private lateinit var proximityStatusTextView: TextView

    private val proximityThreshold = 3.0f

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        proximityStatusTextView = findViewById(R.id.proximityStatus)

        // Sensor Manager
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        proximitySensor = sensorManager.getDefaultSensor(Sensor.TYPE_PROXIMITY)

        // Power Manager
        powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = powerManager.newWakeLock(
            PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK,
            "ProximityLock::WakeLock"
        )

        if (proximitySensor == null) {
            Toast.makeText(this, "Proximity sensor not available", Toast.LENGTH_LONG).show()
        }
    }

    override fun onResume() {
        super.onResume()

        proximitySensor?.let { sensor ->
            sensorManager.registerListener(this, sensor, SensorManager.SENSOR_DELAY_NORMAL)
            Toast.makeText(this, "Proximity Sensor Registered", Toast.LENGTH_SHORT).show()
        } ?: Toast.makeText(this, "Proximity Sensor Not Available", Toast.LENGTH_SHORT).show()
    }

    override fun onPause() {
        super.onPause()
        sensorManager.unregisterListener(this)

        // IMPORTANT: Always release wakelock
        if (wakeLock.isHeld) {
            wakeLock.release()
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {

        event?.let {
            val proximityValue = it.values[0]
            var screenStatus = ""

            Log.d("ProximitySensor", "Proximity Value: $proximityValue")

            if (proximityValue <= proximityThreshold) {

                if (!wakeLock.isHeld) {
                    // Acquire with timeout (safer)
                    wakeLock.acquire(10 * 60 * 1000L)
                    screenStatus = "Screen OFF (Threshold Reached)"
                    Toast.makeText(this, screenStatus, Toast.LENGTH_SHORT).show()
                }

            } else {

                if (wakeLock.isHeld) {
                    wakeLock.release()
                    screenStatus = "Screen ON (Threshold Exceeded)"
                    Toast.makeText(this, screenStatus, Toast.LENGTH_SHORT).show()
                }
            }

            // Always update UI
            proximityStatusTextView.text =
                "Proximity Value: $proximityValue\nScreen Status: $screenStatus"
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // Not needed for this app
    }
}