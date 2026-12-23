package com.example.rescueapp.ui.user.review

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.rescueapp.R
import com.example.rescueapp.ui.auth.FormErrorMessage
import com.example.rescueapp.ui.auth.SubmitButton
import com.example.rescueapp.ui.qaTag
import com.example.rescueapp.ui.qaTagRoot
import com.example.rescueapp.ui.theme.Dimens

/** Bottom sheet đánh giá dịch vụ (UC-15). Là cửa sổ riêng nên tự gắn [qaTagRoot]. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReviewSheet(
    requestId: Long,
    onDismiss: () -> Unit,
    onSubmitted: () -> Unit,
    viewModel: ReviewViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) { viewModel.done.collect { onSubmitted() } }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .qaTagRoot()
                .qaTag("review_sheet")
                .fillMaxWidth()
                .padding(horizontal = Dimens.spaceL)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(Dimens.spaceM),
        ) {
            Text(stringResource(R.string.review_title), style = MaterialTheme.typography.titleLarge)
            Row {
                (1..5).forEach { star ->
                    // QA-01: sao chưa chọn là sao viền rỗng + màu outline — khác cả hình lẫn màu với sao đã chọn
                    val selected = star <= state.rating
                    IconButton(onClick = { viewModel.setRating(star) }, modifier = Modifier.qaTag("review_button_star_$star")) {
                        Icon(
                            painter = if (selected) rememberVectorPainter(Icons.Filled.Star)
                            else painterResource(R.drawable.ic_star_border),
                            contentDescription = pluralStringResource(R.plurals.review_stars, star, star),
                            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                            modifier = Modifier.size(Dimens.starSize),
                        )
                    }
                }
            }
            state.ratingError?.let {
                Text(it.asString(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            OutlinedTextField(
                value = state.comment,
                onValueChange = viewModel::setComment,
                label = { Text(stringResource(R.string.field_comment_optional)) },
                isError = state.commentError != null,
                supportingText = {
                    Text(state.commentError?.asString()
                        ?: stringResource(R.string.char_counter, state.comment.trim().length, ReviewViewModel.COMMENT_MAX))
                },
                minLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .qaTag("review_input_comment"),
            )
            FormErrorMessage(state.generalError?.asString(), tag = "review_text_error")
            SubmitButton(
                text = stringResource(R.string.action_send_review),
                isSubmitting = state.isSubmitting,
                onClick = { viewModel.submit(requestId) },
                tag = "review_button_submit",
            )
        }
    }
}
