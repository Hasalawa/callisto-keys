package com.callisto.keys.data.repository

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.core.content.ContextCompat
import com.callisto.keys.core.common.CallistoLogger
import com.callisto.keys.domain.model.ImeActivationState
import com.callisto.keys.domain.repository.ImeStatusRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

private const val TAG = "ImeStatusRepo"

@Singleton
class AndroidImeStatusRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val logger: CallistoLogger,
) : ImeStatusRepository {

    override fun getActivationState(): ImeActivationState {
        val imm = context.getSystemService(InputMethodManager::class.java)
        val packageName = context.packageName

        val isEnabled = runCatching {
            imm?.enabledInputMethodList?.any { it.packageName == packageName } == true
        }.onFailure { error ->
            logger.warn(TAG, "Unable to query enabled input methods", error)
        }.getOrDefault(false)

        val isSelected = isCallistoSelectedAsDefault(imm, packageName)
        return ImeActivationState(isEnabled = isEnabled, isSelected = isSelected)
    }

    override fun observeActivationState(): Flow<ImeActivationState> = callbackFlow {
        trySend(getActivationState())

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                if (intent?.action == Intent.ACTION_INPUT_METHOD_CHANGED) {
                    trySend(getActivationState())
                }
            }
        }

        val filter = IntentFilter(Intent.ACTION_INPUT_METHOD_CHANGED)
        ContextCompat.registerReceiver(
            context,
            receiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )

        awaitClose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }.distinctUntilChanged()

    private fun isCallistoSelectedAsDefault(
        imm: InputMethodManager?,
        packageName: String,
    ): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val currentPackage = runCatching {
                imm?.currentInputMethodInfo?.packageName
            }.getOrNull()
            if (currentPackage != null) {
                return currentPackage == packageName
            }
        }

        val defaultImeId = runCatching {
            Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.DEFAULT_INPUT_METHOD,
            )
        }.onFailure { error ->
            logger.warn(TAG, "Unable to read DEFAULT_INPUT_METHOD setting", error)
        }.getOrNull()

        val component = defaultImeId?.let { ComponentName.unflattenFromString(it) }
        return component?.packageName == packageName
    }
}
