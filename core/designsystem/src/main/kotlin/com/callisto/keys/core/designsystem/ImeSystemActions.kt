package com.callisto.keys.core.designsystem

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import com.callisto.keys.core.common.AppResult

/**
 * Shared safe launchers for Android's system IME Settings and Input Method Picker.
 */
object ImeSystemActions {

    fun openInputMethodSettings(context: Context): AppResult<Unit> {
        val primaryIntent = Intent(Settings.ACTION_INPUT_METHOD_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val pm = context.packageManager
        if (primaryIntent.resolveActivity(pm) != null) {
            return runCatching {
                context.startActivity(primaryIntent)
            }.fold(
                onSuccess = { AppResult.Success(Unit) },
                onFailure = { AppResult.Failure("Unable to open Input Method Settings.", it) },
            )
        }

        val fallbackIntent = Intent(Settings.ACTION_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (fallbackIntent.resolveActivity(pm) != null) {
            return runCatching {
                context.startActivity(fallbackIntent)
            }.fold(
                onSuccess = { AppResult.Success(Unit) },
                onFailure = { AppResult.Failure("Unable to open Android Settings.", it) },
            )
        }

        return AppResult.Failure(
            "Input method settings screen is unavailable on this device. Open Settings → System → Languages & input → On-screen keyboard manually.",
        )
    }

    fun showInputMethodPicker(context: Context): AppResult<Unit> {
        val imm = context.getSystemService(InputMethodManager::class.java)
            ?: return AppResult.Failure("InputMethodManager service is unavailable.")
        return runCatching {
            imm.showInputMethodPicker()
        }.fold(
            onSuccess = { AppResult.Success(Unit) },
            onFailure = { error ->
                val activity = context.findActivity()
                if (activity != null) {
                    AppResult.Failure("Could not open system keyboard picker.", error)
                } else {
                    AppResult.Failure("Keyboard picker requires an active window context.", error)
                }
            },
        )
    }

    private tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }
}
