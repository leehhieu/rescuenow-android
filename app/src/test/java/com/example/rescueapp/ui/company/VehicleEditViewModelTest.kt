package com.example.rescueapp.ui.company

import com.example.rescueapp.R
import com.example.rescueapp.core.model.RescueVehicleKind
import com.example.rescueapp.core.network.dto.company.RescueVehicleStatus
import com.example.rescueapp.core.result.UiText
import com.example.rescueapp.testing.FakeCompanyRepository
import com.example.rescueapp.testing.MainDispatcherRule
import com.example.rescueapp.testing.vehicle
import com.example.rescueapp.ui.company.catalog.VehiclesViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** UC-31: hộp thoại thêm / sửa xe trong [VehiclesViewModel]. */
class VehicleEditViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeCompanyRepository()
    // Tạo trễ: khối init gọi load() cần Dispatchers.Main mà rule chỉ gắn khi test bắt đầu
    private val vm by lazy { VehiclesViewModel(repository) }

    @Test
    fun lowercasePlate_isSentUppercase() {
        vm.openNew()
        vm.editPlate("29c-123.45")
        vm.editKind(RescueVehicleKind.TOW_TRUCK)

        vm.save()

        assertEquals("29C-123.45", repository.savedVehicles.single().second.plateNo)
        assertNull(vm.uiState.value.editor)   // lưu xong đóng hộp thoại
    }

    @Test
    fun badPlate_showsError_andDoesNotSave() {
        vm.openNew()
        vm.editPlate("ABC-12")
        vm.editKind(RescueVehicleKind.TOW_TRUCK)

        vm.save()

        assertEquals(UiText.Res(R.string.validation_plate_no), vm.uiState.value.editor?.errors?.get(VehiclesViewModel.PLATE_NO))
        assertTrue(repository.savedVehicles.isEmpty())
    }

    @Test
    fun busyVehicle_isReadOnly_statusCannotChange_andCannotSave() {
        vm.openEdit(vehicle(2, RescueVehicleStatus.BUSY))
        assertTrue(vm.uiState.value.editor!!.readOnly)

        vm.editStatus(RescueVehicleStatus.MAINTENANCE)
        vm.save()

        assertEquals(RescueVehicleStatus.BUSY, vm.uiState.value.editor?.status)
        assertTrue(repository.savedVehicles.isEmpty())
    }

    @Test
    fun cannotPickBusyStatusManually() {
        vm.openNew()

        vm.editStatus(RescueVehicleStatus.BUSY)

        assertEquals(RescueVehicleStatus.AVAILABLE, vm.uiState.value.editor?.status)
    }
}
