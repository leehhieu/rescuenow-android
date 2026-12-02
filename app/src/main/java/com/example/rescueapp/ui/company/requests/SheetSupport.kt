package com.example.rescueapp.ui.company.requests

import com.example.rescueapp.core.result.UiText

/** Kết quả của sheet Nhận / Hoàn tất gửi về màn chi tiết. */
sealed interface SheetEvent {
    /** Thao tác thành công → đóng sheet, tải lại chi tiết. */
    data object Done : SheetEvent

    /** Yêu cầu / công ty vừa đổi trạng thái (409, 403) → đóng sheet, báo [message], tải lại chi tiết. */
    data class Conflict(val message: UiText) : SheetEvent
}

/** Mã lỗi khiến dữ liệu trên màn đã cũ: yêu cầu đổi trạng thái hoặc hai bên cùng sửa. */
internal val STALE_REQUEST_CODES = setOf("INVALID_STATE_TRANSITION", "CONCURRENT_UPDATE")
internal const val COMPANY_NOT_APPROVED = "COMPANY_NOT_APPROVED"
internal const val VEHICLE_NOT_AVAILABLE = "VEHICLE_NOT_AVAILABLE"
