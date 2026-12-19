package com.example.rescueapp.ui.user.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.stringResource
import com.example.rescueapp.R
import com.example.rescueapp.core.model.Formatters
import com.example.rescueapp.core.model.VehicleType
import com.example.rescueapp.core.network.dto.LocationDto
import com.example.rescueapp.core.network.dto.request.NearbyCompanyDto
import com.example.rescueapp.core.ui.CallButton
import com.example.rescueapp.core.ui.EmptyState
import com.example.rescueapp.core.ui.ListSkeleton
import com.example.rescueapp.core.ui.LocationPicker
import com.example.rescueapp.core.ui.ToneChip
import com.example.rescueapp.ui.auth.FormErrorMessage
import com.example.rescueapp.ui.qaTag
import com.example.rescueapp.ui.theme.Dimens
import com.example.rescueapp.ui.theme.RescueColors

/** Mục "Đội cứu hộ gần bạn" ở trang chủ USER (UC-18): chọn vị trí, lọc loại xe, danh sách công ty. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NearbyCompaniesSection(
    state: NearbyCompaniesUiState,
    onSelectLocation: (LocationDto) -> Unit,
    onFilter: (VehicleType?) -> Unit,
    onRetry: () -> Unit,
    onOpenCompany: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .widthIn(max = Dimens.formMaxWidth)
            .fillMaxWidth()
            .qaTag("home_section_nearby"),
        verticalArrangement = Arrangement.spacedBy(Dimens.spaceM),
    ) {
        Text(stringResource(R.string.nearby_title), style = MaterialTheme.typography.titleMedium)
        LocationPicker(
            locations = state.locations,
            selectedId = state.selectedLocationId,
            onSelect = onSelectLocation,
            label = stringResource(R.string.nearby_location_label),
            error = state.locationsError?.asString(),
            tag = "home_picker_location",
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Dimens.spaceS)) {
            FilterChip(
                selected = state.vehicleFilter == null,
                onClick = { onFilter(null) },
                label = { Text(stringResource(R.string.nearby_filter_all)) },
                modifier = Modifier.qaTag("home_chip_vehicle_all"),
            )
            VehicleType.entries.forEach { type ->
                FilterChip(
                    selected = state.vehicleFilter == type,
                    onClick = { onFilter(type) },
                    label = { Text(stringResource(type.label)) },
                    modifier = Modifier.qaTag("home_chip_vehicle_${type.name.lowercase()}"),
                )
            }
        }
        when {
            state.locationsError != null || state.error != null -> {
                FormErrorMessage((state.error ?: state.locationsError)?.asString(), tag = "home_text_nearby_error")
                TextButton(onClick = onRetry, modifier = Modifier.qaTag("home_button_retry_nearby")) {
                    Text(stringResource(R.string.action_retry))
                }
            }
            state.location == null -> Text(
                stringResource(R.string.nearby_pick_location),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.qaTag("home_text_pick_location"),
            )
            state.isLoading -> ListSkeleton(count = 3)
            state.companies.isEmpty() -> EmptyState(
                title = stringResource(R.string.nearby_empty),
                modifier = Modifier.qaTag("home_text_nearby_empty"),
            )
            else -> state.companies.forEach { company ->
                NearbyCompanyCard(company, onClick = { onOpenCompany(company.companyId) })
            }
        }
    }
}

/** Một công ty: tên, khoảng cách, ETA, sao, dịch vụ; công ty chưa chọn được thì mờ đi kèm nhãn lý do. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NearbyCompanyCard(company: NearbyCompanyDto, onClick: () -> Unit) {
    OutlinedCard(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .qaTag("home_card_company_${company.companyId}"),
    ) {
        Column(Modifier.padding(Dimens.spaceL), verticalArrangement = Arrangement.spacedBy(Dimens.spaceXs)) {
            Column(
                modifier = if (company.selectable) Modifier else Modifier.alpha(DIMMED_ALPHA),
                verticalArrangement = Arrangement.spacedBy(Dimens.spaceXs),
            ) {
                Text(company.companyName, style = MaterialTheme.typography.titleMedium)
                Text(
                    listOf(
                        Formatters.km(company.distanceKm),
                        stringResource(R.string.eta_minutes, company.etaMinutes),
                        ratingText(company.ratingAvg, company.ratingCount),
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (company.services.isNotEmpty()) {
                    Text(
                        company.services.map { stringResource(it.label) }.joinToString(", "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(Dimens.spaceS),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                UnavailableChips(company.inRange, company.hasAvailableVehicle)
            }
            CallButton(company.companyPhone, tag = "home_button_call_${company.companyId}")
        }
    }
}

/** Nhãn "Ngoài phạm vi" / "Hết xe" — dùng chung cho thẻ danh sách và màn hồ sơ công ty. */
@Composable
fun UnavailableChips(inRange: Boolean, hasAvailableVehicle: Boolean) {
    val colors = RescueColors.status
    if (!inRange) {
        ToneChip(stringResource(R.string.nearby_out_of_range), tone = colors.neutral,
            modifier = Modifier.qaTag("company_chip_out_of_range"))
    }
    if (!hasAvailableVehicle) {
        ToneChip(stringResource(R.string.nearby_no_vehicle), tone = colors.waiting,
            modifier = Modifier.qaTag("company_chip_no_vehicle"))
    }
}

@Composable
fun ratingText(avg: Double, count: Int): String =
    if (count > 0) stringResource(R.string.company_rating, Formatters.rating(avg), count)
    else stringResource(R.string.company_no_rating)

private const val DIMMED_ALPHA = 0.55f
