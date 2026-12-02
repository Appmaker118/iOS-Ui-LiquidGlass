package com.ios27.systemui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.ios27.systemui.databinding.ActivityMainBinding
import com.ios27.systemui.physics.IosSpringPhysics
import com.ios27.systemui.service.StatusBarOverlayService

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        checkOverlayAndStart()
    }

    private val overlayLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        if (Settings.canDrawOverlays(this)) {
            startStatusBarService()
        } else {
            binding.statusText.text =
                "Please allow 'Appear on top' permission in Settings."
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        try {
            binding = ActivityMainBinding.inflate(layoutInflater)
            setContentView(binding.root)

        } catch (e: Exception) {
            Log.e("iOS27SystemUI", "Main screen failed to load", e)

            val errorView = TextView(this).apply {
                text = "Unable to load the app screen.\n\n${e.message}"
                textSize = 16f
                setTextColor(android.graphics.Color.WHITE)
                setBackgroundColor(android.graphics.Color.BLACK)
                setPadding(32, 32, 32, 32)
            }

            setContentView(errorView)
            return
        }

        IosSpringPhysics.attachBouncyTouch(binding.btnEnableStatusBar) {
            requestRequiredPermissions()
        }

        IosSpringPhysics.attachBouncyTouch(binding.btnStopStatusBar) {
            stopService(Intent(this, StatusBarOverlayService::class.java))
            binding.statusText.text = "Status bar stopped."
        }

        updateScreenStatus()
    }

    override fun onResume() {
        super.onResume()

        if (::binding.isInitialized) {
            updateScreenStatus()
        }
    }

    private fun updateScreenStatus() {
        if (!Settings.canDrawOverlays(this)) {
            binding.statusText.text =
                "Tap Enable and allow 'Appear on top' permission."
        } else {
            binding.statusText.text =
                "Overlay permission granted. Tap Enable to start."
        }
    }

    private fun requestRequiredPermissions() {

        val phonePermission = Manifest.permission.READ_PHONE_STATE

        val permissionGranted = ContextCompat.checkSelfPermission(
            this,
            phonePermission
        ) == PackageManager.PERMISSION_GRANTED

        if (!permissionGranted) {
            permissionLauncher.launch(phonePermission)
        } else {
            checkOverlayAndStart()
        }
    }

    private fun checkOverlayAndStart() {

        if (!Settings.canDrawOverlays(this)) {

            try {
                val intent = Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")
                )

                overlayLauncher.launch(intent)

            } catch (e: Exception) {
                Log.e("iOS27SystemUI", "Unable to open overlay settings", e)

                binding.statusText.text =
                    "Open Settings > Apps > iOS 27 SystemUI > Appear on top."
            }

        } else {
            startStatusBarService()
        }
    }

    private fun startStatusBarService() {

        try {
            val serviceIntent = Intent(
                this,
                StatusBarOverlayService::class.java
            )

            ContextCompat.startForegroundService(this, serviceIntent)

            binding.statusText.text =
                "Starting iOS 27 Status Bar..."

        } catch (e: Exception) {
            Log.e("iOS27SystemUI", "Status bar service failed to start", e)

            binding.statusText.text =
                "Unable to start status bar: ${e.message}"
        }
    }
}
