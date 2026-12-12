package com.touchbubble.fx

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.MotionEvent
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.touchbubble.fx.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private var isUpdatingUi = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupXiaomiTipIfApplicable()
        setupPermissionButtons()
        setupMasterSwitch()
        setupSliders()
        setupQuickTestArea()
    }

    override fun onResume() {
        super.onResume()
        refreshStatusUi()
    }

    private fun setupXiaomiTipIfApplicable() {
        val manufacturer = Build.MANUFACTURER.orEmpty().lowercase()
        val isXiaomiFamily = manufacturer.contains("xiaomi") ||
            manufacturer.contains("redmi") ||
            manufacturer.contains("poco")
        binding.cardXiaomiTip.visibility = if (isXiaomiFamily) View.VISIBLE else View.GONE
    }

    private fun setupPermissionButtons() {
        binding.btnOverlaySettings.setOnClickListener {
            openOverlayPermissionSettings()
        }
        binding.btnAccessibilitySettings.setOnClickListener {
            openAccessibilitySettings()
        }
    }

    private fun openOverlayPermissionSettings() {
        val overlayIntent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:$packageName")
        )
        try {
            startActivity(overlayIntent)
        } catch (_: Exception) {
            // Fallback seguro para ROMs customizadas (ex: HyperOS / MIUI)
            val appDetailsIntent = Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:$packageName")
            )
            startActivity(appDetailsIntent)
        }
    }

    private fun openAccessibilitySettings() {
        try {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        } catch (_: Exception) {
            startActivity(Intent(Settings.ACTION_SETTINGS))
        }
    }

    private fun setupMasterSwitch() {
        binding.switchMaster.setOnCheckedChangeListener { _, isChecked ->
            if (isUpdatingUi) return@setOnCheckedChangeListener
            PrefsManager.setEnabled(this, isChecked)
            if (!isChecked) {
                TouchOverlayManager.clearAllGlobalBubbles(this)
            }
            refreshStatusUi()
        }
    }

    private fun setupSliders() {
        val savedSize = PrefsManager.getBubbleSizeDp(this)
        val savedDuration = PrefsManager.getDurationMs(this)
        val savedOpacity = PrefsManager.getInitialOpacityPercent(this)

        binding.sliderBubbleSize.value = savedSize.toFloat()
        binding.tvBubbleSizeValue.text = "$savedSize dp"

        binding.sliderDuration.value = savedDuration.toFloat()
        binding.tvDurationValue.text = "$savedDuration ms"

        binding.sliderOpacity.value = savedOpacity.toFloat()
        binding.tvOpacityValue.text = "$savedOpacity%"

        binding.sliderBubbleSize.addOnChangeListener { _, value, _ ->
            val sizeInt = value.toInt()
            PrefsManager.setBubbleSizeDp(this, sizeInt)
            binding.tvBubbleSizeValue.text = "$sizeInt dp"
        }

        binding.sliderDuration.addOnChangeListener { _, value, _ ->
            val durationInt = value.toInt()
            PrefsManager.setDurationMs(this, durationInt)
            binding.tvDurationValue.text = "$durationInt ms"
        }

        binding.sliderOpacity.addOnChangeListener { _, value, _ ->
            val opacityInt = value.toInt()
            PrefsManager.setInitialOpacityPercent(this, opacityInt)
            binding.tvOpacityValue.text = "$opacityInt%"
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun setupQuickTestArea() {
        binding.testAreaContainer.setOnTouchListener { view, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    TouchOverlayManager.showLocalBubble(
                        binding.testAreaContainer,
                        event.x,
                        event.y
                    )
                    view.performClick()
                }
                MotionEvent.ACTION_POINTER_DOWN -> {
                    val idx = event.actionIndex
                    TouchOverlayManager.showLocalBubble(
                        binding.testAreaContainer,
                        event.getX(idx),
                        event.getY(idx)
                    )
                }
            }
            true
        }
    }

    private fun refreshStatusUi() {
        val hasOverlay = Settings.canDrawOverlays(this)
        val hasAccessibility = TouchDetectAccessibilityService.isAccessibilityEnabled(this)
        val isEnabled = PrefsManager.isEnabled(this)

        isUpdatingUi = true
        binding.switchMaster.isChecked = isEnabled
        isUpdatingUi = false

        // Cartão de permissão Overlay
        if (hasOverlay) {
            binding.tvOverlayStatus.text = getString(R.string.status_granted)
            binding.tvOverlayStatus.setTextColor(ContextCompat.getColor(this, R.color.status_granted))
            binding.btnOverlaySettings.text = getString(R.string.btn_open_settings)
        } else {
            binding.tvOverlayStatus.text = getString(R.string.status_pending)
            binding.tvOverlayStatus.setTextColor(ContextCompat.getColor(this, R.color.status_pending))
            binding.btnOverlaySettings.text = getString(R.string.btn_grant)
        }

        // Cartão de permissão Acessibilidade
        if (hasAccessibility) {
            binding.tvAccessibilityStatus.text = getString(R.string.status_granted)
            binding.tvAccessibilityStatus.setTextColor(ContextCompat.getColor(this, R.color.status_granted))
        } else {
            binding.tvAccessibilityStatus.text = getString(R.string.status_pending)
            binding.tvAccessibilityStatus.setTextColor(ContextCompat.getColor(this, R.color.status_pending))
        }

        // Texto descritivo do interruptor principal
        binding.tvMasterStatus.text = when {
            isEnabled && hasOverlay && hasAccessibility -> getString(R.string.master_switch_desc_on)
            isEnabled -> getString(R.string.master_switch_desc_missing_perms)
            else -> getString(R.string.master_switch_desc_off)
        }
    }
}
