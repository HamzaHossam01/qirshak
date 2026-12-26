package com.qirshak.app.ui.components

import androidx.compose.ui.window.DialogProperties

/**
 * خصائص نافذة بتحمي اللي المستخدم كتبه. طول ما فيه كلام أو رقم مكتوب جوه النافذة،
 * الضغط برّه النافذة (أو زرار الرجوع) ما بيقفلهاش، عشان ما يضيعش شغل مكتوب بالغلط.
 * الإلغاء بيبقى بالزرار اللي جوّه النافذة، واللي بيسأل قبل ما يرمي الكلام.
 *
 * Window properties that protect what the user typed: while a field has text, an
 * outside tap or the back button will not close the dialog, so a half-typed amount is
 * never thrown away silently. Closing stays possible through the dialog's own buttons.
 */
fun inputSafeDialogProperties(hasInput: Boolean): DialogProperties = DialogProperties(
    dismissOnClickOutside = !hasInput,
    dismissOnBackPress = !hasInput,
)
