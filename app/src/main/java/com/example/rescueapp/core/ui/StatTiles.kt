package com.example.rescueapp.core.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.rescueapp.ui.qaTag
import com.example.rescueapp.ui.theme.Dimens
import com.example.rescueapp.ui.theme.RescueColors

/** Con số chính của màn thống kê, nằm trên khối "mặt đường". */
@Composable
fun StatHero(@StringRes label: Int, value: String, tag: String) {
    RoadPanel(Modifier.qaTag(tag)) {
        Text(stringResource(label), style = MaterialTheme.typography.bodyMedium, color = RescueColors.road.onAsphaltMuted)
        Text(value, style = MaterialTheme.typography.displayMedium, modifier = Modifier.qaTag("${tag}_value"))
    }
}

/** Ô chỉ số nhỏ, hai ô một hàng (tự xuống hàng khi hẹp). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FlowRowScope.StatTile(@StringRes label: Int, value: String, tag: String) {
    RescueCard(Modifier.weight(1f).widthIn(min = Dimens.statCardMinWidth).qaTag(tag)) {
        Text(stringResource(label), style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleLarge, modifier = Modifier.qaTag("${tag}_value"))
    }
}
