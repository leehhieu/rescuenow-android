package com.example.rescueapp.ui.user

import androidx.lifecycle.SavedStateHandle
import com.example.rescueapp.R
import com.example.rescueapp.core.model.VehicleType
import com.example.rescueapp.core.network.dto.LocationDto
import com.example.rescueapp.core.result.AppError
import com.example.rescueapp.core.result.AppResult
import com.example.rescueapp.core.result.UiText
import com.example.rescueapp.testing.FakeCompanyDirectoryRepository
import com.example.rescueapp.testing.FakeLocationRepository
import com.example.rescueapp.testing.InMemorySelectedLocationStore
import com.example.rescueapp.testing.MainDispatcherRule
import com.example.rescueapp.testing.nearbyCompany
import com.example.rescueapp.ui.user.company.CompanyPublicViewModel
import com.example.rescueapp.ui.user.home.NearbyCompaniesViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** UC-18 trên app: danh sách đội cứu hộ gần ở trang chủ + hồ sơ công khai. */
class NearbyCompaniesViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val bachKhoa = LocationDto("BACH_KHOA", "ĐH Bách khoa Hà Nội", 21.0050, 105.8430)
    private val myDinh = LocationDto("MY_DINH", "Bến xe Mỹ Đình", 21.0285, 105.7780)
    private val locations = FakeLocationRepository(AppResult.Success(listOf(bachKhoa, myDinh)))
    private val directory = FakeCompanyDirectoryRepository()

    private fun viewModel(store: InMemorySelectedLocationStore) =
        NearbyCompaniesViewModel(directory, locations, store)

    @Test
    fun noSavedLocation_asksToPick_andDoesNotLoad() {
        val vm = viewModel(InMemorySelectedLocationStore())

        assertNull(vm.uiState.value.location)
        assertTrue(directory.nearbyCalls.isEmpty())
    }

    @Test
    fun savedLocation_loadsNearbyCompaniesForIt() {
        val vm = viewModel(InMemorySelectedLocationStore("MY_DINH"))

        assertEquals(listOf(Triple(21.0285, 105.7780, null as VehicleType?)), directory.nearbyCalls)
        assertEquals(listOf(1L), vm.uiState.value.companies.map { it.companyId })
        assertFalse(vm.uiState.value.isLoading)
    }

    @Test
    fun selectingLocation_isRemembered_andReloads() = runTest {
        val store = InMemorySelectedLocationStore()
        val vm = viewModel(store)

        vm.selectLocation(bachKhoa)

        assertEquals("BACH_KHOA", store.selectedLocationId.first())
        assertEquals(1, directory.nearbyCalls.size)
        assertEquals(21.0050, directory.nearbyCalls.single().first, 0.0)
    }

    /** QA-04: trang chủ và trợ lý AI luôn cùng một vị trí. */
    @Test
    fun locationPickedElsewhere_updatesHome() = runTest {
        val store = InMemorySelectedLocationStore()
        val vm = viewModel(store)

        store.select("MY_DINH")

        assertEquals("MY_DINH", vm.uiState.value.selectedLocationId)
        assertEquals(21.0285, directory.nearbyCalls.single().first, 0.0)
    }

    @Test
    fun vehicleFilter_reloadsWithFilter_andSameFilterDoesNothing() {
        val vm = viewModel(InMemorySelectedLocationStore("BACH_KHOA"))

        vm.setVehicleFilter(VehicleType.CAR)
        vm.setVehicleFilter(VehicleType.CAR)

        assertEquals(listOf(null, VehicleType.CAR), directory.nearbyCalls.map { it.third })
    }

    @Test
    fun refresh_keepsListWhileLoading_andErrorIsShown() {
        val vm = viewModel(InMemorySelectedLocationStore("BACH_KHOA"))
        directory.nearbyResult = AppResult.Failure(AppError("NETWORK", UiText.Res(R.string.error_network)))

        vm.refresh()

        val state = vm.uiState.value
        assertEquals(UiText.Res(R.string.error_network), state.error)
        assertFalse(state.isRefreshing)
        assertEquals(listOf(1L), state.companies.map { it.companyId })
    }

    @Test
    fun unavailableCompanies_areMarkedNotSelectable() {
        directory.nearbyResult = AppResult.Success(listOf(
            nearbyCompany(1), nearbyCompany(2, hasAvailableVehicle = false), nearbyCompany(3, inRange = false)))
        val vm = viewModel(InMemorySelectedLocationStore("BACH_KHOA"))

        assertEquals(listOf(true, false, false), vm.uiState.value.companies.map { it.selectable })
    }

    // ---- Hồ sơ công khai ----

    @Test
    fun profile_usesSavedLocation() {
        val vm = CompanyPublicViewModel(SavedStateHandle(mapOf(CompanyPublicViewModel.KEY_COMPANY_ID to 7L)),
            directory, locations, InMemorySelectedLocationStore("BACH_KHOA"))

        val state = vm.uiState.value
        assertEquals(7L, state.company?.companyId)
        assertEquals("ĐH Bách khoa Hà Nội", state.locationName)
        assertEquals(listOf(7L), directory.profileCalls)
    }

    @Test
    fun profile_withoutSavedLocation_showsPickLocationError() {
        val vm = CompanyPublicViewModel(SavedStateHandle(mapOf(CompanyPublicViewModel.KEY_COMPANY_ID to 7L)),
            directory, locations, InMemorySelectedLocationStore())

        assertEquals(UiText.Res(R.string.nearby_pick_location), vm.uiState.value.error)
        assertTrue(directory.profileCalls.isEmpty())
    }
}
