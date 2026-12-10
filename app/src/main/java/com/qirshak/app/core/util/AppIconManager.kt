package com.qirshak.app.core.util

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import com.qirshak.app.data.preferences.AppIconChoice

object AppIconManager {

    fun componentNameFor(context: Context, choice: AppIconChoice): ComponentName =
        ComponentName(context.packageName, choice.aliasClassName)

    fun applyIconChoice(context: Context, choice: AppIconChoice) {
        val pm = context.packageManager
        val targetComponent = componentNameFor(context, choice)
        pm.setComponentEnabledSetting(
            targetComponent,
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
            PackageManager.DONT_KILL_APP,
        )
        AppIconChoice.entries
            .filter { it != choice }
            .forEach { other ->
                pm.setComponentEnabledSetting(
                    componentNameFor(context, other),
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP,
                )
            }
    }

    fun activeIconChoice(context: Context): AppIconChoice {
        val pm = context.packageManager
        val c1State = pm.getComponentEnabledSetting(componentNameFor(context, AppIconChoice.COINS_C1))
        val c2State = pm.getComponentEnabledSetting(componentNameFor(context, AppIconChoice.WALLET_C2))
        return if (c1State == PackageManager.COMPONENT_ENABLED_STATE_ENABLED &&
            c2State != PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        ) {
            AppIconChoice.COINS_C1
        } else {
            AppIconChoice.WALLET_C2
        }
    }
}
