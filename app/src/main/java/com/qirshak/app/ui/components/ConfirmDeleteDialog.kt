package com.qirshak.app.ui.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.qirshak.app.R

/**
 * سؤال واحد قبل أي حذف مالوش رجوع: حذف مدخرة ذهب، هدف، أو ميزانية كان بيحصل
 * بضغطة واحدة على السلة. النافذة نافذة لوحدها، فوسم الاختبار بيوصل لشجرة
 * إمكانية الوصول بـdialogTestTags.
 */
@Composable
fun ConfirmDeleteDialog(
    title: String,
    message: String,
    confirmTag: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        modifier = Modifier.dialogTestTags(),
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            TextButton(onClick = onConfirm, modifier = Modifier.testTag(confirmTag)) {
                Text(stringResource(R.string.delete))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}
