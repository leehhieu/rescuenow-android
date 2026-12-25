package com.example.rescueapp.ui.user.company

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.rescueapp.R
import com.example.rescueapp.core.model.Formatters
import com.example.rescueapp.core.network.dto.request.CompanyPublicDto
import com.example.rescueapp.core.network.dto.request.PriceDto
import com.example.rescueapp.core.network.dto.request.PublicReviewDto
import com.example.rescueapp.core.ui.CallButton
import com.example.rescueapp.core.ui.ErrorState
import com.example.rescueapp.core.ui.LoadingState
import com.example.rescueapp.core.ui.PrimaryButton
import com.example.rescueapp.core.ui.RescueCard
import com.example.rescueapp.core.ui.RoadPanel
import com.example.rescueapp.ui.qaTag
import com.example.rescueapp.ui.theme.Dimens
import com.example.rescueapp.ui.theme.RescueColors
import com.example.rescueapp.ui.user.home.UnavailableChips
import com.example.rescueapp.ui.user.home.ratingText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompanyPublicScreen(
    onBack: () -> Unit,
    onRequest: (Long) -> Unit,
    viewModel: CompanyPublicViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(state.company?.companyName ?: stringResource(R.string.company_public_title),
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.qaTag("company_public_button_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.action_back))
                    }
                },
            )
        },
        modifier = Modifier.qaTag("company_public_screen"),
    ) { padding ->
        val company = state.company
        val error = state.error
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            when {
                state.isLoading -> LoadingState()
                error != null -> ErrorState(error.asString(), onRetry = viewModel::load)
                company != null -> CompanyProfile(company, state.locationName, onRequest)
            }
        }
    }
}

@Composable
private fun CompanyProfile(company: CompanyPublicDto, locationName: String?, onRequest: (Long) -> Unit) {
    Column(
        modifier = Modifier
            .widthIn(max = Dimens.formMaxWidth)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(Dimens.spaceL),
        verticalArrangement = Arrangement.spacedBy(Dimens.spaceM),
    ) {
        RoadPanel {
            Text(company.companyName, style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.padding(end = Dimens.laneInset))
            Text(company.address, style = MaterialTheme.typography.bodyMedium, color = RescueColors.road.onAsphaltMuted,
                modifier = Modifier.padding(end = Dimens.laneInset))
            Text(
                listOf(
                    Formatters.km(company.distanceKm),
                    stringResource(R.string.eta_minutes, company.etaMinutes),
                    ratingText(company.ratingAvg, company.ratingCount),
                ).joinToString(" · "),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(end = Dimens.laneInset).qaTag("company_public_text_summary"),
            )
            locationName?.let {
                Text(stringResource(R.string.company_public_from, it, Formatters.km(company.serviceRadiusKm)),
                    style = MaterialTheme.typography.bodySmall, color = RescueColors.road.onAsphaltMuted,
                    modifier = Modifier.padding(end = Dimens.laneInset))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.spaceS)) {
            UnavailableChips(company.inRange, company.hasAvailableVehicle)
        }
        CallButton(company.companyPhone, tag = "company_public_button_call")
        PrimaryButton(
            onClick = { onRequest(company.companyId) },
            enabled = company.selectable && company.prices.isNotEmpty(),
            modifier = Modifier
                .fillMaxWidth()
                .qaTag("company_public_button_request"),
        ) { Text(stringResource(R.string.company_public_request)) }
        if (!company.selectable) {
            Text(stringResource(R.string.company_public_unavailable), style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.qaTag("company_public_text_unavailable"))
        }

        Text(stringResource(R.string.company_public_prices), style = MaterialTheme.typography.titleMedium)
        if (company.prices.isEmpty()) {
            Text(stringResource(R.string.company_public_no_prices), style = MaterialTheme.typography.bodyMedium)
        }
        // Server sắp theo tên mã (chữ cái); hiện theo thứ tự danh mục dịch vụ cho dễ dò
        company.prices.sortedWith(compareBy({ it.serviceCode.ordinal }, { it.vehicleType.ordinal }))
            .forEach { PriceRow(it) }
        Text(stringResource(R.string.company_public_price_note), style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)

        Text(stringResource(R.string.company_public_reviews), style = MaterialTheme.typography.titleMedium)
        if (company.reviews.isEmpty()) {
            Text(stringResource(R.string.company_public_no_reviews), style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.qaTag("company_public_text_no_reviews"))
        }
        company.reviews.forEachIndexed { index, review ->
            RescueCard(Modifier.fillMaxWidth()) { ReviewRow(review, index) }
        }
    }
}

@Composable
private fun PriceRow(price: PriceDto) {
    val service = stringResource(price.serviceCode.label)
    val vehicle = stringResource(price.vehicleType.label)
    RescueCard(
        modifier = Modifier
            .fillMaxWidth()
            .qaTag("company_public_price_${price.serviceCode.name.lowercase()}_${price.vehicleType.name.lowercase()}"),
    ) {
        Text("$service · $vehicle", style = MaterialTheme.typography.titleSmall)
        Text(stringResource(R.string.company_public_price_formula, Formatters.money(price.basePrice),
            Formatters.money(price.pricePerKm)), style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(stringResource(R.string.summary_price, Formatters.money(price.estimatedPrice)),
            style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReviewRow(review: PublicReviewDto, index: Int) {
    Column(
        modifier = Modifier.qaTag("company_public_review_$index"),
        verticalArrangement = Arrangement.spacedBy(Dimens.spaceXs),
    ) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Dimens.spaceS)) {
            Text("★".repeat(review.rating) + "☆".repeat(MAX_STARS - review.rating),
                color = MaterialTheme.colorScheme.primary)
            Text(Formatters.time(review.createdAt), style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        review.comment?.takeIf { it.isNotBlank() }?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
    }
}

private const val MAX_STARS = 5
