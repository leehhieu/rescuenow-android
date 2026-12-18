package com.example.rescueapp.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Card
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.animation.animateColorAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.example.rescueapp.ui.theme.Dimens

/**
 * Thẻ danh sách có vạch màu bên trái theo trạng thái (vd màu của [com.example.rescueapp.core.model.RequestStatus]) —
 * lướt danh sách là phân biệt được yêu cầu đang chờ / đang làm / đã xong mà chưa cần đọc chữ.
 */
@Composable
fun AccentCard(
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val color by animateColorAsState(accent, label = "cardAccent")
    Card(onClick = onClick, modifier = modifier) {
        Row(Modifier.height(IntrinsicSize.Min)) {
            Box(Modifier.fillMaxHeight().width(Dimens.accentBar).background(color))
            Column(
                Modifier.weight(1f).padding(Dimens.spaceL),
                verticalArrangement = Arrangement.spacedBy(Dimens.spaceXs),
                content = content,
            )
        }
    }
}
