package com.peewee.block.administration

import android.app.admin.DeviceAdminReceiver
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.peewee.block.PeeweeApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class AdminReceiver : DeviceAdminReceiver()

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) {
            return
        }
        val app = context.applicationContext as? PeeweeApplication ?: return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val settings = app.container.preferences.settingsFlow.first()
                if (settings.securityArmed) {
                    app.container.policyManager.applyProtectionPolicies(true)
                    app.container.auditRepository.log(
                        category = "POLICY",
                        action = "Boot Recovery",
                        status = "SUCCESS",
                        detail = "रीबूट/अपडेट के बाद सुरक्षा नीतियाँ फिर से जाँची गईं"
                    )
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
