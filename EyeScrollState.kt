package com.eyescroll.app

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class EyeUiState(
    val isRunning: Boolean = false,
    val isAccessibilityConnected: Boolean = false,
    val leftEyeOpenProb: Float? = null,
    val rightEyeOpenProb: Float? = null,
    val lastAction: String = "Henüz yok"
)

object EyeScrollState {
    private const val PREFS_NAME = "eye_scroll_prefs"
    private const val KEY_COOLDOWN_MS = "cooldown_ms"
    private const val KEY_SWAP_EYES = "swap_eyes"

    private val _uiState = MutableStateFlow(EyeUiState())
    val uiState: StateFlow<EyeUiState> = _uiState

    fun updateRunning(running: Boolean) {
        _uiState.value = _uiState.value.copy(isRunning = running)
    }

    fun updateAccessibility(connected: Boolean) {
        _uiState.value = _uiState.value.copy(isAccessibilityConnected = connected)
    }

    fun updateEyes(leftProb: Float?, rightProb: Float?) {
        _uiState.value = _uiState.value.copy(
            leftEyeOpenProb = leftProb,
            rightEyeOpenProb = rightProb
        )
    }

    fun updateLastAction(action: String) {
        _uiState.value = _uiState.value.copy(lastAction = action)
    }

    fun getCooldownMs(context: Context): Long {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getLong(KEY_COOLDOWN_MS, 900L)
    }

    fun setCooldownMs(context: Context, ms: Long) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putLong(KEY_COOLDOWN_MS, ms)
            .apply()
    }

    fun isSwapEyes(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_SWAP_EYES, false)
    }

    fun setSwapEyes(context: Context, swap: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_SWAP_EYES, swap)
            .apply()
    }
}
