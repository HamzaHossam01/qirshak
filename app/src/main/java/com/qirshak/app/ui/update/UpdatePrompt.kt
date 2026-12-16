package com.qirshak.app.ui.update

import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.SystemClock
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.qirshak.app.BuildConfig
import com.qirshak.app.R
import com.qirshak.app.domain.update.AppUpdate
import com.qirshak.app.domain.update.UpdateAsset
import com.qirshak.app.domain.update.UpdateCheck
import kotlinx.coroutines.CancellationException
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
}

@Composable
internal fun BindUpdatePrompt(state: UpdatePrompt): () -> Unit {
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
                is UpdateCheck.Available -> if (manual || result.asset.order > state.offeredCode) {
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
        state.notice = UpdateNotice.DOWNLOADING
        scope.launch {
            try {
                AppUpdate.download(app, asset, installed)
                state.hasStaged = true
                state.notice = UpdateNotice.SAVED
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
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
    LaunchedEffect(owner, state) {
        if (AppUpdate.stagedFile(app).isFile) {
            try {
                AppUpdate.recheckStaged(app, installed)
                state.hasStaged = true
                state.notice = UpdateNotice.SAVED
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { AppUpdate.stagedFile(app).delete() }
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
        UpdateNoticeDialog(notice, onClose = { state.notice = null }, onAction = {
            when (notice) {
                UpdateNotice.AVAILABLE -> download()
                UpdateNotice.SAVED, UpdateNotice.INSTALL_PERMISSION -> install()
                else -> state.notice = null
            }
        })
    }
    return { scope.launch { check(true) } }
}

@Composable
internal fun UpdateNoticeDialog(notice: UpdateNotice, onClose: () -> Unit, onAction: () -> Unit) {
    val busy = notice == UpdateNotice.CHECKING || notice == UpdateNotice.DOWNLOADING
    val message = when (notice) {
        UpdateNotice.CHECKING -> R.string.updater_checking
        UpdateNotice.CURRENT -> R.string.updater_current
        UpdateNotice.UNAVAILABLE -> R.string.updater_unavailable
        UpdateNotice.ERROR -> R.string.updater_check_error
        UpdateNotice.AVAILABLE -> R.string.updater_available
        UpdateNotice.DOWNLOADING -> R.string.updater_downloading
        UpdateNotice.FAILED -> R.string.updater_failed
        UpdateNotice.SAVED -> R.string.updater_saved
        UpdateNotice.INSTALL_PERMISSION -> R.string.updater_install_permission
        UpdateNotice.INSTALL_ERROR -> R.string.updater_install_error
    }
    AlertDialog(
        onDismissRequest = { if (!busy) onClose() },
        title = { Text(stringResource(R.string.updater_title)) },
        text = { Text(stringResource(message)) },
        confirmButton = {
            if (!busy) TextButton(onClick = onAction) {
                Text(stringResource(when (notice) {
                    UpdateNotice.AVAILABLE -> R.string.updater_download
                    UpdateNotice.SAVED, UpdateNotice.INSTALL_PERMISSION -> R.string.updater_install
                    else -> R.string.updater_close
                }))
            }
        },
        dismissButton = if (notice == UpdateNotice.AVAILABLE || notice == UpdateNotice.SAVED) {
            { TextButton(onClick = onClose) { Text(stringResource(R.string.updater_later)) } }
        } else null,
    )
}
