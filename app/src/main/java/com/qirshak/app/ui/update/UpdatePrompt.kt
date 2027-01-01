package com.qirshak.app.ui.update

import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.SystemClock
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.qirshak.app.BuildConfig
import com.qirshak.app.R
import com.qirshak.app.core.util.LocaleController
import com.qirshak.app.core.util.NumberFormatter
import com.qirshak.app.domain.update.AppUpdate
import com.qirshak.app.domain.update.UpdateAsset
import com.qirshak.app.domain.update.UpdateCheck
import com.qirshak.app.domain.update.UpdateDownloadFailure
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

internal enum class UpdateNotice { CHECKING, CURRENT, UNAVAILABLE, ERROR, AVAILABLE, DOWNLOADING, FAILED, SAVED, INSTALL_PERMISSION, INSTALL_ERROR }

internal class UpdatePrompt {
    var notice by mutableStateOf<UpdateNotice?>(null)
    var working by mutableStateOf(false)
    var lastCheck = -900_000L
    var offeredCode = 0L
    var hasStaged by mutableStateOf(false)
    var pending: UpdateAsset? = null
    var downloadedBytes by mutableStateOf(0L)
    var contentLengthBytes by mutableStateOf(-1L)
    var downloadFailure by mutableStateOf<UpdateDownloadFailure?>(null)

    /**
     * اتقفل في نفس التشغيل. الحفظ على القرص بيحمي بعد إعادة الفتح، وده بيحمي في نفس
     * الجلسة كمان: الدايلوج مايرجعش يفتح لوحده بعد ما المستخدم قال «بعدين».
     */
    var dismissedThisRun by mutableStateOf(false)
}

