package com.eyescroll.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.SeekBar
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.eyescroll.app.databinding.ActivityMainBinding
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        updatePermissionUi()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupUi()
        observeState()
    }

    override fun onResume() {
        super.onResume()
        updatePermissionUi()
        EyeScrollState.updateAccessibility(EyeScrollAccessibilityService.instance != null)
    }

    private fun setupUi() {
        binding.btnRequestPermissions.setOnClickListener {
            requestRequiredPermissions()
        }

        binding.btnAccessibilitySettings.setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }

        binding.btnToggleService.setOnClickListener {
            if (EyeScrollState.uiState.value.isRunning) {
                stopService(Intent(this, EyeDetectionService::class.java))
            } else {
                startEyeService()
            }
        }

        val currentCooldown = EyeScrollState.getCooldownMs(this)
        binding.seekCooldown.progress = (currentCooldown - 300L).toInt().coerceIn(0, 1500)
        binding.tvCooldownLabel.text = "Kaydırma Bekleme Süresi: $currentCooldown ms"

        binding.seekCooldown.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                val ms = 300L + progress
                binding.tvCooldownLabel.text = "Kaydırma Bekleme Süresi: $ms ms"
                EyeScrollState.setCooldownMs(this@MainActivity, ms)
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        binding.switchSwapEyes.isChecked = EyeScrollState.isSwapEyes(this)
        binding.switchSwapEyes.setOnCheckedChangeListener { _, isChecked ->
            EyeScrollState.setSwapEyes(this, isChecked)
        }

        // Test edebilmek için uzun örnek içerik
        val sampleLines = (1..35).joinToString("\n\n") { idx ->
            "Satır $idx — Sol gözünüzü kapatarak sayfayı aşağı, sağ gözünüzü kapatarak sayfayı yukarı kaydırabilirsiniz."
        }
        binding.tvTestContent.text = sampleLines
    }

    private fun observeState() {
        lifecycleScope.launch {
            EyeScrollState.uiState.collect { state ->
                binding.btnToggleService.text =
                    if (state.isRunning) "Göz Takibini Durdur" else "Göz Takibini Başlat"

                binding.tvAccessibilityStatus.text = if (state.isAccessibilityConnected) {
                    "Erişilebilirlik Servisi: Açık ✓"
                } else {
                    "Erişilebilirlik Servisi: Kapalı ✗"
                }

                val leftText = state.leftEyeOpenProb?.let { "%${(it * 100).roundToInt()}" } ?: "--"
                val rightText = state.rightEyeOpenProb?.let { "%${(it * 100).roundToInt()}" } ?: "--"
                binding.tvLiveEyes.text = "Sol Göz: $leftText  |  Sağ Göz: $rightText"
                binding.tvLastAction.text = "Son Hareket: ${state.lastAction}"
            }
        }
    }

    private fun hasCameraPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            this, Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun updatePermissionUi() {
        binding.tvCameraStatus.text = if (hasCameraPermission()) {
            "Kamera İzni: Verildi ✓"
        } else {
            "Kamera İzni: Verilmedi ✗"
        }
    }

    private fun requestRequiredPermissions() {
        val perms = mutableListOf(Manifest.permission.CAMERA)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            perms.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        permissionLauncher.launch(perms.toTypedArray())
    }

    private fun startEyeService() {
        if (!hasCameraPermission()) {
            Toast.makeText(this, "Önce kamera izni vermelisiniz.", Toast.LENGTH_SHORT).show()
            requestRequiredPermissions()
            return
        }
        if (EyeScrollAccessibilityService.instance == null) {
            Toast.makeText(
                this,
                "Sayfayı kaydırabilmek için Erişilebilirlik Servisini açın.",
                Toast.LENGTH_LONG
            ).show()
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            return
        }

        val intent = Intent(this, EyeDetectionService::class.java)
        ContextCompat.startForegroundService(this, intent)
    }
}
