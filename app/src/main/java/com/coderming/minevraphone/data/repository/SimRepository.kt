package com.coderming.minevraphone.data.repository

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.telecom.TelecomManager
import android.telephony.SubscriptionManager
import androidx.core.content.ContextCompat
import com.coderming.minevraphone.data.model.SimAccount
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SimRepository(private val context: Context) {

    @SuppressLint("MissingPermission")
    suspend fun getAvailableSims(): List<SimAccount> = withContext(Dispatchers.IO) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return@withContext emptyList()
        }

        val telecomManager = context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager
            ?: return@withContext emptyList()
        val subscriptionManager = context.getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE) as? SubscriptionManager

        val handles = runCatching { telecomManager.callCapablePhoneAccounts }.getOrDefault(emptyList())
        val activeSubs = runCatching { subscriptionManager?.activeSubscriptionInfoList.orEmpty() }
            .getOrDefault(emptyList())

        handles.mapIndexed { index, handle ->
            val account = runCatching { telecomManager.getPhoneAccount(handle) }.getOrNull()
            val subInfo = activeSubs.getOrNull(index)
            val slotIndex = subInfo?.simSlotIndex ?: index
            val carrier = subInfo?.carrierName?.toString()?.takeIf { it.isNotBlank() }
                ?: account?.label?.toString()?.takeIf { it.isNotBlank() }
                ?: "SIM ${slotIndex + 1}"
            val display = subInfo?.displayName?.toString()?.takeIf { it.isNotBlank() }
                ?: "SIM ${slotIndex + 1}"

            SimAccount(
                handle = handle,
                handleId = handle.id,
                displayName = display,
                slotIndex = slotIndex,
                carrierName = carrier
            )
        }.sortedBy { it.slotIndex }
    }
}