@Composable
internal fun BindUpdatePrompt(
    state: UpdatePrompt,
    /**
     * الرسايل دي مابتدخلش على اللي لسه بيعمل الأونبوردنج: أول تشغيل بيتعرض عليه شرح
     * الصلاحيات، ومايصحّش إن دايلوج تحديث يغطيه أو يمنعه من إنه يكمّل.
     */
    enabled: Boolean = true,
): () -> Unit {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val app = context.applicationContext
    val connectivity = remember(app) { app.getSystemService(ConnectivityManager::class.java) }
    val installed = BuildConfig.VERSION_CODE.toLong()
    val installedAt = remember(app) { AppUpdate.installedAt(app) }
    fun online(): Boolean = connectivity?.let { manager ->
        manager.getNetworkCapabilities(manager.activeNetwork)
            ?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    } == true

    suspend fun check(manual: Boolean) {
        if (state.working || (!manual && state.notice != null)) return
        if (!online()) {
            if (manual) state.notice = UpdateNotice.ERROR
            return
        }
        if (!manual && SystemClock.elapsedRealtime() - state.lastCheck < 900_000L) return
        state.lastCheck = SystemClock.elapsedRealtime()
        state.working = true
        if (manual) state.notice = UpdateNotice.CHECKING
        try {
            val installedSha = AppUpdate.installedSha256(app)
            when (val result = AppUpdate.check(installed, BuildConfig.VERSION_NAME, installedAt, installedSha)) {
                UpdateCheck.Current -> if (manual) state.notice = UpdateNotice.CURRENT
                UpdateCheck.NoMetadata -> if (manual) state.notice = UpdateNotice.UNAVAILABLE
                is UpdateCheck.Available -> if (manual ||
                    (!state.dismissedThisRun &&
                        result.asset.order > state.offeredCode &&
                        result.asset.order > AppUpdate.dismissedUpdateCode(app))
                ) {
                    state.pending = result.asset
                    state.offeredCode = result.asset.order
                    state.notice = UpdateNotice.AVAILABLE
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            if (manual) state.notice = UpdateNotice.ERROR
        } finally {
            state.working = false
        }
    }

    fun download() {
        val asset = state.pending ?: return
        if (state.working) return
        state.working = true
        state.downloadedBytes = 0L
        state.contentLengthBytes = -1L
        state.downloadFailure = null
        state.notice = UpdateNotice.DOWNLOADING
        scope.launch {
            try {
                AppUpdate.download(app, asset, installed) { receivedBytes, totalBytes ->
                    scope.launch(Dispatchers.Main.immediate) {
                        state.downloadedBytes = receivedBytes
                        state.contentLengthBytes = totalBytes
                    }
                }
                state.hasStaged = true
                state.notice = UpdateNotice.SAVED
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                state.downloadFailure = (e as? com.qirshak.app.domain.update.UpdateDownloadException)?.reason
                    ?: UpdateDownloadFailure.NETWORK
                state.notice = UpdateNotice.FAILED
            } finally {
                state.working = false
            }
        }
    }

    fun install() {
        if (state.working) return
        if (!app.packageManager.canRequestPackageInstalls()) {
            state.notice = UpdateNotice.INSTALL_PERMISSION
            try {
                context.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${app.packageName}")))
            } catch (_: Exception) { state.notice = UpdateNotice.INSTALL_ERROR }
            return
        }
        state.working = true
        scope.launch {
            try {
                val apk = try {
                    AppUpdate.recheckStaged(app, installed)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    AppUpdate.stagedFile(app).delete()
                    state.hasStaged = false
                    throw e
                }
                val uri = FileProvider.getUriForFile(app, "${app.packageName}.fileprovider", apk)
                context.startActivity(Intent(Intent.ACTION_INSTALL_PACKAGE, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
                state.notice = null
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { state.notice = UpdateNotice.INSTALL_ERROR }
            finally { state.working = false }
        }
    }
    LaunchedEffect(owner, state, enabled) {
        if (!enabled) {
            // لسه في الأونبوردنج: مفيش فحص ومفيش رسالة، وأي رسالة كانت مفتوحة تتقفل.
            state.notice = null
            state.hasStaged = false
            return@LaunchedEffect
        }
        if (AppUpdate.stagedFile(app).isFile && !state.dismissedThisRun) {
            val staged = AppUpdate.stagedVersionCode(app)
            val dismissed = AppUpdate.dismissedUpdateCode(app)
            val alreadyDeclined = AppUpdate.stagedIdentity(app) != null &&
                AppUpdate.stagedIdentity(app) == AppUpdate.dismissedStagedIdentity(app)
            if (!alreadyDeclined && staged != null &&
                AppUpdate.shouldOfferStaged(staged, installed, dismissed)
            ) {
                try {
                    AppUpdate.recheckStaged(app, installed)
                    state.hasStaged = true
                    state.notice = UpdateNotice.SAVED
                } catch (e: CancellationException) { throw e }
                catch (_: Exception) { AppUpdate.stagedFile(app).delete() }
            } else {
                // نفس النسخة المثبتة أو أقدم، أو المستخدم قفله: الملف ملوش لازمة، ومفيش رسالة.
                runCatching { AppUpdate.stagedFile(app).delete() }
                state.hasStaged = false
            }
        }
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            var wasOnline: Boolean? = null
            while (true) {
                val connected = online()
                // Check after reconnect (at most once a minute during quick network changes).
                if (connected && wasOnline == false && SystemClock.elapsedRealtime() - state.lastCheck >= 60_000L) {
                    state.lastCheck = -900_000L
                }
                if (connected) check(false)
                wasOnline = connected
                delay(30_000L)
            }
        }
    }
    state.notice?.let { notice ->
        UpdateNoticeDialog(
            notice = notice,
            onClose = {
                // بنسجّل أكبر رقم عرفناه: الريليز المعروض أو النسخة المستنية على الجهاز.
                val code = maxOf(
                    state.pending?.order ?: 0L,
                    AppUpdate.stagedVersionCode(app) ?: 0L,
                )
                AppUpdate.setDismissedUpdateCode(app, code)
                // الملف المستني نفسه بيتسجّل كمارفضه: كده «بعدين» مابتخليش الرسالة ترجع
                // على كل تشغيل حتى لو رقم نسخته مش معروف.
                AppUpdate.setDismissedStagedIdentity(app, AppUpdate.stagedIdentity(app))
                state.dismissedThisRun = true
                state.notice = null
            },
            onAction = {
                when (notice) {
                    UpdateNotice.AVAILABLE -> download()
                    UpdateNotice.SAVED, UpdateNotice.INSTALL_PERMISSION -> install()
                    else -> state.notice = null
                }
            },
            downloadedBytes = state.downloadedBytes,
            totalBytes = state.contentLengthBytes,
            downloadFailure = state.downloadFailure,
            installedName = BuildConfig.VERSION_NAME,
            installedCode = installed,
            availableName = state.pending?.versionName,
            availableCode = state.pending?.code,
        )
    }
    return { scope.launch { check(true) } }
}

@Composable
internal fun UpdateNoticeDialog(
    notice: UpdateNotice,
    onClose: () -> Unit,
    onAction: () -> Unit,
    downloadedBytes: Long = 0L,
    totalBytes: Long = -1L,
    downloadFailure: UpdateDownloadFailure? = null,
    installedName: String = "",
    installedCode: Long = 0L,
    availableName: String? = null,
    availableCode: Long? = null,
) {
    val checking = notice == UpdateNotice.CHECKING
    val downloading = notice == UpdateNotice.DOWNLOADING
    val busy = checking || downloading
    val screenMaxHeight = (LocalConfiguration.current.screenHeightDp.dp - 192.dp).coerceAtLeast(180.dp)
    val isArabic = LocaleController.isArabicUi()
    val receivedMb = NumberFormatter.formatDouble(
        downloadedBytes.coerceAtLeast(0L) / 1_000_000.0,
        decimals = 1,
        useArabicDigits = false,
        isArabicLocale = isArabic,
    )
    val totalMb = NumberFormatter.formatDouble(
        totalBytes.coerceAtLeast(0L) / 1_000_000.0,
        decimals = 1,
        useArabicDigits = false,
        isArabicLocale = isArabic,
    )
    val percent = AppUpdate.progressPercent(downloadedBytes, totalBytes)
    val percentText = percent?.let {
        NumberFormatter.formatPercent(it.toDouble(), useArabicDigits = false, isArabicLocale = isArabic)
    }
    val message = when (notice) {
        UpdateNotice.CHECKING -> R.string.updater_checking
        UpdateNotice.CURRENT -> R.string.updater_current
        UpdateNotice.UNAVAILABLE -> R.string.updater_unavailable
        UpdateNotice.ERROR -> R.string.updater_check_error
        UpdateNotice.AVAILABLE -> R.string.updater_available
        UpdateNotice.DOWNLOADING -> R.string.updater_downloading
        UpdateNotice.FAILED -> when (downloadFailure) {
            UpdateDownloadFailure.NETWORK -> R.string.updater_download_network
            UpdateDownloadFailure.SERVER -> R.string.updater_download_server
            UpdateDownloadFailure.STORAGE -> R.string.updater_download_storage
            UpdateDownloadFailure.TIMEOUT -> R.string.updater_download_timeout
            UpdateDownloadFailure.INCOMPLETE -> R.string.updater_download_incomplete
            UpdateDownloadFailure.INTEGRITY, null -> R.string.updater_download_integrity
        }
        UpdateNotice.SAVED -> R.string.updater_saved
        UpdateNotice.INSTALL_PERMISSION -> R.string.updater_install_permission
        UpdateNotice.INSTALL_ERROR -> R.string.updater_install_error
    }
    AlertDialog(
        modifier = Modifier.padding(horizontal = 24.dp).widthIn(max = 420.dp).fillMaxWidth(),
        properties = DialogProperties(usePlatformDefaultWidth = false),
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 8.dp,
        onDismissRequest = { if (!busy) onClose() },
        title = if (downloading) null else { { Text(stringResource(R.string.updater_title)) } },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = screenMaxHeight)
                    .verticalScroll(rememberScrollState()),
            ) {
                if (downloading) {
                    Text(
                        text = if (percentText != null && totalBytes > 0L) {
                            stringResource(R.string.updater_download_progress, receivedMb, totalMb, percentText)
                        } else {
                            stringResource(R.string.updater_download_progress_unknown, receivedMb)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    if (percent != null) {
                        LinearProgressIndicator(
                            progress = { percent / 100f },
                            modifier = Modifier.fillMaxWidth().padding(top = 12.dp).height(6.dp),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        )
                    } else {
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth().padding(top = 12.dp).height(6.dp),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        )
                    }
                } else if (notice == UpdateNotice.AVAILABLE && availableCode != null) {
                    // الأرقام مكشوفة: اللي عنده واللي متاح، بالاسم ورقم البيلد.
                    Text(
                        text = stringResource(
                            R.string.updater_available_versions,
                            installedName,
                            installedCode.toString(),
                            availableName ?: "",
                            availableCode.toString(),
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                } else {
                    Text(stringResource(message), style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            if (!busy) TextButton(onClick = onAction) {
                Text(stringResource(when (notice) {
                    UpdateNotice.AVAILABLE -> R.string.updater_download
                    UpdateNotice.SAVED, UpdateNotice.INSTALL_PERMISSION -> R.string.updater_install
                    else -> R.string.updater_close
                }))
            }
        },
        // أي رسالة بتطلب من المستخدم خطوة لازم يبقى ليها مخرج: «بعدين» بيقفل ويخلي التطبيق
        // شغال، ومايرجعش في نفس الجلسة. الرسائل اللي مابتهتمش بالمستخدم (جاري الفحص، خلاص
        // محدّث) هي بس اللي بتقفل من غير زرار إضافي.
        dismissButton = if (notice != UpdateNotice.CHECKING && notice != UpdateNotice.CURRENT &&
            notice != UpdateNotice.DOWNLOADING
        ) {
            { TextButton(onClick = onClose) { Text(stringResource(R.string.updater_later)) } }
        } else null,
    )
}
