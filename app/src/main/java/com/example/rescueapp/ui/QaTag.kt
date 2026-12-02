package com.example.rescueapp.ui

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import com.example.rescueapp.BuildConfig

/** Thẻ cho kiểm thử giao diện (Maestro) — chỉ có ở bản debug. */
fun Modifier.qaTag(tag: String): Modifier =
    if (BuildConfig.DEBUG) this.testTag(tag) else this

/** Biến mọi testTag bên dưới thành resource-id để Maestro/UIAutomator thấy được. */
@OptIn(ExperimentalComposeUiApi::class)
fun Modifier.qaTagRoot(): Modifier =
    if (BuildConfig.DEBUG) this.semantics { testTagsAsResourceId = true } else this
