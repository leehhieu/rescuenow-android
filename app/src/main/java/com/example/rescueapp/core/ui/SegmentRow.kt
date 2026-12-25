package com.example.rescueapp.core.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import com.example.rescueapp.ui.qaTag
import com.example.rescueapp.ui.theme.ButtonShape
import com.example.rescueapp.ui.theme.Dimens

/** Một ô của [SegmentRow]. */
data class SegmentOption(val label: String, val tag: String)

/**
 * Hàng chọn một trong vài mục, chia đều bề ngang: tab con trong màn ([role] = Tab) hoặc loại xe ([role] = RadioButton).
 * [selectedIndex] = -1 khi chưa chọn mục nào.
 */
@Composable
fun SegmentRow(
    options: List<SegmentOption>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    role: Role = Role.RadioButton,
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clip(ButtonShape)
            .background(scheme.surfaceContainerHighest)
            .selectableGroup(),
    ) {
        options.forEachIndexed { index, option ->
            val selected = index == selectedIndex
            val container by animateColorAsState(if (selected) scheme.surfaceBright else Color.Transparent, label = "segment")
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = Dimens.segmentHeight)
                    .fillMaxHeight()
                    .selectable(selected = selected, role = role, onClick = { onSelect(index) })
                    .qaTag(option.tag)
                    .padding(Dimens.segmentInset)
                    .background(container, RoundedCornerShape(Dimens.segmentRadius))
                    .padding(horizontal = Dimens.spaceXs),
            ) {
                Text(
                    option.label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selected) scheme.onSurface else scheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
