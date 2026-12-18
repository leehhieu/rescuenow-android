package com.example.rescueapp.ui.admin.users

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.rescueapp.R
import com.example.rescueapp.core.model.AccountStatus
import com.example.rescueapp.core.model.Role
import com.example.rescueapp.core.network.dto.admin.AdminUserDto
import com.example.rescueapp.core.ui.AccountStatusChip
import com.example.rescueapp.core.ui.ConfirmDialog
import com.example.rescueapp.core.ui.EmptyState
import com.example.rescueapp.core.ui.ErrorState
import com.example.rescueapp.core.ui.ListSkeleton
import com.example.rescueapp.ui.admin.AdminFilterRow
import com.example.rescueapp.ui.admin.AdminScreenBox
import com.example.rescueapp.ui.admin.FilterOption
import com.example.rescueapp.ui.qaTag
import com.example.rescueapp.ui.theme.Dimens

/** UC-41: tìm tài khoản (SĐT / họ tên, debounce) + lọc vai trò, khoá / mở khoá có xác nhận. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminUsersScreen(viewModel: AdminUsersViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    AdminScreenBox(state.message, viewModel::messageShown, tag = "admin_users_screen") {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(Dimens.spaceS)) {
            OutlinedTextField(
                value = state.query,
                onValueChange = viewModel::setQuery,
                placeholder = { Text(stringResource(R.string.admin_search_hint)) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = Dimens.spaceL, end = Dimens.spaceL, top = Dimens.spaceS)
                    .qaTag("admin_users_input_search"),
            )
            AdminFilterRow(
                options = listOf<Role?>(null, Role.USER, Role.COMPANY, Role.ADMIN).map { role ->
                    FilterOption(
                        role,
                        role?.let { stringResource(it.label) } ?: stringResource(R.string.admin_filter_all),
                        "admin_users_filter_${role?.name?.lowercase() ?: "all"}",
                    )
                },
                selected = state.role,
                onSelect = viewModel::setRole,
            )
            PullToRefreshBox(
                isRefreshing = state.isRefreshing,
                onRefresh = viewModel::refresh,
                modifier = Modifier.fillMaxSize(),
            ) {
                when {
                    state.isLoading -> ListSkeleton()
                    state.error != null && state.items.isEmpty() ->
                        ErrorState(state.error?.asString().orEmpty(), onRetry = viewModel::refresh)
                    state.items.isEmpty() -> EmptyState(stringResource(R.string.admin_users_empty))
                    else -> LazyColumn(
                        contentPadding = PaddingValues(start = Dimens.spaceL, end = Dimens.spaceL, bottom = Dimens.spaceL),
                        verticalArrangement = Arrangement.spacedBy(Dimens.spaceS),
                        modifier = Modifier.fillMaxSize().qaTag("admin_users_list"),
                    ) {
                        items(state.items, key = { it.id }) { user ->
                            Box(Modifier.animateItem()) {
                                UserItem(user, onToggleLock = { viewModel.askToggleLock(user) })
                            }
                        }
                    }
                }
            }
        }
    }

    state.confirmTarget?.let { user ->
        val lock = user.status == AccountStatus.ACTIVE
        ConfirmDialog(
            title = stringResource(if (lock) R.string.action_lock else R.string.action_unlock),
            message = stringResource(if (lock) R.string.admin_confirm_lock else R.string.admin_confirm_unlock,
                "${user.fullName} (${user.phone})"),
            confirmLabel = stringResource(if (lock) R.string.action_lock else R.string.action_unlock),
            onConfirm = viewModel::confirmToggleLock,
            onDismiss = viewModel::dismissConfirm,
            tag = "admin_dialog_user",
            isSubmitting = state.isSubmitting,
        )
    }
}

@Composable
private fun UserItem(user: AdminUserDto, onToggleLock: () -> Unit) {
    Card(Modifier.fillMaxWidth().qaTag("admin_user_item_${user.phone}")) {
        Column(Modifier.padding(Dimens.spaceL), verticalArrangement = Arrangement.spacedBy(Dimens.spaceXs)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(user.fullName, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                AccountStatusChip(user.status, Modifier.qaTag("admin_user_status_${user.phone}"))
            }
            Text("${user.phone} · ${stringResource(user.role.label)}", style = MaterialTheme.typography.bodyMedium)
            user.companyName?.let {
                Text(stringResource(R.string.admin_user_company, it), style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (AdminUsersViewModel.canLock(user)) {
                val locked = user.status == AccountStatus.LOCKED
                OutlinedButton(
                    onClick = onToggleLock,
                    colors = if (locked) ButtonDefaults.outlinedButtonColors()
                    else ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.align(Alignment.End).qaTag("admin_user_button_lock_${user.phone}"),
                ) { Text(stringResource(if (locked) R.string.action_unlock else R.string.action_lock)) }
            }
        }
    }
}
