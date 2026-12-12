package com.qirshak.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.qirshak.app.ui.components.DashRule
import com.qirshak.app.ui.components.DashTopAppBar
import com.qirshak.app.ui.components.FeatureIntroDialog
import com.qirshak.app.ui.components.FeatureIntros
import com.qirshak.app.ui.theme.DashType
import com.qirshak.app.ui.theme.LocalDashColors
import com.qirshak.app.ui.viewmodel.DriveBackupsUiState
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Restore from a backup that قرشك uploaded to Drive: the list, the date and size of
 * each copy, and a pick that opens the same preview and confirmation the local
 * restore uses. Nothing is overwritten before that confirmation.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun DriveRestoreScreen(
    state: DriveBackupsUiState,
    onRefresh: () -> Unit,
    onPick: (fileId: String) -> Unit,
    onDismissError: () -> Unit,
    onBack: () -> Unit,
) {
    FeatureIntroDialog(FeatureIntros.BACKUP_RESTORE)
    val colors = LocalDashColors.current
    val dateFormat = remember { DateTimeFormatter.ofPattern("d MMM yyyy · HH:mm", Locale("ar")) }

    LaunchedEffect(Unit) { onRefresh() }

    Column(modifier = Modifier.fillMaxSize()) {
        DashTopAppBar(
            title = { Text("استرجاع من نسخ درايف") },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("drive_restore_back")) {
                    Icon(
                        imageVector = androidx.compose.material.icons.Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "رجوع",
                    )
                }
            },
        )
        if (state.isLoading || state.isPreparing) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircularProgressIndicator(modifier = Modifier.width(22.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = if (state.isPreparing) "بينزّل النسخة وياخد نسخة أمان من بياناتك الحالية…" else "بيدوّر على نسخك على درايف…",
                    style = DashType.rowTitle,
                )
            }
        }
        state.error?.let { message ->
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DashRule()
                Text(text = message, style = DashType.rowSubtitle, color = colors.ink)
                OutlinedButton(onClick = onDismissError) { Text("تمام") }
            }
        }
        state.safetyCopyPath?.let {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Text(
                    text = "اتاخدت نسخة أمان من بياناتك الحالية قبل أي استرجاع، ومحفوظة على الموبايل.",
                    style = DashType.rowSubtitle,
                    color = colors.ink3,
                )
            }
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("نسخك على درايف", style = DashType.sectionTitle, fontWeight = FontWeight.Bold)
                        Text(
                            text = state.signedInEmail?.let { "الحساب: $it" } ?: "مفيش حساب متوصل",
                            style = DashType.cellLabel,
                            color = colors.ink3,
                        )
                    }
                    OutlinedButton(onClick = onRefresh, modifier = Modifier.testTag("drive_restore_refresh")) {
                        Text("تحديث")
                    }
                }
                DashRule()
            }
            items(state.items, key = { it.id }) { item ->
                Column(modifier = Modifier.fillMaxWidth().testTag("drive_backup_${item.id}")) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = runCatching {
                                    Instant.ofEpochMilli(item.createdAtMillis)
                                        .atZone(ZoneId.systemDefault())
                                        .format(dateFormat)
                                }.getOrDefault(item.name),
                                style = DashType.rowTitle,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = buildString {
                                    append(sizeLabel(item.sizeBytes))
                                    append(" · ")
                                    append(item.name)
                                },
                                style = DashType.cellLabel,
                                color = colors.ink3,
                            )
                        }
                        Button(
                            onClick = { onPick(item.id) },
                            shape = RoundedCornerShape(3.dp),
                            modifier = Modifier.testTag("drive_restore_pick_${item.id}"),
                        ) { Text("استرجاع") }
                    }
                    DashRule()
                }
            }
            item {
                Text(
                    text = "بعد ما تختار نسخة، هيظهرلك ملخصها (كام حركة ومن إمتى لإمتى) وتأكيد قبل ما أي حاجة تتكتب. قرشك بياخد نسخة أمان من بياناتك الحالية الأول، ومش بيمسح حاجة إلا بعد ما الاسترجاع ينجح. ولو مفيش نسخة على درايف، تقدر ترجّع من ملف محلي من شاشة النسخ الاحتياطي.",
                    style = DashType.rowSubtitle,
                    color = colors.ink3,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
            }
        }
    }
}

private fun sizeLabel(bytes: Long): String {
    if (bytes <= 0L) return "حجم غير معروف"
    val kb = bytes / 1024.0
    return if (kb < 1024) {
        String.format(Locale.US, "%.0f كيلوبايت", kb)
    } else {
        String.format(Locale.US, "%.1f ميجا", kb / 1024.0)
    }
}
