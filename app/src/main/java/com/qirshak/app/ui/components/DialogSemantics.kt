package com.qirshak.app.ui.components

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId

/**
 * A dialog is its own window with its own semantics tree, so the theme's
 * "tags are resource ids" switch does not reach it: without this, every testTag
 * inside a dialog is invisible to TalkBack's tree, to uiautomator and to the
 * emulator suite. Put this on the dialog itself.
 */
@OptIn(ExperimentalComposeUiApi::class)
fun Modifier.dialogTestTags(): Modifier = semantics { testTagsAsResourceId = true }
