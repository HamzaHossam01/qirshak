package com.qirshak.app.service

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.qirshak.app.MainActivity
import com.qirshak.app.R
import com.qirshak.app.core.util.NotificationHelper

/**
 * بلاطة في شريط الإعدادات السريع: ضغطة واحدة من أي مكان تفتح شاشة «مصروف جديد» على طول.
 *
 * البلاطة مش مفتاح تشغيل/إيقاف، فهي دايمًا في حالة محايدة، والضغط عليها بيفتح التطبيق على
 * نفس المسار اللي بيستخدمه اختصار الأيقونة (add_manual) — مفيش شاشة تانية ولا كود مختلف.
 */
class QuickAddTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        runCatching {
            qsTile?.apply {
                state = Tile.STATE_INACTIVE
                label = getString(R.string.tile_quick_add_label)
                icon = Icon.createWithResource(this@QuickAddTileService, R.drawable.ic_tile_quick_add)
                updateTile()
            }
        }
    }

    override fun onClick() {
        super.onClick()
        val intent = quickAddIntent(this)
        // الجهاز المقفول: البلاطة بتطلب الفتح الأول، وبعدها تفتح الشاشة.
        unlockAndRun {
            runCatching { startTileActivity(intent) }
        }
    }

    // النسخة القديمة من النداء لازمة للأجهزة قبل أندرويد 14، والنسخة اللي بتاخد PendingIntent
    // مش موجودة قبلها. الفحص بيفهم الحاجز ده، وبنقول له صراحة إن القديم مقصود.
    @SuppressLint("StartActivityAndCollapseDeprecated")
    private fun startTileActivity(intent: Intent) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pending = PendingIntent.getActivity(
                this,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            startActivityAndCollapse(pending)
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }
}

/**
 * الـintent اللي البلاطة بتفتح بيه التطبيق. برّه الخدمة عشان الاختبار يتأكد من المسار
 * من غير ما يشغّل خدمة نظام.
 */
internal fun quickAddIntent(context: Context): Intent =
    Intent(context, MainActivity::class.java).apply {
        action = Intent.ACTION_MAIN
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        putExtra(NotificationHelper.EXTRA_OPEN_ROUTE, ROUTE_ADD_MANUAL)
    }

internal const val ROUTE_ADD_MANUAL = "add_manual"
