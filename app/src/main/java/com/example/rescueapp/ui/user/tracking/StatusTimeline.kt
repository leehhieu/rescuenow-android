package com.example.rescueapp.ui.user.tracking

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.rescueapp.R
import com.example.rescueapp.core.model.Formatters
import com.example.rescueapp.core.network.dto.request.TimelineEntryDto
import com.example.rescueapp.ui.qaTag
import com.example.rescueapp.ui.theme.Dimens

/**
 * Dòng thời gian trạng thái: giờ · trạng thái · ai thực hiện · ghi chú (lý do huỷ, ghi chú hoàn tất…).
 * [viewerRole] = vai trò người đang xem ("USER" / "COMPANY"): mục của chính họ hiện là "Bạn".
 */
@Composable
fun StatusTimeline(entries: List<TimelineEntryDto>, modifier: Modifier = Modifier, viewerRole: String = "USER") {
    Column(modifier.qaTag("tracking_list_timeline"), verticalArrangement = Arrangement.spacedBy(Dimens.spaceS)) {
        entries.forEach { entry ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Dimens.spaceM)) {
                Text(Formatters.time(entry.at), style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Column {
                    Text(stringResource(entry.toStatus.label), style = MaterialTheme.typography.bodyMedium)
                    Text(stringResource(actorLabel(entry.actorRole, viewerRole)), style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    entry.note?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                }
            }
        }
    }
}

private fun actorLabel(role: String, viewerRole: String): Int = when (role) {
    viewerRole -> R.string.actor_user
    "USER" -> R.string.actor_customer
    "COMPANY" -> R.string.actor_company
    "ADMIN" -> R.string.actor_admin
    else -> R.string.actor_system
}
