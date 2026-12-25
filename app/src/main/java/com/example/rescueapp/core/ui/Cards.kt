package com.example.rescueapp.core.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.rescueapp.ui.theme.Dimens

/** Màu thẻ mặc định: trắng (sáng) / xám nâng một bậc (tối), nổi trên nền nhờ tương phản nền chứ không đổ bóng. */
@Composable
fun rescueCardColors(): CardColors = CardDefaults.cardColors(
    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    contentColor = MaterialTheme.colorScheme.onSurface,
)

/** Thẻ nội dung dùng chung cho mọi màn; có [onClick] thì cả thẻ bấm được. */
@Composable
fun RescueCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    colors: CardColors = rescueCardColors(),
    border: BorderStroke? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val body: @Composable ColumnScope.() -> Unit = {
        Column(
            Modifier.fillMaxWidth().padding(Dimens.spaceL),
            verticalArrangement = Arrangement.spacedBy(Dimens.spaceXs),
            content = content,
        )
    }
    if (onClick != null) Card(onClick = onClick, modifier = modifier, colors = colors, border = border, content = body)
    else Card(modifier = modifier, colors = colors, border = border, content = body)
}

/** Thẻ có tiêu đề mục (chi tiết yêu cầu, form, biểu đồ). */
@Composable
fun SectionCard(@StringRes title: Int, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    RescueCard(modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(Dimens.spaceS)) {
            Text(stringResource(title), style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}

/** Dòng đầu của thẻ danh sách: tiêu đề bên trái, số tiền bên phải. */
@Composable
fun TitleWithPrice(title: String, price: String, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Dimens.spaceM)) {
        Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        Text(price, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, maxLines = 1)
    }
}
