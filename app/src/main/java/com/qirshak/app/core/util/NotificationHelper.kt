package com.qirshak.app.core.util

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.os.Build
import android.view.View
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.graphics.createBitmap
import androidx.core.graphics.toColorInt
import com.qirshak.app.MainActivity
import com.qirshak.app.R
import com.qirshak.app.receiver.NotificationActionReceiver

object NotificationHelper {

    const val CHANNEL_EXPENSE_LOGGED = "expense_logged"
    const val CHANNEL_BUDGET_ALERTS = "budget_alerts"
    const val CHANNEL_INSTALLMENTS_DUE = "installments_due"
    const val CHANNEL_DAILY_SUMMARY = "daily_summary"

    const val EXTRA_EDIT_TX_ID = "extra_edit_tx_id"
    const val EXTRA_EDIT_BUDGET_ID = "extra_edit_budget_id"
    const val EXTRA_OPEN_ROUTE = "extra_open_route"

    const val ACTION_DELETE_TX = "com.qirshak.app.action.DELETE_TX"
    const val ACTION_MARK_INSTALLMENT_PAID = "com.qirshak.app.action.MARK_INSTALLMENT_PAID"
    const val ACTION_SNOOZE_INSTALLMENT = "com.qirshak.app.action.SNOOZE_INSTALLMENT"
    const val ACTION_DISMISS_SUBSCRIPTION = "com.qirshak.app.action.DISMISS_SUBSCRIPTION"
    const val ACTION_ACK_SUBSCRIPTION = "com.qirshak.app.action.ACK_SUBSCRIPTION"
    const val EXTRA_TX_ID = "extra_tx_id"
    const val EXTRA_INSTALLMENT_ID = "extra_installment_id"
    const val EXTRA_SUBSCRIPTION_ID = "extra_subscription_id"
    const val EXTRA_NOTIFICATION_ID = "extra_notification_id"

    private const val COLOR_BRAND_GREEN = 0xFF10B981.toInt()
    private const val COLOR_WARNING_AMBER = 0xFFFFB020.toInt()
    private const val COLOR_DUE_RED = 0xFFFF5C5C.toInt()

    fun createChannels(context: Context) {
        val locCtx = LocaleController.localizedContext(context)
        val manager = locCtx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channels = listOf(
            NotificationChannel(
                CHANNEL_EXPENSE_LOGGED,
                locCtx.getString(R.string.notif_channel_expense_name),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = locCtx.getString(R.string.notif_channel_expense_desc)
            },
            NotificationChannel(
                CHANNEL_BUDGET_ALERTS,
                locCtx.getString(R.string.notif_channel_budget_name),
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = locCtx.getString(R.string.notif_channel_budget_desc)
            },
            NotificationChannel(
                CHANNEL_INSTALLMENTS_DUE,
                locCtx.getString(R.string.notif_channel_installment_name),
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = locCtx.getString(R.string.notif_channel_installment_desc)
            },
            NotificationChannel(
                CHANNEL_DAILY_SUMMARY,
                locCtx.getString(R.string.notif_channel_daily_name),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = locCtx.getString(R.string.notif_channel_daily_desc)
            },
        )
        channels.forEach { manager.createNotificationChannel(it) }
    }

