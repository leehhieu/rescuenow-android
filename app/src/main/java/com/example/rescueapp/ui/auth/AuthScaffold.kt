package com.example.rescueapp.ui.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.rescueapp.R
import com.example.rescueapp.core.ui.PrimaryButton
import com.example.rescueapp.ui.qaTag
import com.example.rescueapp.ui.theme.Dimens

/**
 * Khung chung của các màn đăng nhập / đăng ký: `Scaffold` dùng `WindowInsets.safeDrawing` (gồm thanh hệ thống, tai
 * thỏ và bàn phím) nên không ô nào bị che; nội dung cuộn được và không giãn quá [Dimens.formMaxWidth].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthScaffold(
    title: String?,
    onBack: (() -> Unit)?,
    screenTag: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            if (title != null) {
                TopAppBar(
                    title = { Text(title) },
                    navigationIcon = {
                        if (onBack != null) {
                            IconButton(onClick = onBack, modifier = Modifier.qaTag("${screenTag}_button_back")) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.action_back))
                            }
                        }
                    },
                )
            }
        },
        modifier = Modifier.qaTag(screenTag),
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                .verticalScroll(rememberScrollState()),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = Dimens.formMaxWidth)
                    .fillMaxWidth()
                    .padding(Dimens.spaceL),
                verticalArrangement = Arrangement.spacedBy(Dimens.spaceM),
                content = content,
            )
        }
    }
}

/** Nút gửi form: khi đang gửi thì khoá và hiện vòng quay nhỏ thay chữ. */
@Composable
fun SubmitButton(text: String, isSubmitting: Boolean, onClick: () -> Unit, tag: String) {
    PrimaryButton(
        onClick = onClick,
        enabled = !isSubmitting,
        modifier = Modifier
            .fillMaxWidth()
            .qaTag(tag),
    ) {
        if (isSubmitting) {
            CircularProgressIndicator(
                strokeWidth = Dimens.progressStroke,
                modifier = Modifier.size(Dimens.progressSize),
            )
        } else {
            Text(text)
        }
    }
}

/** Lỗi chung của form (không gắn với ô nào), vd "Số điện thoại hoặc mật khẩu không đúng". */
@Composable
fun FormErrorMessage(text: String?, tag: String) {
    if (text == null) return
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
        shape = MaterialTheme.shapes.extraSmall,
        modifier = Modifier
            .fillMaxWidth()
            .qaTag(tag),
    ) {
        Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(Dimens.spaceM))
    }
}
