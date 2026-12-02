package com.example.rescueapp.core.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.rescueapp.R
import com.example.rescueapp.core.network.dto.LocationDto
import com.example.rescueapp.ui.qaTag
import com.example.rescueapp.ui.qaTagRoot

/**
 * Chọn vị trí trong các điểm mẫu do server cung cấp (vị trí giả lập — ADR-006, không bản đồ, không GPS). Danh sách
 * rỗng (đang tải / lỗi) thì ô bị khoá; màn gọi tự hiện nút thử lại.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocationPicker(
    locations: List<LocationDto>,
    selectedId: String?,
    onSelect: (LocationDto) -> Unit,
    label: String,
    error: String?,
    tag: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val selected = locations.firstOrNull { it.id == selectedId }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { if (enabled && locations.isNotEmpty()) expanded = it },
        modifier = modifier.fillMaxWidth(),
    ) {
        OutlinedTextField(
            value = selected?.name.orEmpty(),
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            placeholder = { Text(stringResource(R.string.location_picker_placeholder)) },
            isError = error != null,
            supportingText = {
                Text(error ?: stringResource(R.string.location_picker_hint),
                    modifier = if (error != null) Modifier.qaTag("${tag}_error") else Modifier)
            },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            enabled = enabled && locations.isNotEmpty(),
            singleLine = true,
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth()
                .qaTag(tag),
        )
        // Menu là cửa sổ Popup riêng: qaTagRoot ở gốc không với tới, phải gắn lại ở đây
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.qaTagRoot(),
        ) {
            locations.forEach { location ->
                DropdownMenuItem(
                    text = { Text(location.name) },
                    onClick = {
                        onSelect(location)
                        expanded = false
                    },
                    modifier = Modifier.qaTag("${tag}_option_${location.id.lowercase()}"),
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                )
            }
        }
    }
}