    fun canPostNotifications(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        }
        return true
    }

    private fun notifySafely(context: Context, notifId: Int, notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        try {
            NotificationManagerCompat.from(context).notify(notifId, notification)
        } catch (_: SecurityException) {
            // الإذن اتسحب في نفس اللحظة: مفيش إشعار يطلع، والتطبيق بيكمل عادي.
        }
    }

    private fun buildPublicNotification(
        locCtx: Context,
        channelId: String,
        contentText: String,
        accentColor: Int = COLOR_BRAND_GREEN,
    ): Notification {
        return NotificationCompat.Builder(locCtx, channelId)
            .setSmallIcon(R.drawable.ic_stat_qirshak)
            .setColor(accentColor)
            .setContentTitle(locCtx.getString(R.string.app_name))
            .setContentText(contentText)
            .setOnlyAlertOnce(true)
            .setAutoCancel(true)
            .build()
    }

    fun showTransactionLoggedNotification(
        context: Context,
        txId: Long,
        amountMinor: Long,
        currency: String,
        merchant: String,
        categoryName: String,
        categoryIconKey: String,
        categoryColorHex: String,
        budgetSummaryText: String?,
        budgetPercentUsed: Int?,
        useArabicDigits: Boolean,
    ) {
        if (!canPostNotifications(context)) return
        val locCtx = LocaleController.localizedContext(context)
        val isAr = LocaleController.isArabicActive(locCtx)
        val notifId = 1000 + txId.toInt()
        val amountText = NumberFormatter.formatNotificationAmount(amountMinor, currency, useArabicDigits, isArabicLocale = isAr)
        val merchantLine = merchant.ifBlank { categoryName }

        val remoteViews = RemoteViews(locCtx.packageName, R.layout.notification_expense_logged).apply {
            setTextViewText(R.id.notif_amount_text, amountText)
            setTextViewText(R.id.notif_merchant_text, merchantLine)
            if (budgetPercentUsed != null && !budgetSummaryText.isNullOrBlank()) {
                setViewVisibility(R.id.notif_budget_progress, View.VISIBLE)
                setProgressBar(R.id.notif_budget_progress, 100, budgetPercentUsed.coerceIn(0, 100), false)
                setTextViewText(R.id.notif_budget_summary, budgetSummaryText)
            } else if (!budgetSummaryText.isNullOrBlank()) {
                setViewVisibility(R.id.notif_budget_progress, View.GONE)
                setTextViewText(R.id.notif_budget_summary, budgetSummaryText)
            } else {
                setViewVisibility(R.id.notif_budget_progress, View.GONE)
                setTextViewText(R.id.notif_budget_summary, locCtx.getString(R.string.notif_expense_auto_logged))
            }
        }

        val editIntent = Intent(locCtx, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_EDIT_TX_ID, txId)
        }
        val editPending = PendingIntent.getActivity(
            locCtx,
            notifId,
            editIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val deleteIntent = Intent(locCtx, NotificationActionReceiver::class.java).apply {
            action = ACTION_DELETE_TX
            putExtra(EXTRA_TX_ID, txId)
            putExtra(EXTRA_NOTIFICATION_ID, notifId)
        }
        val deletePending = PendingIntent.getBroadcast(
            locCtx,
            notifId + 10_000,
            deleteIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val largeIcon = createCategoryCircleBitmap(locCtx, categoryName, categoryIconKey, categoryColorHex, isAr)
        val publicNotif = buildPublicNotification(
            locCtx = locCtx,
            channelId = CHANNEL_EXPENSE_LOGGED,
            contentText = locCtx.getString(R.string.notif_expense_public_summary, categoryName),
        )

        val notification = NotificationCompat.Builder(locCtx, CHANNEL_EXPENSE_LOGGED)
            .setSmallIcon(R.drawable.ic_stat_qirshak)
            .setColor(COLOR_BRAND_GREEN)
            .setSubText(categoryName)
            .setContentTitle(amountText)
            .setContentText(merchantLine)
            .setLargeIcon(largeIcon)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setCustomContentView(remoteViews)
            .setCustomBigContentView(remoteViews)
            .setContentIntent(editPending)
            .addAction(0, locCtx.getString(R.string.edit), editPending)
            .addAction(0, locCtx.getString(R.string.delete), deletePending)
            .setOnlyAlertOnce(true)
            .setAutoCancel(true)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(publicNotif)
            .build()

        notifySafely(context, notifId, notification)
    }

    /** The same purchase arrived twice from two places; it was kept once and nothing was added. */
    fun showDuplicateSkippedNotification(context: Context, amountMinor: Long, currency: String) {
        if (!canPostNotifications(context)) return
        val locCtx = LocaleController.localizedContext(context)
        val notifId = 4100
        val notification = NotificationCompat.Builder(locCtx, CHANNEL_EXPENSE_LOGGED)
            .setSmallIcon(R.drawable.ic_stat_qirshak)
            .setColor(COLOR_BRAND_GREEN)
            .setContentTitle(locCtx.getString(R.string.app_name))
            .setContentText(locCtx.getString(R.string.notif_duplicate_skipped))
            .setOnlyAlertOnce(true)
            .setAutoCancel(true)
            .build()
        notifySafely(locCtx, notifId, notification)
    }

    /** A recurring charge is already in the ledger, so nothing was added a second time. */
    fun showSubscriptionAlreadyLoggedNotification(
        context: Context,
        displayName: String,
        amountMinor: Long,
        currency: String,
    ) {
        if (!canPostNotifications(context)) return
        val locCtx = LocaleController.localizedContext(context)
        val notifId = 4101 + displayName.hashCode().and(0xFF)
        val notification = NotificationCompat.Builder(locCtx, CHANNEL_DAILY_SUMMARY)
            .setSmallIcon(R.drawable.ic_stat_qirshak)
            .setColor(COLOR_BRAND_GREEN)
            .setContentTitle(locCtx.getString(R.string.app_name))
            .setContentText(locCtx.getString(R.string.notif_subscription_already_logged, displayName))
            .setOnlyAlertOnce(true)
            .setAutoCancel(true)
            .build()
        notifySafely(locCtx, notifId, notification)
    }

    fun showBudgetAlertNotification(
        context: Context,
        budgetId: Long,
        categoryName: String,
        spentEgpMinor: Long,
        limitEgpMinor: Long,
        percentUsed: Int,
        useArabicDigits: Boolean,
    ) {
        if (!canPostNotifications(context)) return
        val locCtx = LocaleController.localizedContext(context)
        val isAr = LocaleController.isArabicActive(locCtx)
        val notifId = (2000 + budgetId).toInt()
        val accentColor = if (percentUsed >= 100) COLOR_DUE_RED else COLOR_WARNING_AMBER
        val pctText = NumberFormatter.formatPercent(percentUsed.toDouble(), useArabicDigits, isAr)
        val spentText = NumberFormatter.formatNotificationAmount(spentEgpMinor, "EGP", useArabicDigits, isArabicLocale = isAr)
        val limitText = NumberFormatter.formatNotificationAmount(limitEgpMinor, "EGP", useArabicDigits, isArabicLocale = isAr)

        val title = if (percentUsed >= 100) {
            locCtx.getString(R.string.notif_budget_exceeded_title, categoryName, pctText)
        } else {
            locCtx.getString(R.string.notif_budget_warning_title, pctText, categoryName)
        }
        val body = locCtx.getString(R.string.notif_budget_body, spentText, limitText)

        val viewIntent = Intent(locCtx, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_ROUTE, "budgets")
        }
        val viewPending = PendingIntent.getActivity(
            locCtx,
            notifId,
            viewIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val editIntent = Intent(locCtx, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_ROUTE, "budgets")
            putExtra(EXTRA_EDIT_BUDGET_ID, budgetId)
        }
        val editPending = PendingIntent.getActivity(
            locCtx,
            notifId + 10_000,
            editIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val publicNotif = buildPublicNotification(
            locCtx = locCtx,
            channelId = CHANNEL_BUDGET_ALERTS,
            contentText = locCtx.getString(R.string.notif_budget_public_summary),
            accentColor = accentColor,
        )

        val notification = NotificationCompat.Builder(locCtx, CHANNEL_BUDGET_ALERTS)
            .setSmallIcon(R.drawable.ic_stat_qirshak)
            .setColor(accentColor)
            .setSubText(locCtx.getString(R.string.notif_budget_sub))
            .setContentTitle(title)
            .setContentText(body)
            .setProgress(100, percentUsed.coerceIn(0, 100), false)
            .setContentIntent(viewPending)
            .addAction(0, locCtx.getString(R.string.notif_budget_action_view), viewPending)
            .addAction(0, locCtx.getString(R.string.notif_budget_action_edit), editPending)
            .setOnlyAlertOnce(true)
            .setAutoCancel(true)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(publicNotif)
            .build()

        notifySafely(context, notifId, notification)
    }

    fun showInstallmentReminder(
        context: Context,
        installmentId: Long,
        title: String,
        amountMinor: Long,
        paidCount: Int,
        monthsCount: Int,
        daysUntilDue: Int,
        useArabicDigits: Boolean,
    ) {
        if (!canPostNotifications(context)) return
        val locCtx = LocaleController.localizedContext(context)
        val isAr = LocaleController.isArabicActive(locCtx)
        val notifId = (3000 + installmentId).toInt()
        val amountStr = NumberFormatter.formatNotificationAmount(amountMinor, "EGP", useArabicDigits, isArabicLocale = isAr)
        val whenText = when {
            daysUntilDue <= 0 -> locCtx.getString(R.string.notif_inst_due_today)
            daysUntilDue == 1 -> locCtx.getString(R.string.notif_inst_due_tomorrow)
            else -> locCtx.getString(R.string.notif_inst_due_in_days, NumberFormatter.formatInt(daysUntilDue, useArabicDigits, isAr))
        }
        val paidStr = NumberFormatter.formatInt(paidCount, useArabicDigits, isAr)
        val totalStr = NumberFormatter.formatInt(monthsCount.coerceAtLeast(1), useArabicDigits, isAr)
        val progressText = locCtx.getString(R.string.notif_inst_progress, paidStr, totalStr)

        val openIntent = Intent(locCtx, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_ROUTE, "installments")
        }
        val openPending = PendingIntent.getActivity(
            locCtx,
            notifId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val paidIntent = Intent(locCtx, NotificationActionReceiver::class.java).apply {
            action = ACTION_MARK_INSTALLMENT_PAID
            putExtra(EXTRA_INSTALLMENT_ID, installmentId)
            putExtra(EXTRA_NOTIFICATION_ID, notifId)
        }
        val paidPending = PendingIntent.getBroadcast(
            locCtx,
            notifId + 20_000,
            paidIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val snoozeIntent = Intent(locCtx, NotificationActionReceiver::class.java).apply {
            action = ACTION_SNOOZE_INSTALLMENT
            putExtra(EXTRA_INSTALLMENT_ID, installmentId)
            putExtra(EXTRA_NOTIFICATION_ID, notifId)
        }
        val snoozePending = PendingIntent.getBroadcast(
            locCtx,
            notifId + 30_000,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val publicNotif = buildPublicNotification(
            locCtx = locCtx,
            channelId = CHANNEL_INSTALLMENTS_DUE,
            contentText = locCtx.getString(R.string.notif_inst_public_summary),
            accentColor = if (daysUntilDue <= 0) COLOR_DUE_RED else COLOR_BRAND_GREEN,
        )

        val notification = NotificationCompat.Builder(locCtx, CHANNEL_INSTALLMENTS_DUE)
            .setSmallIcon(R.drawable.ic_stat_qirshak)
            .setColor(if (daysUntilDue <= 0) COLOR_DUE_RED else COLOR_BRAND_GREEN)
            .setSubText(locCtx.getString(R.string.notif_inst_sub))
            .setContentTitle(locCtx.getString(R.string.notif_inst_title, title, whenText))
            .setContentText("$amountStr • $progressText")
            .setProgress(monthsCount.coerceAtLeast(1), paidCount.coerceIn(0, monthsCount.coerceAtLeast(1)), false)
            .setContentIntent(openPending)
            .addAction(0, locCtx.getString(R.string.notif_inst_action_paid), paidPending)
            .addAction(0, locCtx.getString(R.string.notif_inst_action_snooze), snoozePending)
            .setOnlyAlertOnce(true)
            .setAutoCancel(true)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(publicNotif)
            .build()

        notifySafely(context, notifId, notification)
    }

    fun showCreditCardBillReminder(
        context: Context,
        billId: Long,
        bankName: String,
        amountMinor: Long?,
        currency: String,
        daysUntilDue: Int,
        useArabicDigits: Boolean,
    ) {
        if (!canPostNotifications(context)) return
        val locCtx = LocaleController.localizedContext(context)
        val isAr = LocaleController.isArabicActive(locCtx)
        val notifId = (4000 + billId).toInt()
        val whenText = when {
            daysUntilDue < 0 -> locCtx.getString(R.string.notif_cc_overdue)
            daysUntilDue == 0 -> locCtx.getString(R.string.notif_cc_due_today)
            daysUntilDue == 1 -> locCtx.getString(R.string.notif_cc_due_tomorrow)
            else -> locCtx.getString(
                R.string.notif_cc_due_in_days,
                NumberFormatter.formatInt(daysUntilDue, useArabicDigits, isAr),
            )
        }
        val amountStr = amountMinor?.let {
            NumberFormatter.formatNotificationAmount(it, currency, useArabicDigits, isArabicLocale = isAr)
        }

        val openIntent = Intent(locCtx, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_ROUTE, "home")
        }
        val openPending = PendingIntent.getActivity(
            locCtx,
            notifId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val publicNotif = buildPublicNotification(
            locCtx = locCtx,
            channelId = CHANNEL_INSTALLMENTS_DUE,
            contentText = locCtx.getString(R.string.notif_cc_public_summary),
            accentColor = COLOR_DUE_RED,
        )

        val notification = NotificationCompat.Builder(locCtx, CHANNEL_INSTALLMENTS_DUE)
            .setSmallIcon(R.drawable.ic_stat_qirshak)
            .setColor(COLOR_DUE_RED)
            .setSubText(locCtx.getString(R.string.notif_cc_sub))
            .setContentTitle(locCtx.getString(R.string.notif_cc_title, bankName))
            .setContentText(listOfNotNull(amountStr, whenText).joinToString(" • "))
            .setContentIntent(openPending)
            .setOnlyAlertOnce(true)
            .setAutoCancel(true)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(publicNotif)
            .build()

        notifySafely(context, notifId, notification)
    }

    fun showJameyaReminder(
        context: Context,
        jameyaId: Long,
        jameyaName: String,
        amountMinor: Long,
        currency: String,
        daysUntilDue: Int,
        useArabicDigits: Boolean,
        isPrivacyMaskEnabled: Boolean = false,
    ) {
        if (!canPostNotifications(context)) return
        val locCtx = LocaleController.localizedContext(context)
        val isAr = LocaleController.isArabicActive(locCtx)
        val notifId = (5000 + jameyaId).toInt()
        val amountStr = if (isPrivacyMaskEnabled) {
            locCtx.getString(R.string.privacy_masked_dots)
        } else {
            NumberFormatter.formatNotificationAmount(amountMinor, currency, useArabicDigits, isArabicLocale = isAr)
        }
        val daysStr = NumberFormatter.formatInt(daysUntilDue.coerceAtLeast(0), useArabicDigits, isAr)
        val body = if (daysUntilDue <= 0) {
            locCtx.getString(R.string.notif_jameya_due_today, jameyaName, amountStr)
        } else {
            locCtx.getString(R.string.notif_jameya_due_in_days, daysStr, jameyaName, amountStr)
        }

        val openIntent = Intent(locCtx, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_ROUTE, "jameya")
        }
        val openPending = PendingIntent.getActivity(
            locCtx,
            notifId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val publicNotif = buildPublicNotification(
            locCtx = locCtx,
            channelId = CHANNEL_INSTALLMENTS_DUE,
            contentText = locCtx.getString(R.string.notif_jameya_public_summary),
            accentColor = if (daysUntilDue <= 0) COLOR_DUE_RED else COLOR_BRAND_GREEN,
        )

        val notification = NotificationCompat.Builder(locCtx, CHANNEL_INSTALLMENTS_DUE)
            .setSmallIcon(R.drawable.ic_stat_qirshak)
            .setColor(if (daysUntilDue <= 0) COLOR_DUE_RED else COLOR_BRAND_GREEN)
            .setSubText(locCtx.getString(R.string.notif_jameya_sub))
            .setContentTitle(locCtx.getString(R.string.notif_jameya_title, jameyaName))
            .setContentText(body)
            .setContentIntent(openPending)
            .setOnlyAlertOnce(true)
            .setAutoCancel(true)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(publicNotif)
            .build()

        notifySafely(context, notifId, notification)
    }

    fun showDailySummaryNotification(
        context: Context,
        todaySpendMinor: Long,
        useArabicDigits: Boolean,
    ) {
        if (!canPostNotifications(context)) return
        val locCtx = LocaleController.localizedContext(context)
        val isAr = LocaleController.isArabicActive(locCtx)
        val amountStr = NumberFormatter.formatNotificationAmount(todaySpendMinor, "EGP", useArabicDigits, isArabicLocale = isAr)
        val body = if (todaySpendMinor == 0L) {
            locCtx.getString(R.string.notif_daily_empty)
        } else {
            locCtx.getString(R.string.notif_daily_spent, amountStr)
        }
        val intent = Intent(locCtx, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_ROUTE, "home")
        }
        val pending = PendingIntent.getActivity(
            locCtx,
            4001,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val publicNotif = buildPublicNotification(
            locCtx = locCtx,
            channelId = CHANNEL_DAILY_SUMMARY,
            contentText = locCtx.getString(R.string.notif_daily_public_summary),
        )
        val notification = NotificationCompat.Builder(locCtx, CHANNEL_DAILY_SUMMARY)
            .setSmallIcon(R.drawable.ic_stat_qirshak)
            .setColor(COLOR_BRAND_GREEN)
            .setSubText(locCtx.getString(R.string.notif_daily_sub))
            .setContentTitle(locCtx.getString(R.string.notif_daily_title))
            .setContentText(body)
            .setContentIntent(pending)
            .setOnlyAlertOnce(true)
            .setAutoCancel(true)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(publicNotif)
            .build()
        notifySafely(context, 4001, notification)
    }

    fun showWeeklySummaryNotification(
        context: Context,
        totalExpenseMinor: Long,
        headline: String,
        useArabicDigits: Boolean,
        isPrivacyMaskEnabled: Boolean = false,
    ) {
        if (!canPostNotifications(context)) return
        val locCtx = LocaleController.localizedContext(context)
        val isAr = LocaleController.isArabicActive(locCtx)
        val amountStr = if (isPrivacyMaskEnabled) {
            locCtx.getString(R.string.privacy_masked_dots)
        } else {
            NumberFormatter.formatNotificationAmount(totalExpenseMinor, "EGP", useArabicDigits, isArabicLocale = isAr)
        }
        val body = if (totalExpenseMinor == 0L) {
            locCtx.getString(R.string.notif_weekly_empty)
        } else {
            locCtx.getString(R.string.notif_weekly_spent, amountStr, headline)
        }
        val intent = Intent(locCtx, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_ROUTE, "weekly_summary")
        }
        val pending = PendingIntent.getActivity(
            locCtx,
            4002,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val publicNotif = buildPublicNotification(
            locCtx = locCtx,
            channelId = CHANNEL_DAILY_SUMMARY,
            contentText = locCtx.getString(R.string.notif_weekly_public_summary),
        )
        val notification = NotificationCompat.Builder(locCtx, CHANNEL_DAILY_SUMMARY)
            .setSmallIcon(R.drawable.ic_stat_qirshak)
            .setColor(COLOR_BRAND_GREEN)
            .setSubText(locCtx.getString(R.string.notif_weekly_sub))
            .setContentTitle(locCtx.getString(R.string.notif_weekly_title))
            .setContentText(body)
            .setContentIntent(pending)
            .setOnlyAlertOnce(true)
            .setAutoCancel(true)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(publicNotif)
            .build()
        notifySafely(context, 4002, notification)
    }

    fun showChallengeStreakNotification(
        context: Context,
        streakDays: Int,
        useArabicDigits: Boolean,
        isPrivacyMaskEnabled: Boolean = false,
    ) {
        if (!canPostNotifications(context)) return
        val locCtx = LocaleController.localizedContext(context)
        val isAr = LocaleController.isArabicActive(locCtx)
        val daysStr = NumberFormatter.formatInt(streakDays.coerceAtLeast(1), useArabicDigits, isAr)
        val body = if (isPrivacyMaskEnabled) {
            locCtx.getString(R.string.notif_challenge_streak_body_masked)
        } else {
            locCtx.getString(R.string.notif_challenge_streak_body, daysStr)
        }
        val intent = Intent(locCtx, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_ROUTE, "challenges")
        }
        val pending = PendingIntent.getActivity(
            locCtx,
            6001,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val publicNotif = buildPublicNotification(
            locCtx = locCtx,
            channelId = CHANNEL_DAILY_SUMMARY,
            contentText = locCtx.getString(R.string.notif_challenge_public_summary),
            accentColor = COLOR_BRAND_GREEN,
        )
        val notification = NotificationCompat.Builder(locCtx, CHANNEL_DAILY_SUMMARY)
            .setSmallIcon(R.drawable.ic_stat_qirshak)
            .setColor(COLOR_BRAND_GREEN)
            .setSubText(locCtx.getString(R.string.notif_challenge_channel_sub))
            .setContentTitle(locCtx.getString(R.string.notif_challenge_streak_title))
            .setContentText(body)
            .setContentIntent(pending)
            .setOnlyAlertOnce(true)
            .setAutoCancel(true)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(publicNotif)
            .build()
        notifySafely(context, 6001, notification)
    }

    fun showChallengeBrokenNotification(
        context: Context,
    ) {
        if (!canPostNotifications(context)) return
        val locCtx = LocaleController.localizedContext(context)
        val intent = Intent(locCtx, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_ROUTE, "challenges")
        }
        val pending = PendingIntent.getActivity(
            locCtx,
            6002,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val publicNotif = buildPublicNotification(
            locCtx = locCtx,
            channelId = CHANNEL_DAILY_SUMMARY,
            contentText = locCtx.getString(R.string.notif_challenge_public_summary),
            accentColor = COLOR_WARNING_AMBER,
        )
        val notification = NotificationCompat.Builder(locCtx, CHANNEL_DAILY_SUMMARY)
            .setSmallIcon(R.drawable.ic_stat_qirshak)
            .setColor(COLOR_WARNING_AMBER)
            .setSubText(locCtx.getString(R.string.notif_challenge_channel_sub))
            .setContentTitle(locCtx.getString(R.string.notif_challenge_broken_title))
            .setContentText(locCtx.getString(R.string.notif_challenge_broken_body))
            .setContentIntent(pending)
            .setOnlyAlertOnce(true)
            .setAutoCancel(true)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(publicNotif)
            .build()
        notifySafely(context, 6002, notification)
    }

    fun showSubscriptionReminder(
        context: Context,
        subscriptionId: Long,
        displayName: String,
        amountMinor: Long,
        currency: String,
        useArabicDigits: Boolean,
        isPrivacyMaskEnabled: Boolean = false,
    ) {
        if (!canPostNotifications(context)) return
        val locCtx = LocaleController.localizedContext(context)
        val isAr = LocaleController.isArabicActive(locCtx)
        val notifId = (7000 + subscriptionId).toInt()
        val amountStr = if (isPrivacyMaskEnabled) {
            locCtx.getString(R.string.privacy_masked_dots)
        } else {
            NumberFormatter.formatNotificationAmount(amountMinor, currency, useArabicDigits, isArabicLocale = isAr)
        }
        val body = locCtx.getString(R.string.notif_sub_reminder_body, amountStr, displayName)

        val openIntent = Intent(locCtx, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_ROUTE, "silent_bill")
        }
        val openPending = PendingIntent.getActivity(
            locCtx,
            notifId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val ackIntent = Intent(locCtx, NotificationActionReceiver::class.java).apply {
            action = ACTION_ACK_SUBSCRIPTION
            putExtra(EXTRA_NOTIFICATION_ID, notifId)
        }
        val ackPending = PendingIntent.getBroadcast(
            locCtx,
            notifId + 40_000,
            ackIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val stopIntent = Intent(locCtx, NotificationActionReceiver::class.java).apply {
            action = ACTION_DISMISS_SUBSCRIPTION
            putExtra(EXTRA_SUBSCRIPTION_ID, subscriptionId)
            putExtra(EXTRA_NOTIFICATION_ID, notifId)
        }
        val stopPending = PendingIntent.getBroadcast(
            locCtx,
            notifId + 50_000,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val publicNotif = buildPublicNotification(
            locCtx = locCtx,
            channelId = CHANNEL_INSTALLMENTS_DUE,
            contentText = locCtx.getString(R.string.notif_sub_public_summary),
            accentColor = COLOR_BRAND_GREEN,
        )

        val notification = NotificationCompat.Builder(locCtx, CHANNEL_INSTALLMENTS_DUE)
            .setSmallIcon(R.drawable.ic_stat_qirshak)
            .setColor(COLOR_BRAND_GREEN)
            .setSubText(locCtx.getString(R.string.screen_silent_bill))
            .setContentTitle(locCtx.getString(R.string.screen_silent_bill))
            .setContentText(body)
            .setContentIntent(openPending)
            .addAction(0, locCtx.getString(R.string.notif_sub_ack), ackPending)
            .addAction(0, locCtx.getString(R.string.notif_sub_stop), stopPending)
            .setOnlyAlertOnce(true)
            .setAutoCancel(true)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(publicNotif)
            .build()

        notifySafely(context, notifId, notification)
    }

    fun cancelNotification(context: Context, notifId: Int) {
        NotificationManagerCompat.from(context).cancel(notifId)
    }

    internal fun createCategoryCircleBitmap(
        context: Context,
        categoryName: String,
        iconKey: String,
        colorHex: String,
        isArabic: Boolean = LocaleController.isArabicActive(context),
    ): Bitmap {
        val sizePx = (48 * context.resources.displayMetrics.density).toInt().coerceIn(72, 192)
        val bitmap = createBitmap(sizePx, sizePx)
        val canvas = Canvas(bitmap)
        val bgColor = runCatching { colorHex.toColorInt() }
            .getOrDefault(COLOR_BRAND_GREEN)

        val circlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = bgColor
            style = Paint.Style.FILL
        }
        canvas.drawCircle(sizePx / 2f, sizePx / 2f, sizePx / 2f, circlePaint)

        val badgeChar = categoryGlyph(iconKey, categoryName, isArabic)
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textSize = sizePx * 0.44f
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }
        val bounds = Rect()
        textPaint.getTextBounds(badgeChar, 0, badgeChar.length, bounds)
        val y = sizePx / 2f - (bounds.top + bounds.bottom) / 2f
        canvas.drawText(badgeChar, sizePx / 2f, y, textPaint)
        return bitmap
    }

    private fun categoryGlyph(iconKey: String, categoryName: String, isArabic: Boolean): String {
        if (!isArabic) {
            return when (iconKey) {
                "restaurant" -> "F"
                "shopping_cart" -> "G"
                "directions_car" -> "T"
                "local_gas_station" -> "G"
                "receipt_long" -> "B"
                "wifi" -> "I"
                "home" -> "R"
                "medical_services" -> "H"
                "school" -> "E"
                "movie" -> "E"
                "checkroom" -> "C"
                "volunteer_activism" -> "G"
                "calendar_month" -> "P"
                "swap_horiz" -> "X"
                "atm" -> "C"
                "payments" -> "I"
                "savings" -> "S"
                else -> categoryName.firstOrNull()?.uppercaseChar()?.toString() ?: "Q"
            }
        }
        return when (iconKey) {
            "restaurant" -> "ط"
            "shopping_cart" -> "ت"
            "directions_car" -> "م"
            "local_gas_station" -> "ب"
            "receipt_long" -> "ف"
            "wifi" -> "ن"
            "home" -> "س"
            "medical_services" -> "ص"
            "school" -> "ع"
            "movie" -> "ر"
            "checkroom" -> "م"
            "volunteer_activism" -> "ه"
            "calendar_month" -> "ق"
            "swap_horiz" -> "ح"
            "atm" -> "ن"
            "payments" -> "د"
            "savings" -> "و"
            else -> categoryName.firstOrNull()?.toString() ?: "ق"
        }
    }
}
