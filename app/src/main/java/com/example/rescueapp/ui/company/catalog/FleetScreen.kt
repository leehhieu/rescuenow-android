package com.example.rescueapp.ui.company.catalog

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.rescueapp.R
import com.example.rescueapp.core.model.Formatters
import com.example.rescueapp.core.result.UiText
import com.example.rescueapp.core.ui.ConfirmDialog
import com.example.rescueapp.core.ui.EmptyState
import com.example.rescueapp.core.ui.ErrorState
import com.example.rescueapp.core.ui.ListSkeleton
import com.example.rescueapp.core.ui.RescueCard
import com.example.rescueapp.core.ui.SegmentOption
import com.example.rescueapp.core.ui.SegmentRow
import com.example.rescueapp.core.ui.VehicleStatusChip
import com.example.rescueapp.ui.qaTag
import com.example.rescueapp.ui.theme.Dimens

/** Tab "Dịch vụ & xe" (UC-30, UC-31): hai mục con; công ty mọi trạng thái đều dùng được để chuẩn bị. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FleetScreen(showVehiclesFirst: Boolean) {
    var tab by rememberSaveable { mutableIntStateOf(if (showVehiclesFirst) 1 else 0) }
    Column(Modifier.fillMaxSize().qaTag("fleet_screen")) {
        SegmentRow(
            options = listOf(
                SegmentOption(stringResource(R.string.tab_services), "fleet_tab_services"),
                SegmentOption(stringResource(R.string.tab_vehicles), "fleet_tab_vehicles"),
            ),
            selectedIndex = tab,
            onSelect = { tab = it },
            role = Role.Tab,
            modifier = Modifier.padding(start = Dimens.spaceL, end = Dimens.spaceL, top = Dimens.spaceS),
        )
        if (tab == 0) ServicesPane() else VehiclesPane()
    }
}

@Composable
private fun ServicesPane(vm: ServicesViewModel = hiltViewModel()) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    Pane(
        isLoading = state.isLoading, error = state.error, isEmpty = state.items.isEmpty(),
        isRefreshing = state.isRefreshing, onRefresh = { vm.load(pullToRefresh = true) },
        emptyText = R.string.services_empty, onRetry = { vm.load() }, message = state.message,
        onMessageShown = vm::messageShown, addLabel = R.string.action_add_service, onAdd = vm::openNew,
        addTag = "services_button_add",
    ) {
        items(state.items, key = { it.id }) { item ->
            RescueCard(onClick = { vm.openEdit(item) }, modifier = Modifier
                .animateItem()
                .fillMaxWidth()
                .qaTag("services_item_${item.id}")) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("${stringResource(item.serviceCode.label)} · ${stringResource(item.vehicleType.label)}",
                            style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(R.string.service_price_line, Formatters.money(item.basePrice),
                            Formatters.money(item.pricePerKm)), style = MaterialTheme.typography.bodyMedium)
                        if (!item.active) {
                            Text(stringResource(R.string.service_inactive), color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Switch(checked = item.active, onCheckedChange = { vm.toggleActive(item, it) },
                        enabled = item.id !in state.busyIds,
                        modifier = Modifier.qaTag("services_switch_${item.id}"))
                    IconButton(onClick = { vm.askDelete(item) }, modifier = Modifier.qaTag("services_button_delete_${item.id}")) {
                        Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.action_delete),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
    state.editor?.let { ServiceEditDialog(it, vm) }
    state.deleteTarget?.let { target ->
        ConfirmDialog(
            title = stringResource(R.string.delete_service_title),
            message = stringResource(R.string.delete_message,
                "${stringResource(target.serviceCode.label)} · ${stringResource(target.vehicleType.label)}"),
            confirmLabel = stringResource(R.string.action_delete), onConfirm = vm::confirmDelete,
            onDismiss = vm::dismissDelete, tag = "services_dialog_delete", isSubmitting = state.isDeleting,
        )
    }
}

@Composable
private fun VehiclesPane(vm: VehiclesViewModel = hiltViewModel()) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    Pane(
        isLoading = state.isLoading, error = state.error, isEmpty = state.items.isEmpty(),
        isRefreshing = state.isRefreshing, onRefresh = { vm.load(pullToRefresh = true) },
        emptyText = R.string.vehicles_empty, onRetry = { vm.load() }, message = state.message,
        onMessageShown = vm::messageShown, addLabel = R.string.action_add_vehicle, onAdd = vm::openNew,
        addTag = "vehicles_button_add",
    ) {
        items(state.items, key = { it.id }) { item ->
            RescueCard(onClick = { vm.openEdit(item) }, modifier = Modifier
                .animateItem()
                .fillMaxWidth()
                .qaTag("vehicles_item_${item.id}")) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(item.plateNo, style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(item.vehicleKind.label), style = MaterialTheme.typography.bodyMedium)
                        item.equipment?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                        VehicleStatusChip(item.status, Modifier.padding(top = Dimens.spaceXs).qaTag("vehicles_status_${item.id}"))
                    }
                    IconButton(onClick = { vm.askDelete(item) }, modifier = Modifier.qaTag("vehicles_button_delete_${item.id}")) {
                        Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.action_delete),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
    state.editor?.let { VehicleEditDialog(it, vm) }
    state.deleteTarget?.let { target ->
        ConfirmDialog(
            title = stringResource(R.string.delete_vehicle_title),
            message = stringResource(R.string.delete_message, target.plateNo),
            confirmLabel = stringResource(R.string.action_delete), onConfirm = vm::confirmDelete,
            onDismiss = vm::dismissDelete, tag = "vehicles_dialog_delete", isSubmitting = state.isDeleting,
        )
    }
}

/** Khung chung của một mục con: đang tải / lỗi / rỗng / danh sách + kéo để làm mới + nút Thêm + snackbar. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Pane(
    isLoading: Boolean,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    error: UiText?,
    isEmpty: Boolean,
    emptyText: Int,
    onRetry: () -> Unit,
    message: UiText?,
    onMessageShown: () -> Unit,
    addLabel: Int,
    onAdd: () -> Unit,
    addTag: String,
    content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit,
) {
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    LaunchedEffect(message) {
        message?.let {
            snackbar.showSnackbar(it.asString(context))
            onMessageShown()
        }
    }
    Box(Modifier.fillMaxSize()) {
        PullToRefreshBox(isRefreshing = isRefreshing, onRefresh = onRefresh, modifier = Modifier.fillMaxSize()) {
            when {
                isLoading -> ListSkeleton()
                error != null && isEmpty -> ErrorState(error.asString(), onRetry = onRetry)
                isEmpty -> EmptyState(stringResource(emptyText))
                else -> LazyColumn(
                    contentPadding = PaddingValues(start = Dimens.spaceL, end = Dimens.spaceL, top = Dimens.spaceL,
                        bottom = Dimens.fabClearance),
                    verticalArrangement = Arrangement.spacedBy(Dimens.spaceS),
                    modifier = Modifier.fillMaxSize(),
                    content = content,
                )
            }
        }
        ExtendedFloatingActionButton(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            onClick = onAdd,
            icon = { Icon(Icons.Filled.Add, contentDescription = null) },
            text = { Text(stringResource(addLabel)) },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(Dimens.spaceL)
                .qaTag(addTag),
        )
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
    }
}
